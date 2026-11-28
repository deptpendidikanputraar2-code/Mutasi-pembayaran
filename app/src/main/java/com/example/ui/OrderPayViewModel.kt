package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OrderCreationRequest
import com.example.data.OrderEntity
import com.example.data.OrderRepository
import com.example.data.OrderSource
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.WebhookLogEntity
import com.example.data.formatRupiah
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OrderPayTab {
    INPUT_OFFLINE,
    DATABASE,
    WEBHOOK_SIM
}

enum class StatusFilter(val label: String) {
    SEMUA("SEMUA"),
    PENDING("PENDING"),
    LUNAS("LUNAS")
}

enum class SourceFilter(val label: String) {
    SEMUA("SEMUA SUMBER"),
    OFFLINE_ADMIN("OFFLINE_ADMIN"),
    ONLINE_USER("ONLINE_USER")
}

enum class WebhookMode(val label: String) {
    BANK_MUTATION("Mutasi Bank (Kode Unik)"),
    PAYMENT_GATEWAY("Payment Gateway (VA)")
}

enum class ToastTone {
    SUCCESS,
    WARNING,
    ERROR,
    INFO
}

data class ToastBannerState(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val message: String,
    val tone: ToastTone
)

data class WebhookPrefill(
    val mode: WebhookMode = WebhookMode.BANK_MUTATION,
    val amountText: String = "",
    val orderIdOrVa: String = "",
    val senderName: String = "HJ. SITI AMINAH",
    val bank: String = "BCA",
    val provider: String = "Midtrans VA",
    val description: String = "TRF MBANKING ORTU PEMBAYARAN BAJU"
)

data class OrderSummaryStats(
    val totalCount: Int = 0,
    val pendingCount: Int = 0,
    val paidCount: Int = 0,
    val totalPaidAmount: Long = 0L,
    val totalPendingAmount: Long = 0L
)

sealed interface StreamUiState<out T> {
    data object Loading : StreamUiState<Nothing>
    data class Success<T>(val data: T) : StreamUiState<T>
    data class Error(val message: String) : StreamUiState<Nothing>
}

class OrderPayViewModel(
    private val repository: OrderRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _activeTab = MutableStateFlow(OrderPayTab.INPUT_OFFLINE)
    val activeTab: StateFlow<OrderPayTab> = _activeTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow(StatusFilter.SEMUA)
    val statusFilter: StateFlow<StatusFilter> = _statusFilter.asStateFlow()

    private val _sourceFilter = MutableStateFlow(SourceFilter.SEMUA)
    val sourceFilter: StateFlow<SourceFilter> = _sourceFilter.asStateFlow()

    private val _selectedInvoiceOrderId = MutableStateFlow<String?>(null)

    private val _showApiSheet = MutableStateFlow(false)
    val showApiSheet: StateFlow<Boolean> = _showApiSheet.asStateFlow()

    private val _toastBanner = MutableStateFlow<ToastBannerState?>(null)
    val toastBanner: StateFlow<ToastBannerState?> = _toastBanner.asStateFlow()

    private val _webhookPrefill = MutableStateFlow(WebhookPrefill())
    val webhookPrefill: StateFlow<WebhookPrefill> = _webhookPrefill.asStateFlow()

    private val _latestWebhookLog = MutableStateFlow<WebhookLogEntity?>(null)
    val latestWebhookLog: StateFlow<WebhookLogEntity?> = _latestWebhookLog.asStateFlow()

    // Two-tier Flow error handling: unwrap CancellationException -> FirebaseFirestoreException
    val ordersStreamState: StateFlow<StreamUiState<List<OrderEntity>>> =
        repository.observeOrders(currentUserId)
            .map<List<OrderEntity>, StreamUiState<List<OrderEntity>>> { StreamUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing Firestore orders", rootError)
                emit(StreamUiState.Error(rootError.localizedMessage ?: "Gagal memuat data Firestore"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = StreamUiState.Loading
            )

    val allOrders: StateFlow<List<OrderEntity>> = ordersStreamState
        .map { state -> (state as? StreamUiState.Success)?.data ?: emptyList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val webhookLogs: StateFlow<List<WebhookLogEntity>> =
        repository.observeWebhookLogs(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing webhook logs", firestoreError ?: error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val filteredOrders: StateFlow<List<OrderEntity>> = combine(
        allOrders,
        _searchQuery,
        _statusFilter,
        _sourceFilter
    ) { orders, query, status, source ->
        val normalizedQuery = query.trim().lowercase()
        orders.filter { order ->
            val matchesStatus = when (status) {
                StatusFilter.SEMUA -> true
                StatusFilter.PENDING -> order.status == OrderStatus.PENDING
                StatusFilter.LUNAS -> order.status == OrderStatus.LUNAS
            }
            val matchesSource = when (source) {
                SourceFilter.SEMUA -> true
                SourceFilter.OFFLINE_ADMIN -> order.sumberOrder == OrderSource.OFFLINE_ADMIN
                SourceFilter.ONLINE_USER -> order.sumberOrder == OrderSource.ONLINE_USER
            }
            val matchesQuery = normalizedQuery.isEmpty() ||
                order.namaPemesan.lowercase().contains(normalizedQuery) ||
                order.orderId.lowercase().contains(normalizedQuery) ||
                order.namaItem.lowercase().contains(normalizedQuery) ||
                order.idKelas.lowercase().contains(normalizedQuery) ||
                order.dibayarOlehRekening.lowercase().contains(normalizedQuery) ||
                order.nomorVa.lowercase().contains(normalizedQuery)
            matchesStatus && matchesSource && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val summaryStats: StateFlow<OrderSummaryStats> = allOrders
        .map { orders ->
            val pending = orders.filter { it.status == OrderStatus.PENDING }
            val paid = orders.filter { it.status == OrderStatus.LUNAS }
            OrderSummaryStats(
                totalCount = orders.size,
                pendingCount = pending.size,
                paidCount = paid.size,
                totalPaidAmount = paid.sumOf { it.totalBayar },
                totalPendingAmount = pending.sumOf { it.totalBayar }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = OrderSummaryStats()
        )

    val selectedInvoiceOrder: StateFlow<OrderEntity?> = combine(
        allOrders,
        _selectedInvoiceOrderId
    ) { orders, selectedId ->
        if (selectedId == null) null else orders.firstOrNull { it.orderId == selectedId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = null
    )

    private var toastDismissJob: Job? = null

    init {
        if (currentUserId.isNotBlank()) {
            viewModelScope.launch {
                repository.seedInitialDataIfEmpty(currentUserId).onFailure { err ->
                    Log.w(TAG, "Seed initial orders failed: ${err.message}")
                }
            }
        }
    }

    fun selectTab(tab: OrderPayTab) {
        _activeTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectStatusFilter(filter: StatusFilter) {
        _statusFilter.value = filter
    }

    fun selectSourceFilter(filter: SourceFilter) {
        _sourceFilter.value = filter
    }

    fun openInvoice(order: OrderEntity) {
        _selectedInvoiceOrderId.value = order.orderId
    }

    fun dismissInvoice() {
        _selectedInvoiceOrderId.value = null
    }

    fun setApiSheetVisible(visible: Boolean) {
        _showApiSheet.value = visible
    }

    fun showToast(title: String, message: String, tone: ToastTone = ToastTone.INFO) {
        toastDismissJob?.cancel()
        _toastBanner.value = ToastBannerState(
            title = title,
            message = message,
            tone = tone
        )
        toastDismissJob = viewModelScope.launch {
            delay(4_200L)
            _toastBanner.value = null
        }
    }

    fun dismissToast() {
        toastDismissJob?.cancel()
        _toastBanner.value = null
    }

    fun submitOrder(request: OrderCreationRequest, onCreated: (OrderEntity) -> Unit = {}) {
        if (request.namaPemesan.isBlank()) {
            showToast("Data Belum Lengkap", "Nama pemesan wajib diisi.", ToastTone.WARNING)
            return
        }
        if (request.namaItem.isBlank()) {
            showToast("Data Belum Lengkap", "Nama barang/seragam wajib diisi.", ToastTone.WARNING)
            return
        }
        if (request.hargaDasar <= 0L) {
            showToast("Harga Tidak Valid", "Masukkan harga dasar lebih dari Rp 0.", ToastTone.WARNING)
            return
        }

        viewModelScope.launch {
            repository.createOrder(currentUserId, request)
                .onSuccess { created ->
                    _selectedInvoiceOrderId.value = created.orderId
                    val detailCode = if (created.metodeBayar == PaymentMethod.BANK_UNIQUE_CODE) {
                        "Kode Unik ${created.kodeUnik} • Total ${formatRupiah(created.totalBayar)}"
                    } else {
                        "VA ${created.nomorVa} • ${formatRupiah(created.totalBayar)}"
                    }
                    showToast(
                        title = "Tersimpan ke Firestore (${created.orderId})",
                        message = "${created.namaPemesan} (${created.namaItem} ${created.ukuran}) — $detailCode",
                        tone = ToastTone.SUCCESS
                    )
                    onCreated(created)
                }
                .onFailure { err ->
                    showToast(
                        title = "Gagal Menyimpan ke Firestore",
                        message = err.localizedMessage ?: "Periksa koneksi internet Anda dan coba lagi.",
                        tone = ToastTone.ERROR
                    )
                }
        }
    }

    fun jumpToWebhookForOrder(order: OrderEntity) {
        _selectedInvoiceOrderId.value = null
        if (order.metodeBayar == PaymentMethod.BANK_UNIQUE_CODE) {
            _webhookPrefill.update {
                it.copy(
                    mode = WebhookMode.BANK_MUTATION,
                    amountText = order.totalBayar.toString(),
                    description = "TRF ORTU ${order.namaItem.uppercase()} ${order.namaPemesan.uppercase()}"
                )
            }
        } else {
            _webhookPrefill.update {
                it.copy(
                    mode = WebhookMode.PAYMENT_GATEWAY,
                    orderIdOrVa = order.nomorVa.ifBlank { order.orderId }
                )
            }
        }
        _activeTab.value = OrderPayTab.WEBHOOK_SIM
        showToast(
            title = "Siap Uji Webhook",
            message = "Tagihan ${order.namaPemesan} terisi otomatis. Ubah nama pengirim lalu kirim sinyal.",
            tone = ToastTone.INFO
        )
    }

    fun updateWebhookPrefill(transform: (WebhookPrefill) -> WebhookPrefill) {
        _webhookPrefill.update(transform)
    }

    fun triggerBankMutationWebhook() {
        val current = _webhookPrefill.value
        val amount = current.amountText.filter { it.isDigit() }.toLongOrNull()
        if (amount == null || amount <= 0L) {
            showToast(
                "Nominal Tidak Valid",
                "Masukkan nominal mutasi persis (termasuk 3 digit kode unik).",
                ToastTone.WARNING
            )
            return
        }
        if (current.senderName.isBlank()) {
            showToast(
                "Nama Rekening Kosong",
                "Masukkan nama rekening pengirim dana (misal nama orang tua).",
                ToastTone.WARNING
            )
            return
        }

        viewModelScope.launch {
            repository.processBankMutationWebhook(
                userId = currentUserId,
                amount = amount,
                senderName = current.senderName,
                bank = current.bank,
                description = current.description
            ).onSuccess { result ->
                _latestWebhookLog.value = result.log
                showToast(
                    title = if (result.success) "Webhook 200 OK — LUNAS" else "Webhook ${result.httpStatus}",
                    message = result.message,
                    tone = when {
                        result.success -> ToastTone.SUCCESS
                        result.httpStatus == 409 -> ToastTone.WARNING
                        else -> ToastTone.ERROR
                    }
                )
            }.onFailure { err ->
                showToast(
                    title = "Gagal Memproses Webhook",
                    message = err.localizedMessage ?: "Terjadi kesalahan Firestore.",
                    tone = ToastTone.ERROR
                )
            }
        }
    }

    fun triggerPaymentGatewayWebhook() {
        val current = _webhookPrefill.value
        if (current.orderIdOrVa.isBlank()) {
            showToast("Identifier Kosong", "Masukkan Order ID atau Nomor Virtual Account.", ToastTone.WARNING)
            return
        }

        viewModelScope.launch {
            repository.processPaymentGatewayWebhook(
                userId = currentUserId,
                orderIdOrVa = current.orderIdOrVa,
                provider = current.provider,
                senderName = current.senderName
            ).onSuccess { result ->
                _latestWebhookLog.value = result.log
                showToast(
                    title = if (result.success) "VA Settlement 200 OK" else "Webhook ${result.httpStatus}",
                    message = result.message,
                    tone = when {
                        result.success -> ToastTone.SUCCESS
                        result.httpStatus == 409 -> ToastTone.WARNING
                        else -> ToastTone.ERROR
                    }
                )
            }.onFailure { err ->
                showToast(
                    title = "Gagal Memproses Webhook VA",
                    message = err.localizedMessage ?: "Terjadi kesalahan Firestore.",
                    tone = ToastTone.ERROR
                )
            }
        }
    }

    fun deleteOrder(order: OrderEntity) {
        viewModelScope.launch {
            repository.deleteOrder(currentUserId, order.orderId)
                .onSuccess {
                    if (_selectedInvoiceOrderId.value == order.orderId) {
                        _selectedInvoiceOrderId.value = null
                    }
                    showToast(
                        title = "Pesanan Dihapus",
                        message = "${order.orderId} atas nama ${order.namaPemesan} dihapus dari Firestore.",
                        tone = ToastTone.INFO
                    )
                }
                .onFailure { err ->
                    showToast(
                        title = "Gagal Menghapus Pesanan",
                        message = err.localizedMessage ?: "Terjadi kesalahan Firestore.",
                        tone = ToastTone.ERROR
                    )
                }
        }
    }

    fun clearWebhookLogs() {
        viewModelScope.launch {
            repository.clearWebhookLogs(currentUserId)
                .onSuccess {
                    _latestWebhookLog.value = null
                    showToast(
                        title = "Log Dibersihkan",
                        message = "Riwayat log webhook JSON di Firestore telah dikosongkan.",
                        tone = ToastTone.INFO
                    )
                }
                .onFailure { err ->
                    showToast(
                        title = "Gagal Membersihkan Log",
                        message = err.localizedMessage ?: "Terjadi kesalahan Firestore.",
                        tone = ToastTone.ERROR
                    )
                }
        }
    }

    private companion object {
        const val TAG = "OrderPayVM"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}

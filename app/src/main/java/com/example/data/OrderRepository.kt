package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class OrderRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        if (expectedUserId != null) {
            check(uid == expectedUserId) {
                "Signed-in user changed; refusing cross-user Firestore operation."
            }
        }
        return uid
    }

    private fun ordersCollection(uid: String) =
        db.collection("users").document(uid).collection("orders")

    private fun webhookLogsCollection(uid: String) =
        db.collection("users").document(uid).collection("webhook_logs")

    fun observeOrders(userId: String): Flow<List<OrderEntity>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/orders"
        emitAll(
            ordersCollection(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot
                        .toObjects(
                            OrderEntity::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWebhookLogs(userId: String): Flow<List<WebhookLogEntity>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/webhook_logs"
        emitAll(
            webhookLogsCollection(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot
                        .toObjects(
                            WebhookLogEntity::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun seedInitialDataIfEmpty(userId: String): Result<Unit> {
        var currentPath = "users/$userId/orders"
        return try {
            val uid = requireUserId(userId)
            val existing = ordersCollection(uid).limit(1).get().await()
            if (!existing.isEmpty) {
                return Result.success(Unit)
            }

            val batch = db.batch()
            val ordersCol = ordersCollection(uid)

            val feriyantoPayload = buildOrderCreateMap(
                uid = uid,
                namaPemesan = "Feriyanto",
                idKelas = "XII IPA 2 / 2026-041",
                namaItem = "Baju Eiger",
                ukuran = "XL",
                hargaDasar = 185_000L,
                kodeUnik = 317,
                totalBayar = 185_317L,
                metodeBayar = PaymentMethod.BANK_UNIQUE_CODE,
                nomorVa = "",
                bankTujuan = "BCA 7310-8842-91 a.n. Koperasi Sekolah",
                waPembayar = "081234567890",
                catatanOffline = "Pesan tatap muka di meja koperasi. Bayar via transfer orang tua.",
                sumberOrder = OrderSource.OFFLINE_ADMIN,
                diinputOleh = "Admin Koperasi",
                status = OrderStatus.PENDING,
                dibayarOlehRekening = "",
                bankPengirim = "",
                deskripsiMutasi = "",
                includePaidAt = false
            )
            batch.set(ordersCol.document("ORD-2611-4091"), feriyantoPayload)

            val dimasPayload = buildOrderCreateMap(
                uid = uid,
                namaPemesan = "Dimas Pratama",
                idKelas = "XI IPS 3 / 2026-077",
                namaItem = "Jaket Almamater",
                ukuran = "M",
                hargaDasar = 210_000L,
                kodeUnik = 0,
                totalBayar = 210_000L,
                metodeBayar = PaymentMethod.VIRTUAL_ACCOUNT,
                nomorVa = "88082611004088",
                bankTujuan = "Midtrans VA (BCA / BRI / Mandiri)",
                waPembayar = "085711223344",
                catatanOffline = "Titip pengukuran ke wali kelas, tagihan VA dikirim ke Ibu.",
                sumberOrder = OrderSource.OFFLINE_ADMIN,
                diinputOleh = "Admin TU",
                status = OrderStatus.PENDING,
                dibayarOlehRekening = "",
                bankPengirim = "",
                deskripsiMutasi = "",
                includePaidAt = false
            )
            batch.set(ordersCol.document("ORD-2611-4088"), dimasPayload)

            val auliaPayload = buildOrderCreateMap(
                uid = uid,
                namaPemesan = "Aulia Rahma",
                idKelas = "X MIPA 1 / 2026-108",
                namaItem = "Seragam Batik Sekolah",
                ukuran = "L",
                hargaDasar = 135_000L,
                kodeUnik = 248,
                totalBayar = 135_248L,
                metodeBayar = PaymentMethod.BANK_UNIQUE_CODE,
                nomorVa = "",
                bankTujuan = "BCA 7310-8842-91 a.n. Koperasi Sekolah",
                waPembayar = "081398765432",
                catatanOffline = "Order mandiri lewat form online, dibayar rekening Ayah.",
                sumberOrder = OrderSource.ONLINE_USER,
                diinputOleh = "Mandiri (User)",
                status = OrderStatus.LUNAS,
                dibayarOlehRekening = "DEDI KURNIAWAN",
                bankPengirim = "BRI",
                deskripsiMutasi = "TRSF E-BANKING SERAGAM AULIA",
                includePaidAt = true
            )
            batch.set(ordersCol.document("ORD-2611-4075"), auliaPayload)

            val initialLogPayload = buildWebhookLogCreateMap(
                uid = uid,
                endpoint = "POST /api/webhook/mutasi-bank",
                httpStatus = 200,
                matchedOrderId = "ORD-2611-4075",
                matchedPemesan = "Aulia Rahma",
                senderName = "DEDI KURNIAWAN",
                requestJson = """
{
  "amount": 135248,
  "sender_name": "DEDI KURNIAWAN",
  "bank": "BRI",
  "description": "TRSF E-BANKING SERAGAM AULIA"
}
                """.trimIndent(),
                responseJson = """
{
  "status": "MATCHED_PAID",
  "order_id": "ORD-2611-4075",
  "nama_pemesan_terkunci": "Aulia Rahma",
  "dibayar_oleh_rekening": "DEDI KURNIAWAN",
  "total_bayar": 135248,
  "order_status": "LUNAS"
}
                """.trimIndent()
            )
            batch.set(webhookLogsCollection(uid).document("seed_log_4075"), initialLogPayload)

            currentPath = "users/$uid/orders (batch seed)"
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun createOrder(userId: String, request: OrderCreationRequest): Result<OrderEntity> {
        var docPath = "users/$userId/orders"
        return try {
            val uid = requireUserId(userId)

            val cleanPemesan = request.namaPemesan.trim().take(120)
            val cleanKelas = request.idKelas.trim().take(80)
            val cleanItem = request.namaItem.trim().take(120)
            val cleanUkuran = request.ukuran.trim().uppercase(Locale.US)
                .takeIf { it in AVAILABLE_SIZES } ?: "L"
            val cleanHarga = request.hargaDasar.coerceIn(1L, 1_000_000_000L)
            val cleanWa = request.waPembayar.trim().take(30)
            val cleanCatatan = request.catatanOffline.trim().take(400)
            val cleanMetode = if (request.metodeBayar == PaymentMethod.VIRTUAL_ACCOUNT) {
                PaymentMethod.VIRTUAL_ACCOUNT
            } else {
                PaymentMethod.BANK_UNIQUE_CODE
            }
            val cleanSumber = if (request.sumberOrder == OrderSource.ONLINE_USER) {
                OrderSource.ONLINE_USER
            } else {
                OrderSource.OFFLINE_ADMIN
            }
            val adminLabel = if (cleanSumber == OrderSource.OFFLINE_ADMIN) {
                request.diinputOleh.trim().ifBlank { "Admin Koperasi" }.take(100)
            } else {
                "Mandiri (User)"
            }

            require(cleanPemesan.isNotBlank()) { "Nama pemesan wajib diisi." }
            require(cleanItem.isNotBlank()) { "Nama barang/seragam wajib diisi." }

            val now = System.currentTimeMillis()
            val ym = SimpleDateFormat("yyMM", Locale.US).format(Date(now))
            val orderId = "ORD-$ym-${Random.nextInt(1000, 9999)}"
            docPath = "users/$uid/orders/$orderId"

            val pendingSnap = ordersCollection(uid)
                .whereEqualTo("status", OrderStatus.PENDING)
                .get()
                .await()
            val pendingOrders = pendingSnap.toObjects(
                OrderEntity::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val kodeUnik: Int
            val totalBayar: Long
            val nomorVa: String
            val bankTujuan: String

            if (cleanMetode == PaymentMethod.BANK_UNIQUE_CODE) {
                val usedCodes = pendingOrders.map { it.kodeUnik }.filter { it > 0 }.toSet()
                val usedTotals = pendingOrders.map { it.totalBayar }.toSet()
                kodeUnik = allocateUniqueThreeDigitCode(cleanHarga, usedCodes, usedTotals)
                totalBayar = cleanHarga + kodeUnik
                nomorVa = ""
                bankTujuan = "BCA 7310-8842-91 a.n. Koperasi Sekolah"
            } else {
                kodeUnik = 0
                totalBayar = cleanHarga
                nomorVa = "8808$ym${Random.nextInt(100000, 999999)}"
                bankTujuan = "Midtrans / Xendit Virtual Account"
            }

            val createMap = buildOrderCreateMap(
                uid = uid,
                namaPemesan = cleanPemesan,
                idKelas = cleanKelas,
                namaItem = cleanItem,
                ukuran = cleanUkuran,
                hargaDasar = cleanHarga,
                kodeUnik = kodeUnik,
                totalBayar = totalBayar,
                metodeBayar = cleanMetode,
                nomorVa = nomorVa,
                bankTujuan = bankTujuan,
                waPembayar = cleanWa,
                catatanOffline = cleanCatatan,
                sumberOrder = cleanSumber,
                diinputOleh = adminLabel,
                status = OrderStatus.PENDING,
                dibayarOlehRekening = "",
                bankPengirim = "",
                deskripsiMutasi = "",
                includePaidAt = false
            )

            ordersCollection(uid).document(orderId).set(createMap).await()

            val requestJson = """
{
  "nama_pemesan": "${escapeJson(cleanPemesan)}",
  "id_kelas": "${escapeJson(cleanKelas)}",
  "item": "${escapeJson(cleanItem)}",
  "ukuran": "$cleanUkuran",
  "harga_dasar": $cleanHarga,
  "metode_bayar": "$cleanMetode",
  "sumber_order": "$cleanSumber",
  "diinput_oleh": "${escapeJson(adminLabel)}",
  "wa_pembayar": "${escapeJson(cleanWa)}"
}
            """.trimIndent()

            val responseJson = """
{
  "status": "CREATED",
  "order_id": "$orderId",
  "kode_unik": $kodeUnik,
  "total_bayar": $totalBayar,
  "nomor_va": "$nomorVa",
  "order_status": "PENDING"
}
            """.trimIndent()

            writeWebhookLog(
                uid = uid,
                endpoint = "POST /api/orders",
                httpStatus = 201,
                matchedOrderId = orderId,
                matchedPemesan = cleanPemesan,
                senderName = adminLabel,
                requestJson = requestJson,
                responseJson = responseJson
            )

            val createdOrder = OrderEntity(
                orderId = orderId,
                userId = uid,
                namaPemesan = cleanPemesan,
                idKelas = cleanKelas,
                namaItem = cleanItem,
                ukuran = cleanUkuran,
                hargaDasar = cleanHarga,
                kodeUnik = kodeUnik,
                totalBayar = totalBayar,
                metodeBayar = cleanMetode,
                nomorVa = nomorVa,
                bankTujuan = bankTujuan,
                waPembayar = cleanWa,
                catatanOffline = cleanCatatan,
                sumberOrder = cleanSumber,
                diinputOleh = adminLabel,
                status = OrderStatus.PENDING,
                dibayarOlehRekening = "",
                bankPengirim = "",
                deskripsiMutasi = "",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
                paidAt = null
            )

            Result.success(createdOrder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun processBankMutationWebhook(
        userId: String,
        amount: Long,
        senderName: String,
        bank: String,
        description: String
    ): Result<WebhookResult> {
        var currentPath = "users/$userId/orders"
        return try {
            val uid = requireUserId(userId)
            val cleanSender = senderName.trim().uppercase(Locale.getDefault()).take(120)
            val cleanBank = bank.trim().ifBlank { "BCA" }.take(60)
            val cleanDesc = description.trim().ifBlank { "TRF MUTASI OTOMATIS" }.take(240)
            val nowMillis = System.currentTimeMillis()

            val requestJson = """
{
  "amount": $amount,
  "sender_name": "${escapeJson(cleanSender)}",
  "bank": "${escapeJson(cleanBank)}",
  "description": "${escapeJson(cleanDesc)}"
}
            """.trimIndent()

            val matchingDocs = ordersCollection(uid)
                .whereEqualTo("totalBayar", amount)
                .get()
                .await()
                .toObjects(OrderEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

            val pendingOrder = matchingDocs.firstOrNull { it.status == OrderStatus.PENDING }
            if (pendingOrder != null) {
                currentPath = "users/$uid/orders/${pendingOrder.orderId}"
                ordersCollection(uid).document(pendingOrder.orderId).update(
                    mapOf(
                        "status" to OrderStatus.LUNAS,
                        "dibayarOlehRekening" to cleanSender,
                        "bankPengirim" to cleanBank,
                        "deskripsiMutasi" to cleanDesc,
                        "paidAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val updated = pendingOrder.copy(
                    status = OrderStatus.LUNAS,
                    dibayarOlehRekening = cleanSender,
                    bankPengirim = cleanBank,
                    deskripsiMutasi = cleanDesc,
                    paidAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )

                val responseJson = """
{
  "status": "MATCHED_PAID",
  "order_id": "${updated.orderId}",
  "nama_pemesan_terkunci": "${escapeJson(updated.namaPemesan)}",
  "dibayar_oleh_rekening": "${escapeJson(cleanSender)}",
  "bank_pengirim": "${escapeJson(cleanBank)}",
  "amount_matched": $amount,
  "order_status": "LUNAS",
  "paid_at": "${formatIsoTimestamp(nowMillis)}"
}
                """.trimIndent()

                val log = writeWebhookLog(
                    uid = uid,
                    endpoint = "POST /api/webhook/mutasi-bank",
                    httpStatus = 200,
                    matchedOrderId = updated.orderId,
                    matchedPemesan = updated.namaPemesan,
                    senderName = cleanSender,
                    requestJson = requestJson,
                    responseJson = responseJson
                )

                return Result.success(
                    WebhookResult(
                        success = true,
                        httpStatus = 200,
                        message = "LUNAS! Pesanan ${updated.namaPemesan} (${updated.orderId}) cocok dengan mutasi dari $cleanSender.",
                        updatedOrder = updated,
                        log = log
                    )
                )
            }

            val alreadyPaid = matchingDocs.firstOrNull { it.status == OrderStatus.LUNAS }
            if (alreadyPaid != null) {
                val responseJson = """
{
  "status": "ALREADY_PAID",
  "order_id": "${alreadyPaid.orderId}",
  "nama_pemesan": "${escapeJson(alreadyPaid.namaPemesan)}",
  "dibayar_oleh_rekening": "${escapeJson(alreadyPaid.dibayarOlehRekening)}",
  "message": "Tagihan dengan nominal ini sudah berstatus LUNAS sebelumnya."
}
                """.trimIndent()

                val log = writeWebhookLog(
                    uid = uid,
                    endpoint = "POST /api/webhook/mutasi-bank",
                    httpStatus = 409,
                    matchedOrderId = alreadyPaid.orderId,
                    matchedPemesan = alreadyPaid.namaPemesan,
                    senderName = cleanSender,
                    requestJson = requestJson,
                    responseJson = responseJson
                )

                return Result.success(
                    WebhookResult(
                        success = false,
                        httpStatus = 409,
                        message = "Tagihan ${alreadyPaid.namaPemesan} (${formatRupiah(amount)}) sudah LUNAS sebelumnya.",
                        updatedOrder = alreadyPaid,
                        log = log
                    )
                )
            }

            val responseJson = """
{
  "status": "UNMATCHED",
  "amount": $amount,
  "sender_name": "${escapeJson(cleanSender)}",
  "message": "Tidak ada tagihan PENDING yang cocok dengan nominal persis ${formatRupiah(amount)}."
}
            """.trimIndent()

            val log = writeWebhookLog(
                uid = uid,
                endpoint = "POST /api/webhook/mutasi-bank",
                httpStatus = 404,
                matchedOrderId = "-",
                matchedPemesan = "Tidak Cocok",
                senderName = cleanSender,
                requestJson = requestJson,
                responseJson = responseJson
            )

            Result.success(
                WebhookResult(
                    success = false,
                    httpStatus = 404,
                    message = "Tidak ditemukan tagihan PENDING dengan nominal persis ${formatRupiah(amount)}.",
                    updatedOrder = null,
                    log = log
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun processPaymentGatewayWebhook(
        userId: String,
        orderIdOrVa: String,
        provider: String,
        senderName: String
    ): Result<WebhookResult> {
        var currentPath = "users/$userId/orders"
        return try {
            val uid = requireUserId(userId)
            val cleanId = orderIdOrVa.trim().take(128)
            val cleanSender = senderName.trim().uppercase(Locale.getDefault())
                .ifBlank { "PEMBAYAR VA ONLINE" }.take(120)
            val cleanProvider = provider.trim().ifBlank { "Midtrans VA" }.take(60)
            val nowMillis = System.currentTimeMillis()

            val requestJson = """
{
  "provider": "${escapeJson(cleanProvider)}",
  "order_id_or_va": "${escapeJson(cleanId)}",
  "transaction_status": "settlement",
  "sender_name": "${escapeJson(cleanSender)}"
}
            """.trimIndent()

            val allSnap = ordersCollection(uid).get().await()
            val allUserOrders = allSnap.toObjects(
                OrderEntity::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val found = allUserOrders.firstOrNull {
                it.orderId.equals(cleanId, ignoreCase = true) ||
                    (it.nomorVa.isNotBlank() && it.nomorVa == cleanId)
            }

            if (found == null) {
                val responseJson = """
{
  "status": "NOT_FOUND",
  "order_id_or_va": "${escapeJson(cleanId)}",
  "message": "Order ID atau Nomor Virtual Account tidak ditemukan."
}
                """.trimIndent()
                val log = writeWebhookLog(
                    uid = uid,
                    endpoint = "POST /api/webhook/payment-gateway",
                    httpStatus = 404,
                    matchedOrderId = cleanId,
                    matchedPemesan = "Tidak Ditemukan",
                    senderName = cleanSender,
                    requestJson = requestJson,
                    responseJson = responseJson
                )
                return Result.success(
                    WebhookResult(
                        success = false,
                        httpStatus = 404,
                        message = "Order ID / Nomor VA '$cleanId' tidak ditemukan.",
                        updatedOrder = null,
                        log = log
                    )
                )
            }

            if (found.status == OrderStatus.LUNAS) {
                val responseJson = """
{
  "status": "ALREADY_SETTLED",
  "order_id": "${found.orderId}",
  "nama_pemesan": "${escapeJson(found.namaPemesan)}",
  "message": "Pesanan ini sudah dilunasi sebelumnya."
}
                """.trimIndent()
                val log = writeWebhookLog(
                    uid = uid,
                    endpoint = "POST /api/webhook/payment-gateway",
                    httpStatus = 409,
                    matchedOrderId = found.orderId,
                    matchedPemesan = found.namaPemesan,
                    senderName = cleanSender,
                    requestJson = requestJson,
                    responseJson = responseJson
                )
                return Result.success(
                    WebhookResult(
                        success = false,
                        httpStatus = 409,
                        message = "Pesanan ${found.namaPemesan} (${found.orderId}) sudah berstatus LUNAS.",
                        updatedOrder = found,
                        log = log
                    )
                )
            }

            currentPath = "users/$uid/orders/${found.orderId}"
            val desc = "VA Settlement via $cleanProvider".take(240)
            ordersCollection(uid).document(found.orderId).update(
                mapOf(
                    "status" to OrderStatus.LUNAS,
                    "dibayarOlehRekening" to cleanSender,
                    "bankPengirim" to cleanProvider,
                    "deskripsiMutasi" to desc,
                    "paidAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val updated = found.copy(
                status = OrderStatus.LUNAS,
                dibayarOlehRekening = cleanSender,
                bankPengirim = cleanProvider,
                deskripsiMutasi = desc,
                paidAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )

            val responseJson = """
{
  "status": "SETTLEMENT_OK",
  "provider": "${escapeJson(cleanProvider)}",
  "order_id": "${updated.orderId}",
  "nomor_va": "${updated.nomorVa}",
  "nama_pemesan_terkunci": "${escapeJson(updated.namaPemesan)}",
  "dibayar_oleh_rekening": "${escapeJson(cleanSender)}",
  "gross_amount": ${updated.totalBayar},
  "order_status": "LUNAS",
  "paid_at": "${formatIsoTimestamp(nowMillis)}"
}
            """.trimIndent()

            val log = writeWebhookLog(
                uid = uid,
                endpoint = "POST /api/webhook/payment-gateway",
                httpStatus = 200,
                matchedOrderId = updated.orderId,
                matchedPemesan = updated.namaPemesan,
                senderName = cleanSender,
                requestJson = requestJson,
                responseJson = responseJson
            )

            Result.success(
                WebhookResult(
                    success = true,
                    httpStatus = 200,
                    message = "VA LUNAS! Pesanan ${updated.namaPemesan} (${updated.orderId}) dikonfirmasi via $cleanProvider.",
                    updatedOrder = updated,
                    log = log
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(userId: String, orderId: String): Result<Unit> {
        var docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Order ID wajib diisi." }
            docPath = "users/$uid/orders/$orderId"
            ordersCollection(uid).document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearWebhookLogs(userId: String): Result<Unit> {
        var currentPath = "users/$userId/webhook_logs"
        return try {
            val uid = requireUserId(userId)
            currentPath = "users/$uid/webhook_logs"
            val snap = webhookLogsCollection(uid).get().await()
            if (snap.isEmpty) return Result.success(Unit)
            val batch = db.batch()
            snap.documents.forEach { doc -> batch.delete(doc.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    private suspend fun writeWebhookLog(
        uid: String,
        endpoint: String,
        httpStatus: Int,
        matchedOrderId: String,
        matchedPemesan: String,
        senderName: String,
        requestJson: String,
        responseJson: String
    ): WebhookLogEntity {
        val logId = "log_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}"
        val payload = buildWebhookLogCreateMap(
            uid = uid,
            endpoint = endpoint.take(120),
            httpStatus = httpStatus,
            matchedOrderId = matchedOrderId.take(128),
            matchedPemesan = matchedPemesan.take(120),
            senderName = senderName.take(120),
            requestJson = requestJson.take(4000),
            responseJson = responseJson.take(4000)
        )
        webhookLogsCollection(uid).document(logId).set(payload).await()
        return WebhookLogEntity(
            id = logId,
            userId = uid,
            endpoint = endpoint,
            httpStatus = httpStatus,
            matchedOrderId = matchedOrderId,
            matchedPemesan = matchedPemesan,
            senderName = senderName,
            requestJson = requestJson,
            responseJson = responseJson,
            createdAt = Timestamp.now()
        )
    }

    private fun buildOrderCreateMap(
        uid: String,
        namaPemesan: String,
        idKelas: String,
        namaItem: String,
        ukuran: String,
        hargaDasar: Long,
        kodeUnik: Int,
        totalBayar: Long,
        metodeBayar: String,
        nomorVa: String,
        bankTujuan: String,
        waPembayar: String,
        catatanOffline: String,
        sumberOrder: String,
        diinputOleh: String,
        status: String,
        dibayarOlehRekening: String,
        bankPengirim: String,
        deskripsiMutasi: String,
        includePaidAt: Boolean
    ): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "namaPemesan" to namaPemesan,
            "idKelas" to idKelas,
            "namaItem" to namaItem,
            "ukuran" to ukuran,
            "hargaDasar" to hargaDasar,
            "kodeUnik" to kodeUnik,
            "totalBayar" to totalBayar,
            "metodeBayar" to metodeBayar,
            "nomorVa" to nomorVa,
            "bankTujuan" to bankTujuan,
            "waPembayar" to waPembayar,
            "catatanOffline" to catatanOffline,
            "sumberOrder" to sumberOrder,
            "diinputOleh" to diinputOleh,
            "status" to status,
            "dibayarOlehRekening" to dibayarOlehRekening,
            "bankPengirim" to bankPengirim,
            "deskripsiMutasi" to deskripsiMutasi,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includePaidAt) {
            map["paidAt"] = FieldValue.serverTimestamp()
        }
        return map
    }

    private fun buildWebhookLogCreateMap(
        uid: String,
        endpoint: String,
        httpStatus: Int,
        matchedOrderId: String,
        matchedPemesan: String,
        senderName: String,
        requestJson: String,
        responseJson: String
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "endpoint" to endpoint,
        "httpStatus" to httpStatus,
        "matchedOrderId" to matchedOrderId,
        "matchedPemesan" to matchedPemesan,
        "senderName" to senderName,
        "requestJson" to requestJson,
        "responseJson" to responseJson,
        "createdAt" to FieldValue.serverTimestamp()
    )

    private fun allocateUniqueThreeDigitCode(
        hargaDasar: Long,
        usedCodes: Set<Int>,
        usedAmounts: Set<Long>
    ): Int {
        repeat(200) {
            val candidate = Random.nextInt(101, 999)
            if (candidate !in usedCodes && (hargaDasar + candidate) !in usedAmounts) {
                return candidate
            }
        }
        for (code in 101..999) {
            if ((hargaDasar + code) !in usedAmounts) return code
        }
        return Random.nextInt(101, 999)
    }

    private fun escapeJson(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", " ")
            .replace("\r", "")
    }
}

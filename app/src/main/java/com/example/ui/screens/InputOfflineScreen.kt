package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AVAILABLE_SIZES
import com.example.data.DEFAULT_CATALOG_PRESETS
import com.example.data.OrderCreationRequest
import com.example.data.OrderEntity
import com.example.data.OrderSource
import com.example.data.PaymentMethod
import com.example.data.formatRupiah
import com.example.ui.auth.UserRole
import com.example.ui.components.SectionHeading
import com.example.ui.components.SourceBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.UniqueAmountDisplay
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun InputOfflineScreen(
    recentOrders: List<OrderEntity>,
    userRole: UserRole = UserRole.ADMIN,
    onSubmitOrder: (OrderCreationRequest, () -> Unit) -> Unit,
    onOpenInvoice: (OrderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialSource = if (userRole == UserRole.WALI_SANTRI) OrderSource.ONLINE_USER else OrderSource.OFFLINE_ADMIN
    var sumberOrder by rememberSaveable(userRole) { mutableStateOf(initialSource) }
    var diinputOleh by rememberSaveable(userRole) { mutableStateOf(userRole.defaultOperatorName) }
    var namaPemesan by rememberSaveable { mutableStateOf("") }
    var idKelas by rememberSaveable { mutableStateOf("") }
    var namaItem by rememberSaveable { mutableStateOf("Baju Eiger") }
    var ukuran by rememberSaveable { mutableStateOf("XL") }
    var hargaDasarText by rememberSaveable { mutableStateOf("185000") }
    var waPembayar by rememberSaveable { mutableStateOf("") }
    var catatanOffline by rememberSaveable { mutableStateOf("") }
    var metodeBayar by rememberSaveable { mutableStateOf(PaymentMethod.BANK_UNIQUE_CODE) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_orderpay_banner_1795835442035),
                        contentDescription = stringResource(R.string.cd_banner_illustration),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        EmeraldDeep.copy(alpha = 0.94f),
                                        EmeraldDeep.copy(alpha = 0.78f),
                                        EmeraldPrimary.copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "HYBRID ORDER-TO-PAY ENGINE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldSoft,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Input Offline Admin, Bayar Online Wali",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = "Nama pemesan terkunci di database meski pembayaran masuk dari rekening orang tua atau pihak ketiga.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }
            }

            // Source Order Selector Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeading(
                                title = "Sumber Input Pesanan",
                                subtitle = "Penanda otomatis sumber transaksi"
                            )
                            AssistChip(
                                onClick = {
                                    sumberOrder = OrderSource.OFFLINE_ADMIN
                                    diinputOleh = "Admin Koperasi"
                                    namaPemesan = "Feriyanto"
                                    idKelas = "XII IPA 2 / 2026-041"
                                    namaItem = "Baju Eiger"
                                    ukuran = "XL"
                                    hargaDasarText = "185000"
                                    waPembayar = "081234567890"
                                    catatanOffline = "Ambil di ruang koperasi setelah transfer ortu."
                                    metodeBayar = PaymentMethod.BANK_UNIQUE_CODE
                                },
                                label = { Text("Contoh Feriyanto", style = MaterialTheme.typography.labelSmall) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("fill_sample_feriyanto_button")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SourceOptionCard(
                                title = "OFFLINE_ADMIN",
                                subtitle = "Input tatap muka oleh admin",
                                selected = sumberOrder == OrderSource.OFFLINE_ADMIN,
                                icon = Icons.Filled.Storefront,
                                onClick = { sumberOrder = OrderSource.OFFLINE_ADMIN },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("source_offline_admin_card")
                            )
                            SourceOptionCard(
                                title = "ONLINE_USER",
                                subtitle = "Simulasi input mandiri user",
                                selected = sumberOrder == OrderSource.ONLINE_USER,
                                icon = Icons.Outlined.Language,
                                onClick = { sumberOrder = OrderSource.ONLINE_USER },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("source_online_user_card")
                            )
                        }

                        if (sumberOrder == OrderSource.OFFLINE_ADMIN) {
                            OutlinedTextField(
                                value = diinputOleh,
                                onValueChange = { diinputOleh = it },
                                label = { Text("Diinput Oleh (Nama Admin)") },
                                leadingIcon = {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_name_input")
                            )
                        }
                    }
                }
            }

            // Main Fast Order Form Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionHeading(
                            title = "Detail Pemesan & Barang",
                            subtitle = "Nama pemesan akan dikunci sebagai pemilik pesanan"
                        )

                        OutlinedTextField(
                            value = namaPemesan,
                            onValueChange = { namaPemesan = it },
                            label = { Text("Nama Pemesan *") },
                            placeholder = { Text("Contoh: Feriyanto") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("nama_pemesan_input")
                        )

                        OutlinedTextField(
                            value = idKelas,
                            onValueChange = { idKelas = it },
                            label = { Text("ID / Kelas / Unit") },
                            placeholder = { Text("Contoh: XII IPA 2 / 2026-041") },
                            leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("id_kelas_input")
                        )

                        // Quick Catalog Chips
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Pilih Cepat Barang / Seragam",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DEFAULT_CATALOG_PRESETS.forEach { preset ->
                                    val selected = namaItem.equals(preset.name, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            namaItem = preset.name
                                            hargaDasarText = preset.defaultPrice.toString()
                                        },
                                        label = {
                                            Text("${preset.name} • ${formatRupiah(preset.defaultPrice)}")
                                        },
                                        modifier = Modifier.testTag("preset_${preset.name.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = namaItem,
                            onValueChange = { namaItem = it },
                            label = { Text("Nama Barang / Seragam *") },
                            placeholder = { Text("Contoh: Baju Eiger") },
                            leadingIcon = { Icon(Icons.Filled.Checkroom, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("nama_item_input")
                        )

                        // Size Chips S - XXL
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Ukuran",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AVAILABLE_SIZES.forEach { sizeOption ->
                                    val isSelected = ukuran == sizeOption
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { ukuran = sizeOption },
                                        label = {
                                            Text(
                                                text = sizeOption,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("size_chip_${sizeOption.lowercase()}")
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = hargaDasarText,
                            onValueChange = { input ->
                                hargaDasarText = input.filter { it.isDigit() }
                            },
                            label = { Text("Harga Dasar (Rp) *") },
                            prefix = { Text("Rp ", fontFamily = JetBrainsMonoFontFamily) },
                            supportingText = {
                                val parsed = hargaDasarText.toLongOrNull() ?: 0L
                                Text(
                                    text = if (metodeBayar == PaymentMethod.BANK_UNIQUE_CODE) {
                                        "Estimasi tagihan: ${formatRupiah(parsed)} + 3 digit kode unik otomatis"
                                    } else {
                                        "Tagihan VA persis: ${formatRupiah(parsed)} (tanpa kode unik)"
                                    }
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("harga_dasar_input")
                        )

                        OutlinedTextField(
                            value = waPembayar,
                            onValueChange = { input ->
                                waPembayar = input.filter { it.isDigit() || it == '+' }
                            },
                            label = { Text("Nomor WhatsApp Pengirim Dana (Ortu/Wali)") },
                            placeholder = { Text("Contoh: 081234567890") },
                            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wa_pembayar_input")
                        )

                        OutlinedTextField(
                            value = catatanOffline,
                            onValueChange = { catatanOffline = it },
                            label = { Text("Catatan Offline (Opsional)") },
                            placeholder = { Text("Contoh: Ambil di ruang TU setelah ortu transfer") },
                            leadingIcon = { Icon(Icons.Filled.Notes, contentDescription = null) },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catatan_offline_input")
                        )
                    }
                }
            }

            // Automatic Payment Detection Method Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeading(
                            title = "Metode Deteksi Pembayaran Otomatis",
                            subtitle = "Sistem otomatis mencocokkan dana masuk dari rekening siapa pun"
                        )

                        PaymentMethodOptionCard(
                            title = "Transfer Bank + 3 Digit Kode Unik",
                            description = "Menambahkan 3 digit acak (101–999) yang belum dipakai tagihan PENDING lain. Cocok untuk webhook mutasi bank.",
                            badgeText = "ZERO FEE",
                            selected = metodeBayar == PaymentMethod.BANK_UNIQUE_CODE,
                            accentColor = MaterialTheme.colorScheme.primary,
                            icon = Icons.Filled.AccountBalance,
                            onClick = { metodeBayar = PaymentMethod.BANK_UNIQUE_CODE },
                            modifier = Modifier.testTag("method_bank_unique_code_card")
                        )

                        PaymentMethodOptionCard(
                            title = "Virtual Account (Payment Gateway)",
                            description = "Membuat Nomor VA unik (Midtrans / Xendit) yang terhubung ke Order ID. Cocok untuk webhook payment gateway.",
                            badgeText = "INSTAN VA",
                            selected = metodeBayar == PaymentMethod.VIRTUAL_ACCOUNT,
                            accentColor = IndigoAccent,
                            icon = Icons.Filled.CreditCard,
                            onClick = { metodeBayar = PaymentMethod.VIRTUAL_ACCOUNT },
                            modifier = Modifier.testTag("method_virtual_account_card")
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = {
                                val parsedHarga = hargaDasarText.toLongOrNull() ?: 0L
                                onSubmitOrder(
                                    OrderCreationRequest(
                                        namaPemesan = namaPemesan,
                                        idKelas = idKelas,
                                        namaItem = namaItem,
                                        ukuran = ukuran,
                                        hargaDasar = parsedHarga,
                                        waPembayar = waPembayar,
                                        catatanOffline = catatanOffline,
                                        metodeBayar = metodeBayar,
                                        sumberOrder = sumberOrder,
                                        diinputOleh = diinputOleh
                                    )
                                ) {
                                    // Reset customer-specific fields after saving
                                    namaPemesan = ""
                                    idKelas = ""
                                    waPembayar = ""
                                    catatanOffline = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("submit_order_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_save_order),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Recent Invoices Quick Strip
            if (recentOrders.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeading(
                            title = "Tagihan Terbaru (Klik untuk Kirim WA)",
                            subtitle = "Akses cepat kartu invoice digital"
                        )
                        recentOrders.take(2).forEach { order ->
                            Surface(
                                onClick = { onOpenInvoice(order) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recent_order_${order.orderId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = order.namaPemesan,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                            )
                                            SourceBadge(sumberOrder = order.sumberOrder)
                                        }
                                        Text(
                                            text = "${order.namaItem} (${order.ukuran}) • ${order.orderId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        UniqueAmountDisplay(
                                            amount = order.totalBayar,
                                            hasUniqueCode = order.metodeBayar == PaymentMethod.BANK_UNIQUE_CODE,
                                            fontSize = 15.sp
                                        )
                                    }
                                    StatusPill(status = order.status)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val bgColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PaymentMethodOptionCard(
    title: String,
    description: String,
    badgeText: String,
    selected: Boolean,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accentColor.copy(alpha = 0.08f) else Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.8.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

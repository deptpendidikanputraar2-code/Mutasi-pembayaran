package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AVAILABLE_BANKS
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.PAYMENT_GATEWAY_PROVIDERS
import com.example.data.PaymentMethod
import com.example.data.WebhookLogEntity
import com.example.data.formatRupiah
import com.example.data.formatTimeOnly
import com.example.ui.WebhookMode
import com.example.ui.WebhookPrefill
import com.example.ui.components.HttpStatusBadge
import com.example.ui.components.SectionHeading
import com.example.ui.theme.ConsoleBackground
import com.example.ui.theme.ConsoleHeader
import com.example.ui.theme.ConsoleKey
import com.example.ui.theme.ConsoleString
import com.example.ui.theme.ConsoleText
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFontFamily

private val THIRD_PARTY_SENDER_PRESETS = listOf(
    "HJ. SITI AMINAH",
    "BUDI SANTOSO (ORTU)",
    "RAHMAWATI WALI"
)

@Composable
fun WebhookSimulatorScreen(
    allOrders: List<OrderEntity>,
    prefill: WebhookPrefill,
    latestLog: WebhookLogEntity?,
    webhookLogs: List<WebhookLogEntity>,
    onUpdatePrefill: ((WebhookPrefill) -> WebhookPrefill) -> Unit,
    onTriggerBankMutation: () -> Unit,
    onTriggerPaymentGateway: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingOrders = allOrders.filter { it.status == OrderStatus.PENDING }
    val activeLog = latestLog ?: webhookLogs.firstOrNull()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Endpoint Selector & Quick Pending Order Picker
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
                            title = "Simulator Webhook Pembayaran",
                            subtitle = "Uji transfer dari rekening orang tua/pihak lain — status pemesan otomatis berubah LUNAS!"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WebhookMode.entries.forEach { mode ->
                                val selected = prefill.mode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdatePrefill { it.copy(mode = mode) } },
                                    label = {
                                        Text(
                                            text = mode.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (mode == WebhookMode.BANK_MUTATION) {
                                                Icons.Filled.AccountBalance
                                            } else {
                                                Icons.Filled.CreditCard
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (mode == WebhookMode.BANK_MUTATION) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            IndigoAccent
                                        },
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("webhook_mode_${mode.name.lowercase()}")
                                )
                            }
                        }

                        // Quick 1-Tap Pending Order Selector
                        if (pendingOrders.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Pilih Tagihan PENDING (Isi Otomatis 1-Klik):",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pendingOrders.forEach { pending ->
                                        val isUnique = pending.metodeBayar == PaymentMethod.BANK_UNIQUE_CODE
                                        AssistChip(
                                            onClick = {
                                                if (isUnique) {
                                                    onUpdatePrefill {
                                                        it.copy(
                                                            mode = WebhookMode.BANK_MUTATION,
                                                            amountText = pending.totalBayar.toString(),
                                                            description = "TRF ORTU ${pending.namaItem.uppercase()} ${pending.namaPemesan.uppercase()}"
                                                        )
                                                    }
                                                } else {
                                                    onUpdatePrefill {
                                                        it.copy(
                                                            mode = WebhookMode.PAYMENT_GATEWAY,
                                                            orderIdOrVa = pending.nomorVa.ifBlank { pending.orderId }
                                                        )
                                                    }
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.Bolt,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (isUnique) {
                                                        "${pending.namaPemesan} • ${formatRupiah(pending.totalBayar)}"
                                                    } else {
                                                        "${pending.namaPemesan} • VA ${pending.orderId}"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontFamily = JetBrainsMonoFontFamily
                                                    )
                                                )
                                            },
                                            modifier = Modifier.testTag("pending_quick_fill_${pending.orderId}")
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "Semua pesanan saat ini sudah LUNAS! Buat pesanan baru di Tab Input Order untuk menguji webhook lagi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Webhook Form Card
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
                        val endpointPath = if (prefill.mode == WebhookMode.BANK_MUTATION) {
                            "POST /api/webhook/mutasi-bank"
                        } else {
                            "POST /api/webhook/payment-gateway"
                        }

                        Surface(
                            color = ConsoleBackground,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Terminal,
                                    contentDescription = null,
                                    tint = ConsoleString,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = endpointPath,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = ConsoleString
                                )
                            }
                        }

                        if (prefill.mode == WebhookMode.BANK_MUTATION) {
                            OutlinedTextField(
                                value = prefill.amountText,
                                onValueChange = { input ->
                                    onUpdatePrefill { it.copy(amountText = input.filter { ch -> ch.isDigit() }) }
                                },
                                label = { Text("Nominal Kredit Masuk (amount) *") },
                                placeholder = { Text("Contoh: 185317") },
                                prefix = { Text("Rp ", fontFamily = JetBrainsMonoFontFamily) },
                                supportingText = {
                                    Text("Masukkan nominal persis termasuk 3 digit kode unik tagihan.")
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("webhook_amount_input")
                            )
                        } else {
                            OutlinedTextField(
                                value = prefill.orderIdOrVa,
                                onValueChange = { input ->
                                    onUpdatePrefill { it.copy(orderIdOrVa = input) }
                                },
                                label = { Text("Order ID atau Nomor Virtual Account *") },
                                placeholder = { Text("Contoh: ORD-2611-4088 atau 8808...") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("webhook_order_or_va_input")
                            )
                        }

                        // Third-party Sender Name input + quick presets
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = prefill.senderName,
                                onValueChange = { input ->
                                    onUpdatePrefill { it.copy(senderName = input) }
                                },
                                label = { Text("Nama Rekening Pengirim Dana (sender_name) *") },
                                placeholder = { Text("Nama orang tua / pihak lain (beda dari pemesan)") },
                                leadingIcon = { Icon(Icons.Filled.PersonPin, contentDescription = null) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("webhook_sender_name_input")
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                THIRD_PARTY_SENDER_PRESETS.forEach { presetSender ->
                                    AssistChip(
                                        onClick = { onUpdatePrefill { it.copy(senderName = presetSender) } },
                                        label = { Text(presetSender, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }

                        if (prefill.mode == WebhookMode.BANK_MUTATION) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Bank Pengirim (bank)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AVAILABLE_BANKS.forEach { bankName ->
                                        FilterChip(
                                            selected = prefill.bank == bankName,
                                            onClick = { onUpdatePrefill { it.copy(bank = bankName) } },
                                            label = { Text(bankName) },
                                            modifier = Modifier.testTag("bank_chip_${bankName.lowercase()}")
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = prefill.description,
                                onValueChange = { input ->
                                    onUpdatePrefill { it.copy(description = input) }
                                },
                                label = { Text("Berita / Deskripsi Mutasi (description)") },
                                leadingIcon = { Icon(Icons.Filled.Description, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("webhook_description_input")
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Provider Payment Gateway",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PAYMENT_GATEWAY_PROVIDERS.forEach { provider ->
                                        FilterChip(
                                            selected = prefill.provider == provider,
                                            onClick = { onUpdatePrefill { it.copy(provider = provider) } },
                                            label = { Text(provider) }
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (prefill.mode == WebhookMode.BANK_MUTATION) {
                                    onTriggerBankMutation()
                                } else {
                                    onTriggerPaymentGateway()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("send_webhook_signal_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (prefill.mode == WebhookMode.BANK_MUTATION) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    IndigoAccent
                                },
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (prefill.mode == WebhookMode.BANK_MUTATION) {
                                    "Kirim Sinyal Webhook Mutasi Bank"
                                } else {
                                    "Kirim Notifikasi Payment Gateway VA"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Live JSON Response Inspector
            if (activeLog != null) {
                item {
                    WebhookJsonConsoleCard(log = activeLog, isHighlighted = true)
                }
            }

            // History Logs Header
            if (webhookLogs.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeading(
                            title = "Riwayat Log API & Webhook (${webhookLogs.size})",
                            subtitle = "Audit payload JSON real-time"
                        )
                        TextButton(
                            onClick = onClearLogs,
                            modifier = Modifier.testTag("clear_webhook_logs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bersihkan")
                        }
                    }
                }

                items(webhookLogs.drop(1), key = { it.id }) { log ->
                    WebhookJsonConsoleCard(log = log, isHighlighted = false)
                }
            }
        }
    }
}

@Composable
private fun WebhookJsonConsoleCard(
    log: WebhookLogEntity,
    isHighlighted: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ConsoleBackground)
            .testTag("webhook_console_log_${log.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ConsoleHeader)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isHighlighted) "LIVE WEBHOOK • ${log.endpoint}" else log.endpoint,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ConsoleKey
                )
                Text(
                    text = "${formatTimeOnly(log.timestampMillis)} • Pemesan: ${log.matchedPemesan} (${log.matchedOrderId})",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            HttpStatusBadge(httpStatus = log.httpStatus)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "// REQUEST PAYLOAD",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = ConsoleKey
            )
            Text(
                text = log.requestJson,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                ),
                color = ConsoleText
            )

            Text(
                text = "// SERVER RESPONSE",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = ConsoleString
            )
            Text(
                text = log.responseJson,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                ),
                color = ConsoleString
            )
        }
    }
}

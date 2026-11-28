package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.OrderEntity
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.buildWhatsAppInvoiceText
import com.example.data.buildWhatsAppUrl
import com.example.data.formatRupiah
import com.example.data.formatShortDateTime
import com.example.ui.ToastTone
import com.example.ui.theme.AmberOnSoft
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WhatsAppGreen

@Composable
fun InvoiceDigitalDialog(
    order: OrderEntity,
    onDismiss: () -> Unit,
    onTestInWebhook: (OrderEntity) -> Unit,
    onDeleteOrder: (OrderEntity) -> Unit,
    onShowToast: (String, String, ToastTone) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isUniqueCode = order.metodeBayar == PaymentMethod.BANK_UNIQUE_CODE
    val isPaid = order.status == OrderStatus.LUNAS

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("invoice_digital_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Top emerald gradient invoice header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmeraldDeep, EmeraldPrimary)
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "KARTU TAGIHAN DIGITAL",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 1.4.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = EmeraldSoft
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = order.orderId,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(order.orderId))
                                            onShowToast("Order ID Disalin", order.orderId, ToastTone.INFO)
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .testTag("copy_order_id_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = stringResource(R.string.cd_copy_order_id),
                                            tint = Color.White.copy(alpha = 0.88f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_invoice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = Color.White
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(status = order.status)
                            SourceBadge(sumberOrder = order.sumberOrder)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Pemesan Terkunci Card
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Pemesan (Terkunci)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = order.namaPemesan,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "ID / Kelas: ${order.idKelas.ifBlank { "-" }}  •  Input: ${order.diinputOleh}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Checkroom,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${order.namaItem} — Ukuran ${order.ukuran}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Harga dasar: ${formatRupiah(order.hargaDasar)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (order.catatanOffline.isNotBlank()) {
                                Text(
                                    text = "Catatan: ${order.catatanOffline}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Nominal Transfer / VA Highlight Box
                    Surface(
                        color = if (isUniqueCode) AmberSoft.copy(alpha = 0.45f) else IndigoSoft.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.5.dp,
                            if (isUniqueCode) AmberOnSoft.copy(alpha = 0.3f) else IndigoAccent.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountBalance,
                                        contentDescription = null,
                                        tint = if (isUniqueCode) AmberOnSoft else IndigoAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isUniqueCode) {
                                            "NOMINAL TRANSFER + KODE UNIK"
                                        } else {
                                            "VIRTUAL ACCOUNT (PAYMENT GATEWAY)"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = if (isUniqueCode) AmberOnSoft else IndigoAccent
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val copyVal = if (isUniqueCode) order.totalBayar.toString() else order.nomorVa
                                        clipboard.setText(AnnotatedString(copyVal))
                                        onShowToast(
                                            if (isUniqueCode) "Nominal Disalin" else "Nomor VA Disalin",
                                            copyVal,
                                            ToastTone.INFO
                                        )
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("copy_payment_target_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = stringResource(
                                            if (isUniqueCode) R.string.cd_copy_amount else R.string.cd_copy_va
                                        ),
                                        tint = if (isUniqueCode) AmberOnSoft else IndigoAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (isUniqueCode) {
                                UniqueAmountDisplay(
                                    amount = order.totalBayar,
                                    hasUniqueCode = true,
                                    fontSize = 26.sp,
                                    primaryTextColor = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Transfer TEPAT hingga 3 digit kode unik (${order.kodeUnik}) ke ${order.bankTujuan}. Pembayaran dari rekening orang tua/wali akan otomatis melunasi pesanan ${order.namaPemesan}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = order.nomorVa,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = IndigoAccent
                                )
                                Text(
                                    text = "Total Tagihan: ${formatRupiah(order.totalBayar)}  •  ${order.bankTujuan}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Audit Payer Box when LUNAS
                    if (isPaid) {
                        Surface(
                            color = EmeraldSoft.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = EmeraldDeep,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "TERVERIFIKASI OTOMATIS (AUDIT PENGIRIM)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldDeep
                                    )
                                    Text(
                                        text = "Dibayar oleh Rek: ${order.dibayarOlehRekening} (${order.bankPengirim})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldDeep
                                    )
                                    Text(
                                        text = "Jam Lunas: ${order.paidAtMillis?.let { formatShortDateTime(it) } ?: "-"} • Nama pemesan tetap terkunci: ${order.namaPemesan}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldDeep.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    // 1-Click WhatsApp Share CTA
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val waUrl = buildWhatsAppUrl(order)
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))
                                    context.startActivity(intent)
                                    onShowToast(
                                        "Membuka WhatsApp",
                                        "Tagihan siap dikirim ke ${order.waPembayar.ifBlank { "kontak pilihan" }}.",
                                        ToastTone.SUCCESS
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    clipboard.setText(AnnotatedString(buildWhatsAppInvoiceText(order)))
                                    onShowToast(
                                        "Teks Tagihan Disalin",
                                        "WhatsApp/Browser tidak terpasang di emulator. Teks tagihan disalin ke clipboard.",
                                        ToastTone.INFO
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("send_whatsapp_invoice_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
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
                                text = stringResource(R.string.action_send_whatsapp),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(buildWhatsAppInvoiceText(order)))
                                    onShowToast(
                                        "Teks Tagihan Disalin",
                                        "Siap ditempel langsung ke chat WhatsApp orang tua/wali.",
                                        ToastTone.SUCCESS
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("copy_invoice_text_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Salin Teks", maxLines = 1)
                            }

                            if (!isPaid) {
                                OutlinedButton(
                                    onClick = { onTestInWebhook(order) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("invoice_test_webhook_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Science,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Uji Webhook", maxLines = 1)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WA Ortu/Wali: ${order.waPembayar.ifBlank { "Belum diisi" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { onDeleteOrder(order) },
                                modifier = Modifier.testTag("delete_invoice_order_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_order),
                                    tint = CoralError,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Hapus", color = CoralError)
                            }
                        }
                    }
                }
            }
        }
    }
}

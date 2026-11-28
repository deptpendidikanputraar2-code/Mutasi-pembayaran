package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object OrderSource {
    const val OFFLINE_ADMIN = "OFFLINE_ADMIN"
    const val ONLINE_USER = "ONLINE_USER"
}

object PaymentMethod {
    const val BANK_UNIQUE_CODE = "BANK_UNIQUE_CODE"
    const val VIRTUAL_ACCOUNT = "VIRTUAL_ACCOUNT"
}

object OrderStatus {
    const val PENDING = "PENDING"
    const val LUNAS = "LUNAS"
}

data class CatalogPreset(
    val name: String,
    val defaultPrice: Long,
    val category: String
)

val DEFAULT_CATALOG_PRESETS = listOf(
    CatalogPreset("Baju Eiger", 185_000L, "Pakaian Lapangan"),
    CatalogPreset("Seragam Batik Sekolah", 135_000L, "Seragam Harian"),
    CatalogPreset("Seragam Pramuka Lengkap", 160_000L, "Seragam Wajib"),
    CatalogPreset("Kaos Olahraga", 95_000L, "Olahraga"),
    CatalogPreset("Jaket Almamater", 210_000L, "Atribut Resmi")
)

val AVAILABLE_SIZES = listOf("S", "M", "L", "XL", "XXL")

val AVAILABLE_BANKS = listOf("BCA", "BRI", "BNI", "Mandiri", "BSI", "SeaBank")

val PAYMENT_GATEWAY_PROVIDERS = listOf("Midtrans VA", "Xendit VA")

@Keep
@IgnoreExtraProperties
data class OrderEntity(
    @DocumentId val orderId: String = "",
    val userId: String = "",
    val namaPemesan: String = "",
    val idKelas: String = "",
    val namaItem: String = "",
    val ukuran: String = "L",
    val hargaDasar: Long = 0L,
    val kodeUnik: Int = 0,
    val totalBayar: Long = 0L,
    val metodeBayar: String = PaymentMethod.BANK_UNIQUE_CODE,
    val nomorVa: String = "",
    val bankTujuan: String = "",
    val waPembayar: String = "",
    val catatanOffline: String = "",
    val sumberOrder: String = OrderSource.OFFLINE_ADMIN,
    val diinputOleh: String = "Admin",
    val status: String = OrderStatus.PENDING,
    val dibayarOlehRekening: String = "",
    val bankPengirim: String = "",
    val deskripsiMutasi: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val paidAt: Timestamp? = null
) {
    @get:Exclude
    val createdAtMillis: Long
        get() = (createdAt ?: updatedAt)?.toDate()?.time ?: System.currentTimeMillis()

    @get:Exclude
    val paidAtMillis: Long?
        get() = paidAt?.toDate()?.time
}

@Keep
@IgnoreExtraProperties
data class WebhookLogEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val endpoint: String = "",
    val httpStatus: Int = 200,
    val matchedOrderId: String = "",
    val matchedPemesan: String = "",
    val senderName: String = "",
    val requestJson: String = "",
    val responseJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude
    val timestampMillis: Long
        get() = createdAt?.toDate()?.time ?: System.currentTimeMillis()
}

data class OrderCreationRequest(
    val namaPemesan: String,
    val idKelas: String,
    val namaItem: String,
    val ukuran: String,
    val hargaDasar: Long,
    val waPembayar: String,
    val catatanOffline: String,
    val metodeBayar: String,
    val sumberOrder: String,
    val diinputOleh: String
)

data class WebhookResult(
    val success: Boolean,
    val httpStatus: Int,
    val message: String,
    val updatedOrder: OrderEntity?,
    val log: WebhookLogEntity
)

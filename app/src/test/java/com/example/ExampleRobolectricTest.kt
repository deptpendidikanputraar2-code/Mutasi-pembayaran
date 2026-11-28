package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.OrderEntity
import com.example.data.PaymentMethod
import com.example.data.buildWhatsAppInvoiceText
import com.example.data.formatRupiah
import com.example.data.normalizeWhatsAppPhone
import com.example.data.splitUniqueRupiah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name and firestore database id from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("OrderPay", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }

    @Test
    fun `format rupiah, unique code highlight, and whatsapp invoice message`() {
        assertEquals("Rp 185.317", formatRupiah(185_317L))
        assertEquals(Pair("Rp 185.", "317"), splitUniqueRupiah(185_317L, true))
        assertEquals("6281234567890", normalizeWhatsAppPhone("0812-3456-7890"))

        val order = OrderEntity(
            orderId = "ORD-2611-4091",
            namaPemesan = "Feriyanto",
            idKelas = "XII IPA 2",
            namaItem = "Baju Eiger",
            ukuran = "XL",
            hargaDasar = 185_000L,
            kodeUnik = 317,
            totalBayar = 185_317L,
            metodeBayar = PaymentMethod.BANK_UNIQUE_CODE,
            bankTujuan = "BCA 7310-8842-91",
            waPembayar = "081234567890"
        )
        val message = buildWhatsAppInvoiceText(order)
        assertTrue(message.contains("Feriyanto"))
        assertTrue(message.contains("Baju Eiger"))
        assertTrue(message.contains("Rp 185.317"))
        assertTrue(message.contains("317"))
    }
}

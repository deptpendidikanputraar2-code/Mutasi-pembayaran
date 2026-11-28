package com.example.data

import android.net.Uri
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val INDONESIAN_LOCALE = Locale("in", "ID")

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(INDONESIAN_LOCALE)
    return "Rp ${formatter.format(amount)}"
}

/**
 * Splits a Rupiah amount into its prefix and highlighted last 3 digits when unique code is active.
 * Example: 185317 -> Pair("Rp 185.", "317")
 */
fun splitUniqueRupiah(amount: Long, hasUniqueCode: Boolean): Pair<String, String?> {
    val formatted = formatRupiah(amount)
    if (!hasUniqueCode || formatted.length <= 3) {
        return Pair(formatted, null)
    }
    return Pair(
        formatted.dropLast(3),
        formatted.takeLast(3)
    )
}

fun formatShortDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM, HH:mm", INDONESIAN_LOCALE)
    return "${sdf.format(Date(millis))} WIB"
}

fun formatTimeOnly(millis: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss", INDONESIAN_LOCALE)
    return "${sdf.format(Date(millis))} WIB"
}

fun formatIsoTimestamp(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    return sdf.format(Date(millis))
}

fun normalizeWhatsAppPhone(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    return when {
        digits.startsWith("62") -> digits
        digits.startsWith("0") -> "62${digits.drop(1)}"
        digits.startsWith("8") -> "62$digits"
        else -> digits
    }
}

fun buildWhatsAppInvoiceText(order: OrderEntity): String {
    val paymentInstruction = if (order.metodeBayar == PaymentMethod.BANK_UNIQUE_CODE) {
        """
*Metode Pembayaran:* Transfer Bank (Deteksi Kode Unik)
*Rekening Tujuan:* ${order.bankTujuan}
*Nominal Transfer TEPAT:* *${formatRupiah(order.totalBayar)}*
_(Mohon transfer sesuai persis hingga 3 digit terakhir *${order.kodeUnik}* agar sistem otomatis melunasi pesanan atas nama *${order.namaPemesan}* tanpa perlu kirim bukti transfer)_
        """.trimIndent()
    } else {
        """
*Metode Pembayaran:* Virtual Account (${order.bankTujuan})
*Nomor VA:* `${order.nomorVa}`
*Nominal Tagihan:* *${formatRupiah(order.totalBayar)}*
_(Pembayaran dari rekening siapa pun akan otomatis melunasi pesanan atas nama *${order.namaPemesan}*)_
        """.trimIndent()
    }

    val catatanLine = if (order.catatanOffline.isNotBlank()) {
        "\n*Catatan:* ${order.catatanOffline}"
    } else {
        ""
    }

    return """
Halo Bapak/Ibu Wali dari *${order.namaPemesan}*,
Berikut tagihan resmi pemesanan barang/seragam:

*Order ID:* ${order.orderId}
*Nama Pemesan:* ${order.namaPemesan} (${order.idKelas.ifBlank { "-" }})
*Item:* ${order.namaItem} — Ukuran *${order.ukuran}*
*Harga Dasar:* ${formatRupiah(order.hargaDasar)}$catatanLine

$paymentInstruction

Terima kasih atas konfirmasinya.
— *Admin OrderPay*
    """.trimIndent()
}

fun buildWhatsAppUrl(order: OrderEntity): String {
    val normalizedPhone = normalizeWhatsAppPhone(order.waPembayar)
    val encodedText = Uri.encode(buildWhatsAppInvoiceText(order))
    return if (normalizedPhone.isNotBlank()) {
        "https://wa.me/$normalizedPhone?text=$encodedText"
    } else {
        "https://wa.me/?text=$encodedText"
    }
}

val SERVER_JS_REFERENCE = """
// server.js — Backend Express API (Hybrid Order-to-Pay)
const express = require('express');
const app = express();
app.use(express.json());

// Penyimpanan in-memory / ganti dengan PostgreSQL/MySQL/Firestore
const orders = [];

function generateUniqueCode(hargaDasar) {
  const usedTotals = new Set(
    orders.filter(o => o.status === 'PENDING').map(o => o.total_bayar)
  );
  for (let i = 0; i < 200; i++) {
    const code = Math.floor(101 + Math.random() * 898);
    if (!usedTotals.has(hargaDasar + code)) return code;
  }
  return 101;
}

// 1. POST /api/orders (Support OFFLINE_ADMIN & ONLINE_USER)
app.post('/api/orders', (req, res) => {
  const {
    nama_pemesan, id_kelas, item, ukuran, harga_dasar,
    metode_bayar = 'BANK_UNIQUE_CODE',
    sumber_order = 'OFFLINE_ADMIN',
    diinput_oleh = 'Admin',
    wa_pembayar = '',
    catatan_offline = ''
  } = req.body;

  const orderId = 'ORD-' + Date.now().toString().slice(-6);
  const kodeUnik = metode_bayar === 'BANK_UNIQUE_CODE'
    ? generateUniqueCode(Number(harga_dasar)) : 0;
  const totalBayar = Number(harga_dasar) + kodeUnik;
  const nomorVa = metode_bayar === 'VIRTUAL_ACCOUNT'
    ? '8808' + Date.now().toString().slice(-10) : '';

  const newOrder = {
    order_id: orderId,
    nama_pemesan, id_kelas, item, ukuran,
    harga_dasar: Number(harga_dasar),
    kode_unik: kodeUnik,
    total_bayar: totalBayar,
    metode_bayar, nomor_va: nomorVa,
    sumber_order, diinput_oleh, wa_pembayar, catatan_offline,
    status: 'PENDING',
    dibayar_oleh_rekening: '',
    paid_at: null
  };
  orders.unshift(newOrder);
  res.status(201).json({ status: 'CREATED', data: newOrder });
});

// 2. POST /api/webhook/mutasi-bank (Match 3 Digit Kode Unik)
app.post('/api/webhook/mutasi-bank', (req, res) => {
  const { amount, sender_name, bank, description } = req.body;
  const target = orders.find(
    o => o.status === 'PENDING' && o.total_bayar === Number(amount)
  );
  if (!target) {
    return res.status(404).json({ status: 'UNMATCHED', amount });
  }
  // Kunci nama_pemesan, catat sender_name di kolom audit terpisah
  target.status = 'LUNAS';
  target.dibayar_oleh_rekening = String(sender_name || '').toUpperCase();
  target.bank_pengirim = bank || 'BANK';
  target.deskripsi_mutasi = description || '';
  target.paid_at = new Date().toISOString();

  res.json({
    status: 'MATCHED_PAID',
    order_id: target.order_id,
    nama_pemesan_terkunci: target.nama_pemesan,
    dibayar_oleh_rekening: target.dibayar_oleh_rekening,
    order_status: target.status
  });
});

// 3. POST /api/webhook/payment-gateway (Midtrans / Xendit VA)
app.post('/api/webhook/payment-gateway', (req, res) => {
  const { order_id, va_number, sender_name, provider = 'Midtrans' } = req.body;
  const target = orders.find(
    o => o.order_id === order_id || (va_number && o.nomor_va === va_number)
  );
  if (!target) return res.status(404).json({ status: 'NOT_FOUND' });

  target.status = 'LUNAS';
  target.dibayar_oleh_rekening = String(sender_name || 'VA ONLINE').toUpperCase();
  target.bank_pengirim = provider;
  target.paid_at = new Date().toISOString();

  res.json({ status: 'SETTLEMENT_OK', data: target });
});

app.listen(3000, () => console.log('OrderPay API running on :3000'));
""".trimIndent()

val GAS_CODE_GS_REFERENCE = """
// Code.gs — Google Apps Script Backend API (Google Sheets)
function doPost(e) {
  const body = JSON.parse(e.postData.contents || '{}');
  const route = e.parameter.route || body.route || 'orders';
  const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName('Orders');

  if (route === 'orders') {
    const rows = sheet.getDataRange().getValues();
    const pendingTotals = new Set(
      rows.slice(1).filter(r => r[11] === 'PENDING').map(r => Number(r[6]))
    );
    let kodeUnik = 0;
    if (body.metode_bayar !== 'VIRTUAL_ACCOUNT') {
      do { kodeUnik = Math.floor(101 + Math.random() * 898); }
      while (pendingTotals.has(Number(body.harga_dasar) + kodeUnik));
    }
    const orderId = 'ORD-' + Utilities.formatDate(new Date(), 'GMT+7', 'yyMM-HHmmss');
    const totalBayar = Number(body.harga_dasar) + kodeUnik;
    sheet.appendRow([
      orderId, body.nama_pemesan, body.id_kelas, body.item, body.ukuran,
      body.harga_dasar, totalBayar, kodeUnik, body.wa_pembayar,
      body.sumber_order || 'OFFLINE_ADMIN', body.diinput_oleh || 'Admin',
      'PENDING', '', '', new Date()
    ]);
    return jsonOut({ status: 'CREATED', order_id: orderId, kode_unik: kodeUnik, total_bayar: totalBayar });
  }

  if (route === 'webhook-mutasi') {
    const data = sheet.getDataRange().getValues();
    for (let i = 1; i < data.length; i++) {
      if (data[i][11] === 'PENDING' && Number(data[i][6]) === Number(body.amount)) {
        // Kunci kolom nama_pemesan (col B), update status (col L) & pengirim (col M)
        sheet.getRange(i + 1, 12).setValue('LUNAS');
        sheet.getRange(i + 1, 13).setValue(String(body.sender_name || '').toUpperCase());
        sheet.getRange(i + 1, 14).setValue(new Date());
        return jsonOut({
          status: 'MATCHED_PAID',
          order_id: data[i][0],
          nama_pemesan_terkunci: data[i][1],
          dibayar_oleh_rekening: body.sender_name
        });
      }
    }
    return jsonOut({ status: 'UNMATCHED' });
  }

  return jsonOut({ status: 'UNKNOWN_ROUTE' });
}

function jsonOut(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
""".trimIndent()

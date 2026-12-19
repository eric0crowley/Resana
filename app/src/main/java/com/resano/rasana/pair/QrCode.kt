package com.resano.rasana.pair

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.resano.rasana.core.Hashing
import com.resano.rasana.core.PairingSession

/**
 * تولید QR جفت‌سازی (مد B): توکن نشست یک‌بارمصرف + کد + اثر انگشت + نام تبلیغی فرستنده.
 * گیرنده اسکن می‌کند، همان endpoint را در کشف Nearby پیدا می‌کند و توکن را بعد از اتصال تأیید می‌کند.
 */
object QrCode {

    fun pairingPayload(session: PairingSession): String = pairingPayload(session, "")

    fun pairingPayload(session: PairingSession, senderName: String): String =
        pairingPayload(session, senderName, "")

    fun pairingPayload(session: PairingSession, senderName: String, advertiseName: String): String {
        val fp = session.fingerprint().replace(" ", "")
        val tokenHex = Hashing.bytesToHex(session.token)
        val encodedName = java.net.URLEncoder.encode(senderName, "UTF-8").replace("+", "%20")
        val encodedAdv = java.net.URLEncoder.encode(advertiseName, "UTF-8").replace("+", "%20")
        return "rasana://pair?mode=qr&code=${session.code6()}&fp=$fp&token=$tokenHex&name=$encodedName&adv=$encodedAdv"
    }

    fun createBitmap(text: String, sizePx: Int = 640): Bitmap {
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
            }
        }
        return bmp
    }
}

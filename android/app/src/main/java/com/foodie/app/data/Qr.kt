package com.foodie.app.data

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/** The rows of a QR code for [text], true where it is dark and without a margin, or null if it is empty or too long. */
fun qrCode(text: String): List<BooleanArray>? {
    if (text.isEmpty()) return null
    val hints = mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.CHARACTER_SET to "UTF-8")
    val bits = runCatching { QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints) }.getOrNull() ?: return null
    return List(bits.height) { y -> BooleanArray(bits.width) { x -> bits.get(x, y) } }
}

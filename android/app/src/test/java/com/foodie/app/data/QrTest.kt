package com.foodie.app.data

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrTest {
    /** Reads the code as a scanner would, each square four pixels wide on white. */
    private fun read(rows: List<BooleanArray>): String {
        val side = (rows.size + 8) * 4
        val pixels = IntArray(side * side) { i ->
            val x = i % side / 4 - 4
            val y = i / side / 4 - 4
            if (rows.getOrNull(y)?.getOrNull(x) == true) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(side, side, pixels)))).text
    }

    @Test
    fun aScannerReadsWhatWasWritten() {
        for (text in listOf("100200300", "6050-1234-5678-9012", "name@example.com", "Café 12")) assertEquals(text, read(qrCode(text)!!))
    }

    @Test
    fun nothingOrTooMuchGivesNoCode() {
        assertNull(qrCode(""))
        assertNull(qrCode("x".repeat(5000)))
    }
}

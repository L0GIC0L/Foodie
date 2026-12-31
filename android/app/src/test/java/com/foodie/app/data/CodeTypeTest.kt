package com.foodie.app.data

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CodeTypeTest {
    /** Reads the code as a scanner would, each square four pixels wide on white. */
    private fun read(rows: List<BooleanArray>, flat: Boolean): Pair<String, String> {
        val tall = if (flat) List(30) { rows.first() } else rows
        val width = (tall.first().size + 24) * 4
        val height = (tall.size + 24) * 4
        val pixels = IntArray(width * height) { i ->
            if (tall.getOrNull(i / width / 4 - 12)?.getOrNull(i % width / 4 - 12) == true) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val found = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(width, height, pixels))), mapOf(DecodeHintType.TRY_HARDER to true))
        return found.text to found.barcodeFormat.name.removeSuffix("_CODE")
    }

    @Test
    fun aScannerReadsWhatWasWrittenInEveryType() {
        val texts = mapOf(
            CodeType.EAN_13 to "4006381333931", CodeType.EAN_8 to "96385074", CodeType.UPC_A to "036000291452", CodeType.UPC_E to "04252614",
            CodeType.CODABAR to "123456", CodeType.ITF to "12345678",
        )
        for (type in CodeType.entries) {
            val text = texts[type] ?: "HZ12345678"
            assertEquals(text to type.name, read(type.draw(text)!!, type.flat))
        }
    }

    @Test
    fun otherLettersNeedAQrCode() {
        for (text in listOf("6050-1234-5678-9012", "name@example.com", "Café 12")) assertEquals(text, read(CodeType.QR.draw(text)!!, false).first)
        assertNull(CodeType.CODE_128.draw("Café"))
    }

    @Test
    fun whatDoesNotFitGivesNoCode() {
        for (type in CodeType.entries) {
            assertNull(type.name, type.draw(""))
            // Code 128 has no limit of its own.
            if (type != CodeType.CODE_128) assertNull(type.name, type.draw("x".repeat(5000)))
        }
        assertNull("wrong check digit", CodeType.EAN_13.draw("4006381333930"))
    }

    @Test
    fun oldCardsKeepTheirType() {
        val old = decodeBackup("""{"app":"foodie","version":1,"cards":[{"id":"a","name":"A","url":"u","qr":true},{"id":"b","name":"B","url":"u"}]}""")
        assertEquals(listOf(CodeType.QR, CodeType.CODE_128), old.map { it.codeType })
        assertEquals(listOf(true, false), listOf(CodeType.QR, CodeType.AZTEC).map { old[0].withCode(it).qr })
        assertNotNull(old[0].withCode(CodeType.AZTEC).codeType.draw("1"))
    }
}

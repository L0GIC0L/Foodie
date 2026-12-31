package com.foodie.app.data

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.datamatrix.encoder.SymbolShapeHint

/** How a member number is drawn. The names are kept in the cards and backups. [flat] is a barcode of one row. */
enum class CodeType(val label: String, private val format: BarcodeFormat, val flat: Boolean = true) {
    CODE_128("Barcode", BarcodeFormat.CODE_128),
    QR("QR code", BarcodeFormat.QR_CODE, flat = false),
    EAN_13("EAN-13", BarcodeFormat.EAN_13),
    EAN_8("EAN-8", BarcodeFormat.EAN_8),
    UPC_A("UPC-A", BarcodeFormat.UPC_A),
    UPC_E("UPC-E", BarcodeFormat.UPC_E),
    CODE_39("Code 39", BarcodeFormat.CODE_39),
    CODE_93("Code 93", BarcodeFormat.CODE_93),
    CODABAR("Codabar", BarcodeFormat.CODABAR),
    ITF("ITF", BarcodeFormat.ITF),
    PDF_417("PDF417", BarcodeFormat.PDF_417, flat = false),
    AZTEC("Aztec", BarcodeFormat.AZTEC, flat = false),
    DATA_MATRIX("Data Matrix", BarcodeFormat.DATA_MATRIX, flat = false);

    /** The rows of the code for [text], true where it is dark and without a margin, or null if this type can't hold it. */
    fun draw(text: String): List<BooleanArray>? {
        if (text.isEmpty()) return null
        val hints = buildMap<EncodeHintType, Any> {
            put(EncodeHintType.MARGIN, 0)
            if (!flat && this@CodeType != DATA_MATRIX) put(EncodeHintType.CHARACTER_SET, "UTF-8")
            if (this@CodeType == DATA_MATRIX) put(EncodeHintType.DATA_MATRIX_SHAPE, SymbolShapeHint.FORCE_SQUARE)
        }
        // Too long, wrong characters and a wrong check digit all end in an exception of one kind or another.
        val bits = runCatching { MultiFormatWriter().encode(text, format, 0, 0, hints) }.getOrNull() ?: return null
        return List(bits.height) { y -> BooleanArray(bits.width) { x -> bits.get(x, y) } }
    }
}

/** Cards from before there were more types only say whether it is a QR code, as the web app still does. */
val Card.codeType: CodeType
    get() = CodeType.entries.firstOrNull { it.name == code } ?: if (qr) CodeType.QR else CodeType.CODE_128

fun Card.withCode(type: CodeType): Card = copy(code = type.name, qr = type == CodeType.QR)

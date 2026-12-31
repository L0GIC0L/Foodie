package com.foodie.app.ui

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.foodie.app.data.CodeType
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/** Reads a member card with the camera. */
fun interface CardScanner {
    /** One of the two is called at the end, or none when the person goes back. */
    fun scan(context: Context, onFound: (String, CodeType) -> Unit, onFailed: () -> Unit)
}

/** Tests put their own in its place. */
val LocalCardScanner = staticCompositionLocalOf<CardScanner> { PlayScanner }

/** The scanner of Google Play services. It has a screen of its own, so the app needs no permission for the camera and gets no picture. */
private object PlayScanner : CardScanner {
    override fun scan(context: Context, onFound: (String, CodeType) -> Unit, onFailed: () -> Unit) {
        runCatching {
            GmsBarcodeScanning.getClient(context, GmsBarcodeScannerOptions.Builder().enableAutoZoom().build()).startScan()
                .addOnSuccessListener { found -> found.rawValue?.takeIf { it.isNotBlank() }?.let { onFound(it, typeOf(found.format)) } ?: onFailed() }
                .addOnFailureListener { onFailed() }
        }.onFailure { onFailed() }
    }
}

internal fun typeOf(format: Int): CodeType = when (format) {
    Barcode.FORMAT_QR_CODE -> CodeType.QR
    Barcode.FORMAT_EAN_13 -> CodeType.EAN_13
    Barcode.FORMAT_EAN_8 -> CodeType.EAN_8
    Barcode.FORMAT_UPC_A -> CodeType.UPC_A
    Barcode.FORMAT_UPC_E -> CodeType.UPC_E
    Barcode.FORMAT_CODE_39 -> CodeType.CODE_39
    Barcode.FORMAT_CODE_93 -> CodeType.CODE_93
    Barcode.FORMAT_CODABAR -> CodeType.CODABAR
    Barcode.FORMAT_ITF -> CodeType.ITF
    Barcode.FORMAT_PDF417 -> CodeType.PDF_417
    Barcode.FORMAT_AZTEC -> CodeType.AZTEC
    Barcode.FORMAT_DATA_MATRIX -> CodeType.DATA_MATRIX
    else -> CodeType.CODE_128
}

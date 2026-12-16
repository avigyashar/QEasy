package com.example.qeasy.queue.ui

import android.content.Context
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

sealed interface ScanOutcome {
    data class Text(val raw: String) : ScanOutcome
    data object Cancelled : ScanOutcome
    data class Failed(val message: String) : ScanOutcome
}

/**
 * Opens Google's ML Kit code scanner (a ready-made scanning screen from Google Play services,
 * so we don't need our own camera permission). Callbacks arrive on the main thread.
 */
fun launchQrScan(context: Context, onOutcome: (ScanOutcome) -> Unit) {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()
    GmsBarcodeScanning.getClient(context, options)
        .startScan()
        .addOnSuccessListener { barcode -> onOutcome(ScanOutcome.Text(barcode.rawValue.orEmpty())) }
        .addOnCanceledListener { onOutcome(ScanOutcome.Cancelled) }
        .addOnFailureListener {
            onOutcome(
                ScanOutcome.Failed(
                    "Scanning isn't available right now (it needs Google Play services). " +
                        "Use \"Enter location code instead\".",
                ),
            )
        }
}

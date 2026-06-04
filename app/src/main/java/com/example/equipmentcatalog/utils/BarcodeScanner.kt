package com.example.equipmentcatalog.utils

import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.nio.ByteBuffer

class BarcodeScanner(
    private val onBarcodeDetected: (String, Int) -> Unit,
    private val onError: (Exception) -> Unit
) : ImageAnalysis.Analyzer {

    private var isProcessing = false
    private var frameCounter = 0
    private val MIN_FRAMES_BETWEEN_SCANS = 5

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_ALL_FORMATS
            )
            .build()
    )

    @androidx.camera.core.ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        frameCounter++
        if (frameCounter % MIN_FRAMES_BETWEEN_SCANS != 0) {
            imageProxy.close()
            return
        }

        if (isProcessing) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            isProcessing = true

            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (barcodes.isNotEmpty()) {
                        val barcode = barcodes.first()
                        val value = barcode.rawValue
                        val type = barcode.format

                        if (!value.isNullOrBlank()) {
                            Log.d("BarcodeScanner", " Detected: $value, type: $type")
                            onBarcodeDetected(value, type)
                            isProcessing = false
                            imageProxy.close()
                            return@addOnSuccessListener
                        }
                    }
                    isProcessing = false
                    imageProxy.close()
                }
                .addOnFailureListener { e ->
                    Log.e("BarcodeScanner", "Scanning failed", e)
                    isProcessing = false
                    onError(e)
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
            isProcessing = false
        }
    }

    fun close() {
        isProcessing = false
        scanner.close()
    }
}
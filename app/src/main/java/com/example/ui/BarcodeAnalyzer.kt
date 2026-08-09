package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.media.Image
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

class BarcodeAnalyzer(
    private val onBarcodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = BarcodeScannerOptions.Builder()
        .setBarcodeFormats(
            Barcode.FORMAT_EAN_13,
            Barcode.FORMAT_EAN_8
        )
        .build()
    private val scanner = BarcodeScanning.getClient(options)
    private var isScanning = true

    private val startTime = System.currentTimeMillis()
    private var lastScannedBarcode: String? = null
    private var consecutiveCount = 0
    private val REQUIRED_CONSECUTIVE_SCANS = 3
    private val FOCUS_DELAY_MS = 500L

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        if (!isScanning || (System.currentTimeMillis() - startTime) < FOCUS_DELAY_MS) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (barcodes.isNotEmpty()) {
                        val rawValue = barcodes.first().rawValue
                        if (rawValue != null) {
                            if (rawValue == lastScannedBarcode) {
                                consecutiveCount++
                                if (consecutiveCount >= REQUIRED_CONSECUTIVE_SCANS) {
                                    isScanning = false
                                    onBarcodeDetected(rawValue)
                                }
                            } else {
                                lastScannedBarcode = rawValue
                                consecutiveCount = 1
                            }
                        }
                    } else {
                        // Reset if no barcode is found
                        lastScannedBarcode = null
                        consecutiveCount = 0
                    }
                }
                .addOnFailureListener {
                    // Handle failure
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
}

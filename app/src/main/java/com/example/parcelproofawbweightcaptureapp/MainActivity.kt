package com.example.parcelproofawbweightcaptureapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.parcelproofawbweightcaptureapp.databinding.ActivityMainBinding
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private lateinit var viewBinding: ActivityMainBinding
    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService
    private var imageAnalyzer: ImageAnalysis? = null
    private lateinit var barcodeScanner: BarcodeScanner
    private var camera: Camera? = null
    private var isProcessingBarcode = false
    private var firstDetectionTimestamp: Long = 0
    private var lastScannedBarcodeValue: String? = null
    private val captureDelay = 1000L

    private val reviewActivityLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "Record Saved!", Toast.LENGTH_SHORT).show()
        }
        isProcessingBarcode = false
        lastScannedBarcodeValue = null
        firstDetectionTimestamp = 0
        viewBinding.zoomSlider.value = 1.0f
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewBinding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(viewBinding.root)

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS)
        }
        viewBinding.imageCaptureButton.setOnClickListener { takePhoto() }
        viewBinding.buttonHistory.setOnClickListener {
            val intent = Intent(this, HistoryActivity::class.java)
            startActivity(intent)
        }
        cameraExecutor = Executors.newSingleThreadExecutor()

        viewBinding.zoomSlider.addOnChangeListener { _, value, _ ->
            camera?.cameraControl?.setZoomRatio(value)
        }
    }

    private fun takePhoto() {
        isProcessingBarcode = true
        val imageCapture = imageCapture ?: return
        val fileName = if (lastScannedBarcodeValue != null) {
            "${lastScannedBarcodeValue}.jpg"
        } else {
            "capture_${System.currentTimeMillis()}.jpg"
        }
        val photoFile = File(filesDir, fileName)
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    Toast.makeText(baseContext, "Photo capture failed: ${exc.message}", Toast.LENGTH_SHORT).show()
                    isProcessingBarcode = false
                }
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val intent = Intent(this@MainActivity, ReviewActivity::class.java).apply {
                        putExtra("image_uri", output.savedUri.toString())
                        putExtra("barcode_value", lastScannedBarcodeValue)
                    }
                    reviewActivityLauncher.launch(intent)
                }
            }
        )
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        barcodeScanner = BarcodeScanning.getClient()
        cameraProviderFuture.addListener({
            viewBinding.overlayView.update(null, null)
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewBinding.viewFinder.surfaceProvider)
            }
            imageCapture = ImageCapture.Builder().build()
            imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalyzer?.setAnalyzer(cameraExecutor, ImageAnalysis.Analyzer { imageProxy ->
                if (isProcessingBarcode) {
                    imageProxy.close()
                    return@Analyzer
                }
                processImageProxy(barcodeScanner, imageProxy)
            })

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture, imageAnalyzer
                )

                // NEW: Check if zoom is supported before setting up the slider
                val zoomState = camera?.cameraInfo?.zoomState?.value
                if (zoomState != null) {
                    if (zoomState.maxZoomRatio > zoomState.minZoomRatio) {
                        // The camera supports zoom, set up the slider
                        viewBinding.zoomSlider.visibility = android.view.View.VISIBLE
                        viewBinding.zoomSlider.valueFrom = zoomState.minZoomRatio
                        viewBinding.zoomSlider.valueTo = zoomState.maxZoomRatio
                    } else {
                        // The camera does not support zoom, hide the slider
                        viewBinding.zoomSlider.visibility = android.view.View.GONE
                    }
                }

            } catch (exc: Exception) {
                Toast.makeText(baseContext, "Use case binding failed", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @SuppressLint("UnsafeOptInUsageError")
    private fun processImageProxy(barcodeScanner: BarcodeScanner, imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: run { imageProxy.close(); return }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        barcodeScanner.process(image)
            .addOnSuccessListener { barcodes ->
                if (barcodes.isNotEmpty()) {
                    val barcode = barcodes[0]
                    val barcodeValue = barcode.rawValue
                    runOnUiThread { viewBinding.overlayView.update(barcode.boundingBox, imageProxy) }
                    if (barcodeValue != lastScannedBarcodeValue) {
                        lastScannedBarcodeValue = barcodeValue
                        firstDetectionTimestamp = System.currentTimeMillis()
                    } else {
                        val elapsedTime = System.currentTimeMillis() - firstDetectionTimestamp
                        if (elapsedTime >= captureDelay && !isProcessingBarcode) {
                            runOnUiThread { takePhoto() }
                        }
                    }
                } else {
                    runOnUiThread { viewBinding.overlayView.update(null, null) }
                    lastScannedBarcodeValue = null
                    firstDetectionTimestamp = 0
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        barcodeScanner.close()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                startCamera()
            } else {
                Toast.makeText(this, "Permissions not granted by the user.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    companion object {
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = mutableListOf(Manifest.permission.CAMERA).apply {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }
}
package com.example.parcelproofawbweightcaptureapp

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.parcelproofawbweightcaptureapp.databinding.ActivityReviewBinding
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

class ReviewActivity : AppCompatActivity() {
    private lateinit var binding: ActivityReviewBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val imageUriString = intent.getStringExtra("image_uri")
        val barcodeValue = intent.getStringExtra("barcode_value")

        if (imageUriString == null) {
            finish()
            return
        }

        val imageUri = Uri.parse(imageUriString)
        binding.imageViewReview.setImageURI(imageUri)

        runTextRecognition(imageUri)

        binding.buttonRetake.setOnClickListener {
            // Delete the temporary file if the user retakes
            val tempFile = File(imageUri.path)
            if (tempFile.exists()) {
                tempFile.delete()
            }
            setResult(RESULT_CANCELED)
            finish()
        }

        binding.buttonConfirm.setOnClickListener {
            val weightText = binding.editTextWeight.text.toString()
            if (weightText.isBlank()) {
                Toast.makeText(this, "Weight cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // NEW: Rename the file to match the weight
            val originalFile = File(imageUri.path)
            val newFileName = "${weightText.replace(".", "_")}.jpg" // Replace '.' to avoid file system issues
            val newFile = File(filesDir, newFileName)
            originalFile.renameTo(newFile)
            val newFileUriString = Uri.fromFile(newFile).toString()

            val record = CaptureRecord(
                barcode = barcodeValue,
                weight = weightText,
                imagePath = newFileUriString,
                timestamp = System.currentTimeMillis()
            )

            // Save to database on a background thread
            val dao = AppDatabase.getDatabase(application).captureRecordDao()
            CoroutineScope(Dispatchers.IO).launch {
                dao.insert(record)
            }

            setResult(RESULT_OK)
            finish()
        }
    }

    // ... (runTextRecognition and processTextRecognitionResult are the same)
    private fun runTextRecognition(imageUri: Uri) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image: InputImage
        try {
            image = InputImage.fromFilePath(this, imageUri)
        } catch (e: IOException) {
            e.printStackTrace()
            return
        }

        recognizer.process(image)
            .addOnSuccessListener { texts ->
                processTextRecognitionResult(texts.text)
            }
            .addOnFailureListener { e ->
                e.printStackTrace()
                Toast.makeText(this, "Failed to recognize text.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun processTextRecognitionResult(text: String) {
        val lines = text.split("\n")
        for (line in lines) {
            val cleanedLine = line.replace(Regex("[^0-9.]"), "")
            if (cleanedLine.matches(Regex("\\d+\\.?\\d*"))) {
                binding.editTextWeight.setText(cleanedLine)
                return
            }
        }
    }
}
package com.example.parcelproofawbweightcaptureapp

import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.parcelproofawbweightcaptureapp.databinding.ActivityDetailBinding

class DetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val imageUriString = intent.getStringExtra("image_path")
        if (imageUriString != null) {
            binding.imageViewDetail.setImageURI(Uri.parse(imageUriString))
        }

        // Allow tapping the image to close the screen
        binding.imageViewDetail.setOnClickListener {
            finish()
        }
    }
}
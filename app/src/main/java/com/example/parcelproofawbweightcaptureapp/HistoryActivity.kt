package com.example.parcelproofawbweightcaptureapp

import android.os.Bundle
import android.widget.SearchView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.parcelproofawbweightcaptureapp.databinding.ActivityHistoryBinding
import kotlinx.coroutines.launch

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var historyAdapter: HistoryAdapter
    private lateinit var dao: CaptureRecordDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dao = AppDatabase.getDatabase(application).captureRecordDao()

        // Initialize adapter with an empty list first
        historyAdapter = HistoryAdapter(mutableListOf())
        binding.recyclerViewHistory.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewHistory.adapter = historyAdapter

        // Load all records initially
        loadAllRecords()

        // Set up the search listener
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                // We can perform the search on submit if we want, but real-time is better
                return false
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                // This is the real-time search logic
                searchDatabase(newText)
                return true
            }
        })
    }

    private fun searchDatabase(query: String?) {
        val searchQuery = "%${query}%" // Add wildcards for partial matching

        lifecycleScope.launch {
            val records = if (query.isNullOrBlank()) {
                dao.getAllRecords() // If search is empty, show all
            } else {
                dao.searchByWeight(searchQuery) // Otherwise, run the search
            }
            historyAdapter.updateList(records)
        }
    }

    private fun loadAllRecords() {
        lifecycleScope.launch {
            val records = dao.getAllRecords()
            historyAdapter.updateList(records)
        }
    }
}
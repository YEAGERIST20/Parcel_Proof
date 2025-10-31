package com.example.parcelproofawbweightcaptureapp

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(private var records: MutableList<CaptureRecord>) :
    RecyclerView.Adapter<HistoryAdapter.RecordViewHolder>() {

    class RecordViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val thumbnail: ImageView = view.findViewById(R.id.imageView_thumbnail)
        val barcode: TextView = view.findViewById(R.id.textView_barcode)
        val weight: TextView = view.findViewById(R.id.textView_weight)
        val timestamp: TextView = view.findViewById(R.id.textView_timestamp)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_capture_record, parent, false)
        return RecordViewHolder(view)
    }

    override fun onBindViewHolder(holder: RecordViewHolder, position: Int) {
        val record = records[position]
        holder.thumbnail.setImageURI(Uri.parse(record.imagePath))
        holder.barcode.text = record.barcode ?: "No Barcode"
        holder.weight.text = "${record.weight ?: "N/A"} g"
        holder.timestamp.text = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            .format(Date(record.timestamp))

        // NEW: Set a click listener on the entire item view
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, DetailActivity::class.java).apply {
                putExtra("image_path", record.imagePath)
            }
            context.startActivity(intent)
        }
    }

    override fun getItemCount() = records.size

    @SuppressLint("NotifyDataSetChanged")
    fun updateList(newRecords: List<CaptureRecord>) {
        records.clear()
        records.addAll(newRecords)
        notifyDataSetChanged()
    }
}
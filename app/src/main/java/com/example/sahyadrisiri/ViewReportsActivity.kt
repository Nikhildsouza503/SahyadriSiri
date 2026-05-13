package com.example.sahyadrisiri

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.activity.ComponentActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

class ViewReportsActivity : ComponentActivity() {

    lateinit var listView: ListView
    val db = FirebaseFirestore.getInstance()
    val reportDocs = mutableListOf<com.google.firebase.firestore.DocumentSnapshot>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_reports)

        listView = findViewById(R.id.listReports)

        loadReports()
    }

    private fun loadReports() {

        db.collection("reports")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { result ->

                val reportList = ArrayList<String>()
                reportDocs.clear()

                for (document in result) {

                    reportDocs.add(document)

                    val clarity = document.getLong("clarity") ?: 0
                    val flow = document.getString("flow") ?: "N/A"
                    val smell = document.getString("smell") ?: "N/A"
                    val pollution = document.getBoolean("pollution") ?: false
                    val lat = document.getDouble("latitude") ?: 0.0
                    val lng = document.getDouble("longitude") ?: 0.0
                    val time = document.getLong("timestamp") ?: 0

                    // 🕒 Format timestamp
                    val date = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
                        .format(Date(time))

                    // 🤖 Insight
                    val insight = when {
                        clarity <= 2 -> "⚠️ Poor water quality"
                        pollution -> "🚨 Pollution detected"
                        else -> "✅ Water looks safe"
                    }

                    val reportText = """
🕒 $date
🌊 Clarity: $clarity | Flow: $flow
👃 Smell: $smell | Pollution: $pollution
📍 $lat, $lng
🤖 $insight
----------------------
                    """.trimIndent()

                    reportList.add(reportText)
                }

                val adapter = ArrayAdapter(
                    this,
                    android.R.layout.simple_list_item_1,
                    reportList
                )

                listView.adapter = adapter

                // 📍 Click → open in Maps
                listView.setOnItemClickListener { _, _, position, _ ->

                    val doc = reportDocs[position]
                    val lat = doc.getDouble("latitude") ?: return@setOnItemClickListener
                    val lng = doc.getDouble("longitude") ?: return@setOnItemClickListener

                    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng")
                    val intent = Intent(Intent.ACTION_VIEW, uri)

                    startActivity(intent)
                }
            }
    }
}
package com.example.sahyadrisiri

import com.google.firebase.firestore.FirebaseFirestore
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.*
import com.google.firebase.analytics.FirebaseAnalytics
import android.content.Intent

class MainActivity : ComponentActivity() {

    lateinit var fusedLocationClient: FusedLocationProviderClient
    lateinit var analytics: FirebaseAnalytics

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        // ✅ Firebase Analytics init
        analytics = FirebaseAnalytics.getInstance(this)

        // ✅ Location client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        val db = FirebaseFirestore.getInstance()
        val btnViewReports = findViewById<Button>(R.id.btnViewReports)

        btnViewReports.setOnClickListener {
            Log.e("APP_TEST", "View Reports button clicked")

            val intent = Intent(this, ViewReportsActivity::class.java)
            startActivity(intent)
        }
        // UI elements
        val seekClarity = findViewById<SeekBar>(R.id.seekClarity)
        val switchFlow = findViewById<Switch>(R.id.switchFlow)
        val spinnerSmell = findViewById<Spinner>(R.id.spinnerSmell)
        val checkPollution = findViewById<CheckBox>(R.id.checkPollution)
        val btnSubmit = findViewById<Button>(R.id.btnSubmit)

        // Spinner options
        val options = arrayOf("None", "Mild", "Strong")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, options)
        spinnerSmell.adapter = adapter

        // Button click
        btnSubmit.setOnClickListener {

            // 🔐 Location permission check
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                    1
                )
                return@setOnClickListener
            }


            // 📍 Get location
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location ->

                    if (location != null) {

                        val latitude = location.latitude
                        val longitude = location.longitude

                        val clarity = seekClarity.progress + 1
                        val flow = if (switchFlow.isChecked) "High" else "Low"
                        val smell = spinnerSmell.selectedItem.toString()
                        val pollution = checkPollution.isChecked

                        // 🔥 Firebase Analytics Event
                        val bundle = Bundle().apply {
                            putInt("clarity", clarity)
                            putString("flow", flow)
                            putString("smell", smell)
                            putBoolean("pollution", pollution)
                            putDouble("latitude", latitude)
                            putDouble("longitude", longitude)
                        }
                        val report = hashMapOf(
                            "clarity" to clarity,
                            "flow" to flow,
                            "smell" to smell,
                            "pollution" to pollution,
                            "latitude" to latitude,
                            "longitude" to longitude,
                            "timestamp" to System.currentTimeMillis()
                        )
                        db.collection("reports")
                            .add(report)
                            .addOnSuccessListener {
                                Toast.makeText(this, "✅ Report saved!", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener {
                                Toast.makeText(this, "❌ Failed to save", Toast.LENGTH_SHORT).show()
                            }

                        analytics.logEvent("water_report_submitted", bundle)

                        Log.d("FA_DEBUG", "Event sent to Firebase!")

                        // UI feedback
                        val message = """
                            Clarity: $clarity
                            Flow: $flow
                            Smell: $smell
                            Pollution: $pollution
                            Lat: $latitude
                            Lng: $longitude
                        """.trimIndent()

                        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

                    } else {
                        Log.d("GPS_DEBUG", "Location is NULL")
                        Toast.makeText(this, "Unable to get location", Toast.LENGTH_SHORT).show()
                    }
                }
        }
    }
}
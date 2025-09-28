package com.example.iot

import android.app.TimePickerDialog
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.*
import kotlinx.coroutines.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import java.util.*

class MainActivity : AppCompatActivity() {

    // Configure
    private val FUNCTION_BASE_URL = "https://us-central1-iot-app-235cf.cloudfunctions.net"
    private val API_KEY = "secret123" // must match secret value
    private val deviceId = "esp1"
    private val pinMap = mapOf("toggle" to 1, "blink" to 2, "timer" to 3)

    private val client = OkHttpClient()
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var pickedEpochMs: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val switchLed = findViewById<Switch>(R.id.switchLed)
        val inputInterval = findViewById<EditText>(R.id.inputInterval)
        val inputDuration = findViewById<EditText>(R.id.inputDuration)
        val btnBlink = findViewById<Button>(R.id.btnBlink)
        val btnStopBlink = findViewById<Button>(R.id.btnStopBlink)
        val btnPickTime = findViewById<Button>(R.id.btnPickTime)
        val spinnerAction = findViewById<Spinner>(R.id.spinnerAction)
        val btnSetTimer = findViewById<Button>(R.id.btnSetTimer)

        // spinner
        ArrayAdapter.createFromResource(this, android.R.array.phoneTypes, android.R.layout.simple_spinner_item) // dummy just to avoid errors
        val actions = arrayOf("on", "off")
        spinnerAction.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, actions)

        // Toggle
        switchLed.setOnCheckedChangeListener { _, isChecked ->
            val value = if (isChecked) "1" else "0"
            scope.launch {
                val pin = pinMap["toggle"]
                val ok = postJson("$FUNCTION_BASE_URL/setPin", """{"deviceId":"$deviceId","pin":$pin,"value":"$value"}""")
                if (!ok) {
                    Toast.makeText(this@MainActivity, "Failed to update", Toast.LENGTH_SHORT).show()
                    switchLed.isChecked = !isChecked
                }
            }
        }

        // Blink
        btnBlink.setOnClickListener {
            val intv = inputInterval.text.toString().ifEmpty { "500" }.toLong()
            val dur = inputDuration.text.toString().ifEmpty { "5000" }.toLong()
            scope.launch {
                val pin = pinMap["blink"]
                val ok = postJson("$FUNCTION_BASE_URL/blink", """{"deviceId":"$deviceId","pin":$pin,"intervalMs":$intv,"durationMs":$dur}""")
                if (ok) Toast.makeText(this@MainActivity, "Blink started", Toast.LENGTH_SHORT).show()
                else Toast.makeText(this@MainActivity, "Failed to start blink", Toast.LENGTH_SHORT).show()
            }
        }
        btnStopBlink.setOnClickListener {
            scope.launch {
                val pin = pinMap["blink"]
                val ok = postJson("$FUNCTION_BASE_URL/blink", """{"deviceId":"$deviceId","pin":$pin,"intervalMs":0,"durationMs":0}""")
                if (ok) Toast.makeText(this@MainActivity, "Blink stopped", Toast.LENGTH_SHORT).show()
                else Toast.makeText(this@MainActivity, "Failed to stop", Toast.LENGTH_SHORT).show()
            }
        }

        // Time picker
        btnPickTime.setOnClickListener {
            val now = Calendar.getInstance()
            TimePickerDialog(this, { _, hour, minute ->
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                pickedEpochMs = cal.timeInMillis
                Toast.makeText(this, "Picked: ${Date(pickedEpochMs)}", Toast.LENGTH_SHORT).show()
            }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show()
        }

        btnSetTimer.setOnClickListener {
            if (pickedEpochMs == 0L) {
                Toast.makeText(this, "Pick a time first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val action = spinnerAction.selectedItem as String
            scope.launch {
                val pin = pinMap["timer"]
                val ok = postJson("$FUNCTION_BASE_URL/setTimer",
                    """{"deviceId":"$deviceId","pin":$pin,"action":"$action","whenEpochMs":$pickedEpochMs}""")
                if (ok) Toast.makeText(this@MainActivity, "Timer set", Toast.LENGTH_SHORT).show()
                else Toast.makeText(this@MainActivity, "Failed to set timer", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private suspend fun postJson(url: String, jsonBody: String): Boolean = withContext(Dispatchers.IO) {
        val media = "application/json; charset=utf-8".toMediaTypeOrNull()
        val body = RequestBody.create(media, jsonBody)
        val req = Request.Builder()
            .url(url)
            .post(body)
            .addHeader("x-api-key", API_KEY)
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                return@withContext resp.isSuccessful
            }
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
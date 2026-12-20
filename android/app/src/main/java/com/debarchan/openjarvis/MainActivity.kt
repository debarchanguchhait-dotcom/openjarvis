package com.debarchan.openjarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val endpoint = "https://openjarvis-cloud.debarchanguchhait.workers.dev/v1/chat/completions"
    private var token = ""
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private lateinit var transcript: TextView
    private lateinit var prompt: EditText
    private lateinit var tokenBox: EditText
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildScreen()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 41)
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 20)
            setBackgroundColor(0xFF101522.toInt())
        }
        root.addView(TextView(this).apply {
            text = "◉  OPENJARVIS"
            textSize = 25f
            setTextColor(0xFFB8B5FF.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Android voice agent · Gemini cloud brain"
            textSize = 13f
            setTextColor(0xFFADB7CA.toInt())
        })
        tokenBox = EditText(this).apply {
            hint = "Private Cloudflare access token"
            setSingleLine(true)
            inputType = 129
            setTextColor(-1)
            setHintTextColor(0xFF8C98AD.toInt())
        }
        root.addView(tokenBox)
        root.addView(Button(this).apply {
            text = "CONNECT"
            setOnClickListener {
                token = tokenBox.text.toString().trim()
                status.text = if (token.isNotEmpty()) "Token held in memory for this session." else "Enter your private token."
            }
        })
        status = TextView(this).apply {
            text = "Not connected"
            textSize = 13f
            setTextColor(0xFFB8B5FF.toInt())
        }
        root.addView(status)
        transcript = TextView(this).apply {
            text = "Hello. Connect your token, then speak or type a command."
            textSize = 16f
            setTextColor(0xFFF1F3F8.toInt())
            setPadding(14, 14, 14, 14)
            setBackgroundColor(0xFF202A3D.toInt())
        }
        val scroll = ScrollView(this).apply { addView(transcript) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f).apply { setMargins(0, 16, 0, 12) })
        prompt = EditText(this).apply {
            hint = "Type a command…"
            setTextColor(-1)
            setHintTextColor(0xFF8C98AD.toInt())
        }
        root.addView(prompt)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(Button(this).apply {
            text = "🎙 SPEAK"
            setOnClickListener { listen() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(Button(this).apply {
            text = "SEND"
            setOnClickListener { handle(prompt.text.toString()) }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(row)
        root.addView(TextView(this).apply {
            text = "Local commands: open Settings, YouTube, Chrome, WhatsApp, Gmail, Maps, Clock, Docs, Camera or Files; go home; set alarm HH:MM."
            textSize = 11f
            setTextColor(0xFF9BA6BA.toInt())
            setPadding(0, 10, 0, 0)
        })
        setContentView(root)
    }

    private fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition is unavailable on this device."
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 41)
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { status.text = "Listening…" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status.text = "Processing…" }
            override fun onError(error: Int) { status.text = "Speech recognition error: " + error }
            override fun onResults(results: Bundle?) {
                val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                prompt.setText(words)
                handle(words)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to OpenJarvis")
        }
        recognizer?.startListening(intent)
    }

    private fun handle(raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        transcript.text = "You: " + text + "\n\n" + transcript.text
        prompt.setText("")
        if (runLocalAction(text)) return
        askGemini(text)
    }

    private fun runLocalAction(text: String): Boolean {
        val value = text.lowercase(Locale.getDefault()).trim()
        if (value == "go home" || value == "home screen") {
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
            speak("Going to the home screen.")
            return true
        }
        if (value == "open settings" || value == "settings") {
            launchApp("com.android.settings", "Settings")
            return true
        }
        val packages = mapOf(
            "youtube" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "whatsapp" to "com.whatsapp",
            "gmail" to "com.google.android.gm",
            "maps" to "com.google.android.apps.maps",
            "clock" to "com.google.android.deskclock",
            "docs" to "com.google.android.apps.docs"
        )
        val appName = Regex("^open\\s+([a-z]+)$").find(value)?.groupValues?.get(1)
        if (appName != null && packages.containsKey(appName)) {
            launchApp(packages[appName]!!, appName)
            return true
        }
        if (value == "open camera" || value == "camera") {
            try {
                startActivity(Intent("android.media.action.IMAGE_CAPTURE"))
                speak("Opening camera.")
            } catch (_: Exception) { speak("Camera is not available.") }
            return true
        }
        if (value == "open files" || value == "choose a file") {
            val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }
            startActivityForResult(picker, 52)
            speak("Choose a file. Nothing is shared until you select it.")
            return true
        }
        if (value.startsWith("set alarm")) {
            val time = Regex("(\\d{1,2}):(\\d{2})").find(value)
            if (time == null) {
                speak("Say set alarm followed by a time, such as 07:30.")
            } else {
                val hour = time.groupValues[1].toInt()
                val minute = time.groupValues[2].toInt()
                startActivity(Intent(android.provider.AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(android.provider.AlarmClock.EXTRA_HOUR, hour)
                    putExtra(android.provider.AlarmClock.EXTRA_MINUTES, minute)
                    putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, false)
                })
                speak("Opening the alarm screen.")
            }
            return true
        }
        return false
    }

    private fun launchApp(packageName: String, label: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent == null) {
            speak(label + " is not installed.")
        } else {
            startActivity(launchIntent)
            speak("Opening " + label + ".")
        }
    }

    private fun askGemini(message: String) {
        if (token.isBlank()) {
            status.text = "Connect your private Cloudflare token first."
            speak("Please connect your private access token first.")
            return
        }
        status.text = "Gemini is thinking…"
        thread {
            try {
                val connection = URL(endpoint).openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = 20000
                connection.readTimeout = 40000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "Bearer " + token)
                val body = JSONObject().put(
                    "messages",
                    JSONArray().put(JSONObject().put("role", "user").put("content", message))
                ).toString()
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val response = stream.bufferedReader().use { it.readText() }
                if (code !in 200..299) throw Exception(JSONObject(response).optString("error", "HTTP " + code))
                val answer = JSONObject(response).getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content")
                runOnUiThread {
                    transcript.text = "OpenJarvis: " + answer + "\n\n" + transcript.text
                    status.text = "Connected to Gemini."
                    speak(answer)
                }
                connection.disconnect()
            } catch (error: Exception) {
                runOnUiThread { status.text = "Connection error: " + error.message }
            }
        }
    }

    private fun speak(text: String) {
        tts?.speak(text.take(3000), TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

package com.example.bgmiaudioalert

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.view.Gravity
import android.graphics.Typeface
import android.content.Context
import android.os.Handler
import android.os.Looper

class MainActivity : Activity() {
    private var recorder: AudioRecord? = null
    private var running = false
    private lateinit var status: TextView
    private lateinit var level: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val requestCode = 44

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
        }
        val title = TextView(this).apply {
            text = "BGMI SOUND ALERT"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Mic monitor band hai"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 28, 0, 14)
        }
        level = TextView(this).apply {
            text = "Sound level: --"
            textSize = 22f
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 28)
        }
        val start = Button(this).apply {
            text = "START SOUND MONITOR"
            setOnClickListener { begin() }
        }
        val stop = Button(this).apply {
            text = "STOP"
            setOnClickListener { endMonitor() }
        }
        val note = TextView(this).apply {
            text = "Yeh sirf aas-paas ki awaaz ka level dikhata hai. Yeh footsteps/gunshots ko pehchanta nahi aur enemy ki exact location nahi batata. BGMI ke saath mic sharing phone par kaam na bhi kare."
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        layout.addView(title); layout.addView(status); layout.addView(level)
        layout.addView(start); layout.addView(stop); layout.addView(note)
        setContentView(layout)
    }

    private fun begin() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestCode)
            return
        }
        if (running) return
        val rate = 16000
        val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) {
            status.text = "Mic start nahi ho paya"
            return
        }
        try {
            recorder = AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, min * 2)
            recorder?.startRecording()
            running = true
            status.text = "Mic monitor chal raha hai"
            Thread {
                val buffer = ShortArray(min)
                while (running) {
                    val r = recorder?.read(buffer, 0, buffer.size) ?: 0
                    if (r > 0) {
                        var sum = 0.0
                        for (i in 0 until r) sum += buffer[i].toDouble() * buffer[i].toDouble()
                        val rms = kotlin.math.sqrt(sum / r)
                        val db = if (rms > 0) (20 * kotlin.math.log10(rms / 32768.0)).toInt() else -90
                        runOnUiThread {
                            level.text = "Sound level: ${db} dB"
                            status.text = if (db > -35) "Loud sound detected" else "Listening..."
                        }
                    }
                }
            }.start()
        } catch (e: Exception) {
            running = false
            status.text = "Mic error: ${e.message}"
        }
    }

    private fun endMonitor() {
        running = false
        try { recorder?.stop() } catch (_: Exception) {}
        recorder?.release()
        recorder = null
        status.text = "Mic monitor band hai"
        level.text = "Sound level: --"
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) begin()
        else Toast.makeText(this, "Mic permission zaroori hai", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        endMonitor()
        super.onDestroy()
    }
}

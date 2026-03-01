package com.jarvis.ai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Toast
import android.util.Log
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.jarvis.ai.ai.AICommandProcessor
import com.jarvis.ai.ai.GroqService
import com.jarvis.ai.commands.AppLauncher
import com.jarvis.ai.databinding.ActivityMainBinding
import com.jarvis.ai.voice.TextToSpeechManager
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private companion object {
        const val REQUEST_RECORD_AUDIO_PERMISSION = 200
        const val REQUEST_NOTIFICATION_PERMISSION = 201
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var ttsManager: TextToSpeechManager
    private lateinit var appLauncher: AppLauncher
    private lateinit var groqService: GroqService
    private var speechRecognizer: SpeechRecognizer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ttsManager = TextToSpeechManager(this)
        appLauncher = AppLauncher(this)
        
        // Initialize AI components
        groqService = GroqService()
        AICommandProcessor.initialize(this)

        // Force AI connection test
        lifecycleScope.launch {
            Log.d("JARVIS_AI", "Forcing AI test...")
            val aiResult = AICommandProcessor.processWithAI("Hello Jarvis, confirm AI brain online.")
            Log.d("JARVIS_AI", "Forced Test Result: $aiResult")
            ttsManager.speak(aiResult)
        }

        requestPermissions()

        binding.btnSpeak.setOnClickListener {
            if (checkMicrophonePermission()) {
                startVoiceRecognition()
            } else {
                requestMicrophonePermission()
            }
        }
    }

    private fun checkMicrophonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestMicrophonePermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.RECORD_AUDIO),
            REQUEST_RECORD_AUDIO_PERMISSION
        )
    }

    private fun requestPermissions() {
        val permissionsToRequest = mutableListOf<String>()
        
        if (!checkMicrophonePermission()) {
            permissionsToRequest.add(Manifest.permission.RECORD_AUDIO)
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissionsToRequest.toTypedArray(),
                REQUEST_RECORD_AUDIO_PERMISSION
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_RECORD_AUDIO_PERMISSION) {
            var allGranted = true
            for (result in grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false
                    break
                }
            }
            if (!allGranted) {
                Toast.makeText(this, "Permissions Denied. Features limited.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun startVoiceRecognition() {
        binding.txtResult.visibility = View.VISIBLE
        binding.txtResult.text = "Listening..."

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(bundle: Bundle?) {
                val matches = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.getOrNull(0)

                if (text != null) {
                    binding.txtResult.text = text
                    
                    lifecycleScope.launch {
                        val aiResult = AICommandProcessor.processWithAI(text)
                        ttsManager.speak(aiResult)
                    }
                } else {
                    binding.txtResult.text = "Sorry, I didn't catch that."
                }

                speechRecognizer?.destroy()
                speechRecognizer = null
            }

            override fun onError(error: Int) {
                binding.txtResult.text = "Error"
                Toast.makeText(this@MainActivity, "Speech Error: $error", Toast.LENGTH_SHORT).show()
                speechRecognizer?.destroy()
                speechRecognizer = null
            }

            override fun onReadyForSpeech(p0: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(p0: Float) {}
            override fun onBufferReceived(p0: ByteArray?) {}
            override fun onPartialResults(p0: Bundle?) {}
            override fun onEvent(p0: Int, p1: Bundle?) {}
            override fun onEndOfSpeech() {}
        })

        speechRecognizer?.startListening(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        speechRecognizer?.destroy()
        speechRecognizer = null
        ttsManager.shutdown()
    }
}

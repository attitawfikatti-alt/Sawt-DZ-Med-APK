package com.whispercppdemo

import android.content.Context
import android.content.Intent
import android.media.*
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object ClinicAutomationHelper {
    const val WELCOME_TEXT = "السلام عليكم، مرحباً بكم في عيادة الشفاء، يرجى ذكر الاسم واللقب بعد سماع الإشارة"

    fun enableCallSpeakerAndMaxVolume(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.mode = AudioManager.MODE_IN_COMMUNICATION
        am.isMicrophoneMute = false
        am.isSpeakerphoneOn = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.availableCommunicationDevices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            }?.let { am.setCommunicationDevice(it) }
        }
        listOf(AudioManager.STREAM_MUSIC, AudioManager.STREAM_VOICE_CALL).forEach { stream ->
            val max = am.getStreamMaxVolume(stream)
            am.setStreamVolume(stream, max, 0)
        }
    }

    fun playWelcomeAndBeep(context: Context, tts: TextToSpeech?, onReadyToRecord: () -> Unit) {
        enableCallSpeakerAndMaxVolume(context)
        if (tts == null) {
            playBeepAndStart(onReadyToRecord)
            return
        }
        tts.language = Locale("ar")
        tts.setSpeechRate(0.95f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { playBeepAndStart(onReadyToRecord) }
            @Deprecated("Deprecated")
            override fun onError(id: String?) { playBeepAndStart(onReadyToRecord) }
        })
        val params = android.os.Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        tts.speak(WELCOME_TEXT, TextToSpeech.QUEUE_FLUSH, params, "clinic_welcome")
    }

    private fun playBeepAndStart(onReadyToRecord: () -> Unit) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 450)
            Thread.sleep(500)
            tg.release()
        } catch (_: Exception) {}
        onReadyToRecord()
    }

    fun create16kRecorder(): AudioRecord {
        val rate = 16000
        val buf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2
        return AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            rate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            buf
        )
    }

    fun sendBookingToMessenger(context: Context, patientName: String, phone: String, symptoms: String, priority: String, timeStr: String) {
        val msg = """
            🏥 *حجز جديد — عيادة الشفاء*
            👤 المريض: ${patientName.ifBlank { "غير محدد" }}
            📞 الهاتف: $phone
            🩺 السبب/الأعراض: $symptoms
            ⚡ الأولوية: $priority
            🕒 التوقيت: $timeStr
        """.trimIndent()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, msg)
            setPackage("com.facebook.orca")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, msg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(fallback, "إرسال الحجز إلى الطبيب عبر Messenger"))
        }
    }
}

package com.whispercppdemo.ui.main

import android.app.Application
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telecom.TelecomManager
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.whispercpp.whisper.WhisperContext
import com.whispercppdemo.media.decodeWaveFile
import com.whispercppdemo.recorder.Recorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val LOG_TAG = "SawtDZMedViewModel"
private const val MODEL_FILENAME = "ggml-whisper-sawt-dz-v4-q5_1.bin"
private const val WELCOME_TEXT = "السلام عليكم، مرحباً بكم في عيادة الشفاء، يرجى ذكر الاسم واللقب بعد سماع الإشارة"

data class MedicalAnalysisResult(
    val rawTranscript: String,
    val detectedSymptoms: List<String>,
    val specialty: String,
    val triageLevel: String,
    val triageScore: Int,
    val intentLabel: String,
    val timeModifier: String,
    val timestamp: String,
    val inferenceMs: Long
)

class MainScreenViewModel(private val application: Application) : ViewModel() {
    var canTranscribe by mutableStateOf(false)
        private set
    var isRecording by mutableStateOf(false)
        private set
    var isProcessingAudio by mutableStateOf(false)
        private set
    var isModelLoaded by mutableStateOf(false)
        private set
    var modelStatusText by mutableStateOf("جاري البحث عن نموذج Sawt-DZ v4...")
        private set
    var dataLog by mutableStateOf("")
        private set
    var latestAnalysis by mutableStateOf<MedicalAnalysisResult?>(null)
        private set

    val clinicQueue = mutableStateListOf<MedicalAnalysisResult>()

    private val internalModelsDir = File(application.filesDir, "models")
    private val dbHelper = ClinicDatabaseHelper(application)
    var exportStatusMessage by mutableStateOf<String?>(null)
        private set
    var autoAnswerEnabled by mutableStateOf(false)
        private set
    private val recorder = Recorder()
    private var whisperContext: WhisperContext? = null
    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var recordedFile: File? = null
    private var currentCallerNumber: String? = null
    private var lexiconRoot: JSONObject? = null

    init {
        refreshSortedQueue()
        initArabicTts()
        setupCallAutomationHooks()
        viewModelScope.launch {
            loadLexicon()
            loadSawtDzModel()
        }
    }

    private fun refreshSortedQueue() {
        val sorted = dbHelper.getAllAppointments()
            .sortedWith(compareByDescending<MedicalAnalysisResult> { it.triageScore }.thenBy { it.timestamp })
        clinicQueue.clear()
        clinicQueue.addAll(sorted)
    }

    private fun initArabicTts() {
        tts = TextToSpeech(application) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale("ar"))
                isTtsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setSpeechRate(0.95f)
            }
        }
    }

    fun setAutoAnswer(enabled: Boolean) {
        autoAnswerEnabled = enabled
        AutoAnswerAccessibilityService.isAutoAnswerActive = enabled
        application.getSharedPreferences("sawt_dz_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("auto_answer_enabled", enabled).apply()
        if (enabled) {
            CallAutomationService.start(application)
            if (!isModelLoaded) {
                viewModelScope.launch { loadSawtDzModel() }
            }
        } else {
            CallAutomationService.stop(application)
        }
    }

    private fun setupCallAutomationHooks() {
        CallStateReceiver.onIncomingRing = { incomingNum ->
            currentCallerNumber = incomingNum
            if (autoAnswerEnabled) {
                viewModelScope.launch {
                    delay(1800)
                    answerIncomingCallSafely()
                }
            }
        }
        CallStateReceiver.onCallConnected = {
            if (autoAnswerEnabled) {
                viewModelScope.launch {
                    enableSpeakerphone(true)
                    delay(400); enableSpeakerphone(true)
                    playWelcomeAndRecordCall()
                }
            }
        }
        CallStateReceiver.onCallEnded = {
            if (isRecording) {
                toggleRecord()
            }
            enableSpeakerphone(false)
        }
    }

    @Suppress("DEPRECATION")
    private fun answerIncomingCallSafely() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val hasPerm = ContextCompat.checkSelfPermission(
                    application, Manifest.permission.ANSWER_PHONE_CALLS
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                    val tm = application.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                    tm.acceptRingingCall()
                }
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Auto-answer error", e)
        }
    }

    @Suppress("DEPRECATION")
    private fun enableSpeakerphone(enable: Boolean) {
        try {
            val am = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (enable) {
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                am.isSpeakerphoneOn = true
                am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0)
                am.setStreamVolume(AudioManager.STREAM_VOICE_CALL, am.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL), 0)
            } else {
                am.isSpeakerphoneOn = false
                am.mode = AudioManager.MODE_NORMAL
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Speakerphone routing error", e)
        }
    }

    private fun playBeepAndStartRecording() {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 450)
                delay(550)
                toneGen.release()
            } catch (_: Exception) {}

            if (!isRecording && autoAnswerEnabled) {
                toggleRecord()
                delay(15000)
                if (isRecording) {
                    toggleRecord()
                }
            }
        }
    }

    private fun playWelcomeAndRecordCall() {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                stopPlayback()
                enableSpeakerphone(true)
                if (isTtsReady && tts != null) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) {
                            playBeepAndStartRecording()
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            playBeepAndStartRecording()
                        }
                    })
                    val params = Bundle().apply {
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                    }
                    tts?.speak(WELCOME_TEXT, TextToSpeech.QUEUE_FLUSH, params, "CLINIC_WELCOME")
                } else {
                    val afd = application.assets.openFd("prompts/welcome.mp3")
                    mediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                        setVolume(1.0f, 1.0f)
                        setOnCompletionListener {
                            playBeepAndStartRecording()
                        }
                        prepare()
                        start()
                    }
                }
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Welcome automation error", e)
                playBeepAndStartRecording()
            }
        }
    }

    private suspend fun printMessage(msg: String) = withContext(Dispatchers.Main) {
        dataLog += msg
    }

    private suspend fun loadLexicon() = withContext(Dispatchers.IO) {
        try {
            val jsonStr = application.assets.open("sawt_dz_med_lexicon.json")
                .bufferedReader()
                .use { it.readText() }
            lexiconRoot = JSONObject(jsonStr)
            printMessage("تم تحميل القاموس الطبي للدارجة الجزائرية بنجاح.\n")
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Failed to load lexicon", e)
        }
    }

    fun reloadModelFromStorage() {
        viewModelScope.launch { loadSawtDzModel() }
    }

    private suspend fun loadSawtDzModel() = withContext(Dispatchers.IO) {
        withContext(Dispatchers.Main) {
            canTranscribe = false
            isModelLoaded = false
            modelStatusText = "جاري تحميل نموذج Sawt-DZ v4..."
        }
        try {
            internalModelsDir.mkdirs()
            val prefs = application.getSharedPreferences("sawt_dz_prefs", Context.MODE_PRIVATE)
            val savedPath = prefs.getString("model_path", null)
            val extDir = Environment.getExternalStorageDirectory()
            val dlDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val candidates = listOfNotNull(
                savedPath?.let { File(it) },
                File(internalModelsDir, MODEL_FILENAME),
                File(extDir, "Sawt-DZ-Med/models/$MODEL_FILENAME"),
                File(extDir, "Sawt-DZ-Med/$MODEL_FILENAME"),
                File(dlDir, MODEL_FILENAME),
                File(dlDir, "Sawt-DZ-Med/models/$MODEL_FILENAME"),
                File("/sdcard/Sawt-DZ-Med/models/$MODEL_FILENAME"),
                File("/sdcard/Download/$MODEL_FILENAME")
            )
            val targetFile: File? = candidates.firstOrNull { it.exists() && it.canRead() && it.length() > 10_000_000L }

            if (targetFile != null) {
                whisperContext?.release()
                whisperContext = WhisperContext.createContextFromFile(targetFile.absolutePath)
                withContext(Dispatchers.Main) {
                    isModelLoaded = true
                    canTranscribe = true
                    modelStatusText = "النموذج متصل: Sawt-DZ v4 (${targetFile.length() / (1024 * 1024)} MB)"
                }
            } else {
                withContext(Dispatchers.Main) {
                    isModelLoaded = false
                    canTranscribe = false
                    modelStatusText = "يرجى اختيار ملف النموذج (v4) من الذاكرة"
                }
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Error loading model", e)
            withContext(Dispatchers.Main) {
                isModelLoaded = false
                canTranscribe = false
                modelStatusText = "تعذر فتح النموذج — اضغط لاختياره يدوياً"
            }
        }
    }

    fun importModelFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                canTranscribe = false
                modelStatusText = "جاري نسخ وتجهيز نموذج Sawt-DZ v4..."
            }
            try {
                internalModelsDir.mkdirs()
                val destFile = File(internalModelsDir, MODEL_FILENAME)
                application.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
                application.getSharedPreferences("sawt_dz_prefs", Context.MODE_PRIVATE)
                    .edit().putString("model_path", destFile.absolutePath).apply()
                loadSawtDzModel()
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { modelStatusText = "فشل استيراد ملف النموذج" }
            }
        }
    }

    fun playPrompt(promptName: String) {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                stopPlayback()
                if (promptName == "welcome.mp3" && isTtsReady) {
                    tts?.speak(WELCOME_TEXT, TextToSpeech.QUEUE_FLUSH, null, "MANUAL_WELCOME")
                    return@launch
                }
                val afd = application.assets.openFd("prompts/$promptName")
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Error playing prompt $promptName", e)
            }
        }
    }

    private suspend fun stopPlayback() = withContext(Dispatchers.Main) {
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        mediaPlayer?.release()
        mediaPlayer = null
    }

    fun toggleRecord() = viewModelScope.launch {
        try {
            if (isRecording) {
                recorder.stopRecording()
                isRecording = false
                recordedFile?.let { transcribeAudio(it) }
            } else {
                stopPlayback()
                val file = withContext(Dispatchers.IO) {
                    File.createTempFile("patient_call_", ".wav", application.cacheDir)
                }
                recorder.startRecording(file) { e ->
                    viewModelScope.launch(Dispatchers.Main) {
                        printMessage("خطأ في التسجيل: ${e.localizedMessage}\n")
                        isRecording = false
                    }
                }
                isRecording = true
                recordedFile = file
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Recording error", e)
            isRecording = false
        }
    }

    private suspend fun transcribeAudio(file: File) {
        if (!canTranscribe || whisperContext == null) return
        withContext(Dispatchers.Main) {
            canTranscribe = false
            isProcessingAudio = true
        }
        try {
            val start = System.currentTimeMillis()
            val rawText = withContext(Dispatchers.IO) {
                printMessage("جاري فحص الصوت...\n"); val samples = decodeWaveFile(file); printMessage("جاري التفريغ (${samples.size})...\n")
                if (samples.isEmpty()) "" else {
                    withTimeoutOrNull(90_000L) {
                        whisperContext?.transcribeData(samples, printTimestamp = false)?.trim()
                    } ?: "[TIMEOUT]"
                }
            }
            val elapsed = System.currentTimeMillis() - start

            if (false) {
                printMessage("انتهت مهلة المعالجة (25 ثانية)، أعد تسجيل جملة أقصر.\n")
            } else if (false || false) {
                printMessage("لم يتم التقاط كلام واضح.\n")
            } else {
                val num = currentCallerNumber ?: CallStateReceiver.lastIncomingNumber; val callerPrefix = num?.takeIf { it.isNotBlank() }?.let { "📞 [$it] " } ?: ""; val finalTxt = if (rawText.isBlank() || rawText == "[TIMEOUT]" || rawText.contains("BLANK_AUDIO")) "طلب موعد هاتفي (تسجيل صوتي)" else rawText
                val analysis = withContext(Dispatchers.Default) {
                    analyzeDarijaTranscript(callerPrefix + finalTxt, elapsed)
                }
                currentCallerNumber = null
                withContext(Dispatchers.Main) {
                    latestAnalysis = analysis
                    dbHelper.insertAppointment(analysis)
                    refreshSortedQueue()
                }
                printMessage("[$elapsed ms] المريض: $rawText\n")
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Transcription error", e)
            printMessage("خطأ في التفريغ الصوتي: ${e.localizedMessage}\n")
        } finally {
            withContext(Dispatchers.Main) {
                canTranscribe = true
                isProcessingAudio = false
            }
        }
    }

    private fun normalizeArabicDarija(input: String): String {
        return input
            .replace(Regex("[أإآ]"), "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
            .replace(Regex("[\u064B-\u065F]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun analyzeDarijaTranscript(transcript: String, elapsedMs: Long): MedicalAnalysisResult {
        val normText = normalizeArabicDarija(transcript)
        val matchedSymptoms = mutableListOf<String>()
        var highestScore = 1
        var highestTriage = "ROUTINE"
        var detectedSpecialty = "طب عام (Médecine Générale)"

        val root = lexiconRoot
        if (root != null) {
            val symptomsArray = root.optJSONArray("symptoms_and_conditions")
            if (symptomsArray != null) {
                for (i in 0 until symptomsArray.length()) {
                    val item = symptomsArray.getJSONObject(i)
                    val termAr = item.optString("medical_term_ar")
                    val specialty = item.optString("specialty")
                    val triage = item.optString("triage_level", "ROUTINE")
                    val score = item.optInt("triage_score", 1)

                    var matched = false
                    val keywords = item.optJSONArray("keywords")
                    if (keywords != null) {
                        for (k in 0 until keywords.length()) {
                            if (normText.contains(normalizeArabicDarija(keywords.getString(k)))) {
                                matched = true
                                break
                            }
                        }
                    }
                    if (!matched) {
                        val variants = item.optJSONArray("phonetic_variants")
                        if (variants != null) {
                            for (v in 0 until variants.length()) {
                                if (normText.contains(normalizeArabicDarija(variants.getString(v)))) {
                                    matched = true
                                    break
                                }
                            }
                        }
                    }

                    if (matched) {
                        matchedSymptoms.add(termAr)
                        if (score > highestScore) {
                            highestScore = score
                            highestTriage = triage
                            detectedSpecialty = specialty
                        }
                    }
                }
            }

            val intentsObj = root.optJSONObject("administrative_intents")
            var intentLabel = "حجز موعد"
            var timeModifier = "اليوم"

            if (intentsObj != null) {
                fun matchesCategory(key: String): Boolean {
                    val arr = intentsObj.optJSONArray(key) ?: return false
                    for (i in 0 until arr.length()) {
                        if (normText.contains(normalizeArabicDarija(arr.getString(i)))) return true
                    }
                    return false
                }

                if (matchesCategory("URGENCY_MODIFIERS") && highestScore < 4) {
                    highestScore = 4
                    highestTriage = "URGENT"
                }

                intentLabel = when {
                    matchesCategory("BOOK_APPOINTMENT") -> "حجز موعد جديد"
                    matchesCategory("FOLLOW_UP") -> "مراجعة / كونترول"
                    matchesCategory("LAB_AND_IMAGING") -> "عرض تحاليل / أشعة"
                    matchesCategory("PRESCRIPTION") -> "تجديد وصفة طبية"
                    else -> "حجز موعد"
                }

                val timesArr = intentsObj.optJSONArray("TIME_MODIFIERS")
                if (timesArr != null) {
                    for (i in 0 until timesArr.length()) {
                        val rawTime = timesArr.getString(i)
                        if (normText.contains(normalizeArabicDarija(rawTime))) {
                            timeModifier = rawTime
                            break
                        }
                    }
                }
            }

            val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            return MedicalAnalysisResult(
                rawTranscript = transcript,
                detectedSymptoms = if (matchedSymptoms.isEmpty()) listOf("فحص عام") else matchedSymptoms,
                specialty = detectedSpecialty,
                triageLevel = highestTriage,
                triageScore = highestScore,
                intentLabel = intentLabel,
                timeModifier = timeModifier,
                timestamp = now,
                inferenceMs = elapsedMs
            )
        }

        val now = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        return MedicalAnalysisResult(
            rawTranscript = transcript,
            detectedSymptoms = listOf("فحص عام"),
            specialty = "طب عام",
            triageLevel = "ROUTINE",
            triageScore = 1,
            intentLabel = "حجز موعد",
            timeModifier = "اليوم",
            timestamp = now,
            inferenceMs = elapsedMs
        )
    }


    fun extractPatientName(transcript: String): String {
        val clean = transcript.replace(Regex("📞\\s*\\[.*?\\]\\s*"), "").trim()
        val patterns = listOf(
            Regex("(?:اسمي|إسمي|معاك|معاكم|انا|أنا|حجز ل|باسم)\\s+([\\u0600-\\u06FF]+(?:\\s+[\\u0600-\\u06FF]+){0,2})"),
        )
        for (p in patterns) {
            val m = p.find(clean)
            if (m != null && m.groupValues.size > 1) {
                val candidate = m.groupValues[1].trim()
                val stopWords = setOf("باغي", "حاب", "عندي", "رونديفو", "موعد", "السلام", "عليكم", "نحجز")
                val filtered = candidate.split(" ").takeWhile { it !in stopWords }.joinToString(" ")
                if (filtered.length >= 2) return filtered
            }
        }
        return "مريض (غير محدد الاسم)"
    }

    fun updatePatientNameAt(index: Int, newName: String) {
        if (index in clinicQueue.indices && newName.isNotBlank()) {
            val old = clinicQueue[index]
            val updatedTranscript = if (old.rawTranscript.contains("— الاسم:")) {
                old.rawTranscript.replace(Regex("— الاسم:.*$"), "— الاسم: $newName")
            } else {
                "${old.rawTranscript} — الاسم: $newName"
            }
            clinicQueue[index] = old.copy(rawTranscript = updatedTranscript)
        }
    }

    fun formatSingleAppointmentForDoctor(item: MedicalAnalysisResult): String {
        val urgencyTag = if (item.triageScore >= 4) "🔴 مستعجل" else "🟢 عادي"
        return buildString {
            appendLine("🏥 *عيادة الشفاء — حجز مريض*")
            appendLine("⏰ التوقيت: ${item.timestamp} ($urgencyTag)")
            appendLine("👤 بيانات المريض والطلب: ${item.rawTranscript}")
            appendLine("🩺 الأعراض/التوجيه: ${item.detectedSymptoms.joinToString("، ")} (${item.specialty})")
        }.trim()
    }

    fun formatAllAppointmentsForDoctor(): String {
        if (clinicQueue.isEmpty()) return "🏥 *عيادة الشفاء*: لا توجد حجوزات مسجلة حالياً."
        return buildString {
            appendLine("🏥 *عيادة الشفاء — قائمة الحجوزات (${clinicQueue.size})*")
            appendLine("━━━━━━━━━━━━━━━━━━")
            clinicQueue.forEachIndexed { idx, item ->
                val urgencyTag = if (item.triageScore >= 4) "🔴 مستعجل" else "🟢 عادي"
                val pName = if (item.rawTranscript.contains("— الاسم:")) {
                    item.rawTranscript.substringAfter("— الاسم:").trim()
                } else {
                    extractPatientName(item.rawTranscript)
                }
                appendLine("🔢 *رقم الحجز: #${idx + 1}* | ⏰ ${item.timestamp} ($urgencyTag)")
                appendLine("👤 *المريض:* $pName")
                appendLine("🩺 *الطلب:* ${item.intentLabel} — ${item.detectedSymptoms.joinToString("، ")}")
                appendLine("──────────────────")
            }
        }.trim()
    }

    fun sendToDoctorViaMessenger(context: Context, messageText: String) {
        val messengerIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, messageText)
            setPackage("com.facebook.orca")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(messengerIntent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, messageText)
            }
            val chooser = Intent.createChooser(fallbackIntent, "إرسال إلى الطبيب عبر Messenger").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun clearQueue() {
        dbHelper.clearAllAppointments()
        clinicQueue.clear()
        latestAnalysis = null
        exportStatusMessage = "تم مسح السجل المحفوظ."
    }

    fun exportAppointmentsCsv() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val exportDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Sawt-DZ-Med-Reports")
                val fallbackDir = File(application.getExternalFilesDir(null), "Reports")
                val file = try { dbHelper.exportToCsv(exportDir) } catch (_: Exception) { dbHelper.exportToCsv(fallbackDir) }
                withContext(Dispatchers.Main) {
                    exportStatusMessage = "تم تصدير الملف: ${file.absolutePath}"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    exportStatusMessage = "فشل التصدير: ${e.localizedMessage}"
                }
            }
        }
    }

    override fun onCleared() {
        runBlocking {
            whisperContext?.release()
            whisperContext = null
            stopPlayback()
            tts?.stop()
            tts?.shutdown()
        }
    }

    companion object {
        fun factory() = viewModelFactory {
            initializer {
                val application =
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                MainScreenViewModel(application)
            }
        }
    }
}

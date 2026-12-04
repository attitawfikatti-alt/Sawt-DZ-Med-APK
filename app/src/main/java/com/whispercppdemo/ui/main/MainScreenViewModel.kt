package com.whispercppdemo.ui.main

import android.app.Application
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.whispercpp.whisper.WhisperContext
import com.whispercppdemo.media.decodeWaveFile
import com.whispercppdemo.recorder.Recorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val LOG_TAG = "SawtDZMedViewModel"
private const val MODEL_FILENAME = "ggml-whisper-sawt-dz-v4-q5_1.bin"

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
    private var recordedFile: File? = null
    private var currentCallerNumber: String? = null
    private var lexiconRoot: JSONObject? = null

    init {
        clinicQueue.addAll(dbHelper.getAllAppointments())
        setupCallAutomationHooks()
        viewModelScope.launch {
            loadLexicon()
            loadSawtDzModel()
        }
    }

    fun setAutoAnswer(enabled: Boolean) {
        autoAnswerEnabled = enabled
        AutoAnswerAccessibilityService.isAutoAnswerActive = enabled
        if (enabled) {
            CallAutomationService.start(application)
        } else {
            CallAutomationService.stop(application)
        }
    }

    private fun setupCallAutomationHooks() {
        CallStateReceiver.onIncomingRing = { incomingNum ->
            currentCallerNumber = incomingNum
            if (autoAnswerEnabled && isModelLoaded) {
                viewModelScope.launch {
                    delay(2000)
                    answerIncomingCallSafely()
                }
            }
        }
        CallStateReceiver.onCallConnected = {
            if (autoAnswerEnabled && isModelLoaded) {
                viewModelScope.launch {
                    enableSpeakerphone(true)
                    delay(800)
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

    private fun enableSpeakerphone(enable: Boolean) {
        try {
            val am = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.mode = if (enable) AudioManager.MODE_IN_COMMUNICATION else AudioManager.MODE_NORMAL
            am.isSpeakerphoneOn = enable
        } catch (_: Exception) {
        }
    }

    private fun playWelcomeAndRecordCall() {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                stopPlayback()
                val afd = application.assets.openFd("prompts/welcome.mp3")
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    setOnCompletionListener {
                        if (!isRecording && autoAnswerEnabled) {
                            toggleRecord()
                            viewModelScope.launch {
                                delay(12000)
                                if (isRecording) toggleRecord()
                            }
                        }
                    }
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Welcome automation error", e)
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
            printMessage("تنبيه: تعذر قراءة القاموس الطبي (${e.localizedMessage})\n")
        }
    }

    fun reloadModelFromStorage() {
        viewModelScope.launch {
            loadSawtDzModel()
        }
    }

    private suspend fun loadSawtDzModel() = withContext(Dispatchers.IO) {
        withContext(Dispatchers.Main) {
            canTranscribe = false
            isModelLoaded = false
            modelStatusText = "جاري تحميل نموذج Sawt-DZ v4..."
        }

        try {
            internalModelsDir.mkdirs()
            val internalModel = File(internalModelsDir, MODEL_FILENAME)
            val externalSdModel = File(Environment.getExternalStorageDirectory(), "Sawt-DZ-Med/models/$MODEL_FILENAME")
            val directSdModel = File("/sdcard/Sawt-DZ-Med/models/$MODEL_FILENAME")

            val targetFile: File? = when {
                internalModel.exists() && internalModel.length() > 10_000_000L -> internalModel
                externalSdModel.exists() && externalSdModel.canRead() -> externalSdModel
                directSdModel.exists() && directSdModel.canRead() -> directSdModel
                else -> null
            }

            if (targetFile != null) {
                whisperContext?.release()
                whisperContext = WhisperContext.createContextFromFile(targetFile.absolutePath)
                withContext(Dispatchers.Main) {
                    isModelLoaded = true
                    canTranscribe = true
                    modelStatusText = "النموذج متصل: Sawt-DZ v4 (${targetFile.length() / (1024 * 1024)} MB)"
                }
                printMessage("تم تحميل النموذج بنجاح من: ${targetFile.absolutePath}\n")
            } else {
                withContext(Dispatchers.Main) {
                    isModelLoaded = false
                    canTranscribe = false
                    modelStatusText = "يرجى اختيار ملف النموذج (v4) من الذاكرة"
                }
                printMessage("لم يتم العثور على النموذج في /sdcard/Sawt-DZ-Med/models/ أو لا توجد صلاحية وصول. استخدم زر اختيار النموذج.\n")
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Error loading model", e)
            withContext(Dispatchers.Main) {
                isModelLoaded = false
                canTranscribe = false
                modelStatusText = "تعذر فتح النموذج — اضغط لاختياره يدوياً"
            }
            printMessage("خطأ في تحميل النموذج: ${e.localizedMessage}\n")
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
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                loadSawtDzModel()
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Failed importing model URI", e)
                withContext(Dispatchers.Main) {
                    modelStatusText = "فشل استيراد ملف النموذج"
                }
                printMessage("فشل استيراد النموذج: ${e.localizedMessage}\n")
            }
        }
    }

    fun playPrompt(promptName: String) {
        viewModelScope.launch(Dispatchers.Main) {
            try {
                stopPlayback()
                val afd = application.assets.openFd("prompts/$promptName")
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                Log.e(LOG_TAG, "Error playing prompt $promptName", e)
                printMessage("تعذر تشغيل الصوت ($promptName): ${e.localizedMessage}\n")
            }
        }
    }

    private suspend fun stopPlayback() = withContext(Dispatchers.Main) {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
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
            printMessage("خطأ: ${e.localizedMessage}\n")
            isRecording = false
        }
    }

    private suspend fun transcribeAudio(file: File) {
        if (!canTranscribe || whisperContext == null) return
        canTranscribe = false
        try {
            val samples = withContext(Dispatchers.IO) { decodeWaveFile(file) }
            if (samples.isEmpty()) {
                printMessage("التسجيل الصوتي فارغ.\n")
                canTranscribe = true
                return
            }

            val start = System.currentTimeMillis()
            val rawText = whisperContext?.transcribeData(samples)?.trim() ?: ""
            val elapsed = System.currentTimeMillis() - start

            if (rawText.isBlank() || rawText.contains("[BLANK_AUDIO]")) {
                printMessage("لم يتم التقاط كلام واضح — تشغيل رسالة إعادة الطلب.\n")
                playPrompt("repeat.mp3")
            } else {
                val callerPrefix = currentCallerNumber?.takeIf { it.isNotBlank() }?.let { "📞 [$it] " } ?: ""
                val analysis = analyzeDarijaTranscript(callerPrefix + rawText, elapsed)
                currentCallerNumber = null
                withContext(Dispatchers.Main) {
                    latestAnalysis = analysis
                    dbHelper.insertAppointment(analysis)
                    clinicQueue.add(0, analysis)
                }
                printMessage("[$elapsed ms] المريض: $rawText\n")
                if (analysis.triageScore >= 4) {
                    playPrompt("urgent.mp3")
                } else {
                    playPrompt("confirm.mp3")
                }
            }
        } catch (e: Exception) {
            Log.e(LOG_TAG, "Transcription error", e)
            printMessage("خطأ في التفريغ الصوتي: ${e.localizedMessage}\n")
        } finally {
            canTranscribe = true
        }
    }

    private fun normalizeArabicDarija(input: String): String {
        return input
            .replace(Regex("[أإآ]"), "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
            .replace(Regex("[\\u064B-\\u065F]"), "")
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
            var intentLabel = "استفسار عام"
            var timeModifier = "غير محدد"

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
                    highestTriage = "MODERATE_TO_URGENT"
                }

                intentLabel = when {
                    matchesCategory("BOOK_APPOINTMENT") -> "حجز موعد جديد"
                    matchesCategory("FOLLOW_UP") -> "مراجعة / كونترول"
                    matchesCategory("LAB_AND_IMAGING") -> "عرض تحاليل / أشعة"
                    matchesCategory("PRESCRIPTION") -> "تجديد وصفة طبية"
                    else -> "استشارة / فحص"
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
            intentLabel = "استشارة",
            timeModifier = "غير محدد",
            timestamp = now,
            inferenceMs = elapsedMs
        )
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

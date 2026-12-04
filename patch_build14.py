import os, re, glob, subprocess

repo = os.path.expanduser("~/Sawt-DZ-Med-APK")
kt_files = glob.glob(f"{repo}/app/src/main/java/**/*.kt", recursive=True)
if not kt_files:
    raise SystemExit("❌ لم يتم العثور على ملفات .kt في المستودع")

# 1. اكتشاف مسار الحزمة الرئيسي تلقائياً
pkg = "com.sawtdz.med"
for f in kt_files:
    m = re.search(r'^\s*package\s+([\w.]+)', open(f, encoding="utf-8").read(), re.M)
    if m and len(m.group(1).split(".")) <= 4:
        pkg = m.group(1)
        break

pkg_dir = os.path.join(repo, "app/src/main/java", *pkg.split("."))
os.makedirs(pkg_dir, exist_ok=True)

# 2. توليد وحدة مساعدة متكاملة للصوت والتفريغ وMessenger
helper_code = f'''package {pkg}

import android.content.Context
import android.content.Intent
import android.media.*
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object ClinicAutomationHelper {{
    const val WELCOME_TEXT = "السلام عليكم، مرحباً بكم في عيادة الشفاء، يرجى ذكر الاسم واللقب بعد سماع الإشارة"

    fun enableCallSpeakerAndMaxVolume(context: Context) {{
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.mode = AudioManager.MODE_IN_COMMUNICATION
        am.isMicrophoneMute = false
        am.isSpeakerphoneOn = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {{
            am.availableCommunicationDevices.firstOrNull {{
                it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            }}?.let {{ am.setCommunicationDevice(it) }}
        }}
        listOf(AudioManager.STREAM_MUSIC, AudioManager.STREAM_VOICE_CALL).forEach {{ stream ->
            val max = am.getStreamMaxVolume(stream)
            am.setStreamVolume(stream, max, 0)
        }}
    }}

    fun playWelcomeAndBeep(context: Context, tts: TextToSpeech?, onReadyToRecord: () -> Unit) {{
        enableCallSpeakerAndMaxVolume(context)
        if (tts == null) {{
            playBeepAndStart(onReadyToRecord)
            return
        }}
        tts.language = Locale("ar")
        tts.setSpeechRate(0.95f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {{
            override fun onStart(id: String?) {{}}
            override fun onDone(id: String?) {{ playBeepAndStart(onReadyToRecord) }}
            @Deprecated("Deprecated")
            override fun onError(id: String?) {{ playBeepAndStart(onReadyToRecord) }}
        }})
        val params = android.os.Bundle().apply {{
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }}
        tts.speak(WELCOME_TEXT, TextToSpeech.QUEUE_FLUSH, params, "clinic_welcome")
    }}

    private fun playBeepAndStart(onReadyToRecord: () -> Unit) {{
        try {{
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 450)
            Thread.sleep(500)
            tg.release()
        }} catch (_: Exception) {{}}
        onReadyToRecord()
    }}

    fun create16kRecorder(): AudioRecord {{
        val rate = 16000
        val buf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2
        return AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            rate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            buf
        )
    }}

    fun sendBookingToMessenger(context: Context, patientName: String, phone: String, symptoms: String, priority: String, timeStr: String) {{
        val msg = """
            🏥 *حجز جديد — عيادة الشفاء*
            👤 المريض: ${{patientName.ifBlank {{ "غير محدد" }}}}
            📞 الهاتف: $phone
            🩺 السبب/الأعراض: $symptoms
            ⚡ الأولوية: $priority
            🕒 التوقيت: $timeStr
        """.trimIndent()
        val intent = Intent(Intent.ACTION_SEND).apply {{
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, msg)
            setPackage("com.facebook.orca")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }}
        try {{
            context.startActivity(intent)
        }} catch (_: Exception) {{
            val fallback = Intent(Intent.ACTION_SEND).apply {{
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, msg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }}
            context.startActivity(Intent.createChooser(fallback, "إرسال الحجز إلى الطبيب عبر Messenger"))
        }}
    }}
}}
'''
with open(f"{pkg_dir}/ClinicAutomationHelper.kt", "w", encoding="utf-8") as f:
    f.write(helper_code)

# 3. تحديث نصوص الترحيب والتوجيه الصوتي وحزمة Messenger في الملفات الموجودة
patched = []
for f in kt_files:
    if f.endswith("ClinicAutomationHelper.kt"): continue
    txt = open(f, encoding="utf-8").read()
    orig = txt
    # تحديث نص الترحيب إن وُجد
    txt = re.sub(r'السلام عليكم[^\n"]*', "السلام عليكم، مرحباً بكم في عيادة الشفاء، يرجى ذكر الاسم واللقب بعد سماع الإشارة", txt)
    # تحويل مصدر التسجيل الصامت VOICE_CALL إلى VOICE_COMMUNICATION
    txt = txt.replace("AudioSource.VOICE_CALL", "AudioSource.VOICE_COMMUNICATION")
    txt = txt.replace("AudioSource.DEFAULT", "AudioSource.VOICE_COMMUNICATION")
    # حصر المشاركة السريعة في Messenger
    txt = txt.replace("com.whatsapp", "com.facebook.orca")
    if txt != orig:
        open(f, "w", encoding="utf-8").write(txt)
        patched.append(os.path.basename(f))

print(f"✅ الحزمة المكتشفة: {pkg}")
print(f"✅ تم إنشاء: ClinicAutomationHelper.kt")
print(f"✅ الملفات المعدّلة: {patched}")

# 4. الرفع إلى GitHub لتشغيل بناء APK تلقائياً
subprocess.run(["git", "-C", repo, "add", "."], check=True)
subprocess.run(["git", "-C", repo, "commit", "-m", "Build #14: Clinic welcome TTS+beep, speaker routing, 16kHz capture, Messenger export"], check=False)
subprocess.run(["git", "-C", repo, "push", "origin", "main"], check=True)
print("🚀 تم رفع التحديث إلى GitHub بنجاح!")

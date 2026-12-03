package com.whispercppdemo.ui.main

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ClinicDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "sawt_dz_med_clinic.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE appointments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date_str TEXT NOT NULL,
                time_str TEXT NOT NULL,
                transcript TEXT NOT NULL,
                symptoms TEXT NOT NULL,
                specialty TEXT NOT NULL,
                triage_level TEXT NOT NULL,
                triage_score INTEGER NOT NULL,
                intent_label TEXT NOT NULL,
                time_modifier TEXT NOT NULL,
                inference_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS appointments")
        onCreate(db)
    }

    fun insertAppointment(item: MedicalAnalysisResult) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val values = ContentValues().apply {
            put("date_str", today)
            put("time_str", item.timestamp)
            put("transcript", item.rawTranscript)
            put("symptoms", item.detectedSymptoms.joinToString(" | "))
            put("specialty", item.specialty)
            put("triage_level", item.triageLevel)
            put("triage_score", item.triageScore)
            put("intent_label", item.intentLabel)
            put("time_modifier", item.timeModifier)
            put("inference_ms", item.inferenceMs)
        }
        writableDatabase.insert("appointments", null, values)
    }

    fun getAllAppointments(): List<MedicalAnalysisResult> {
        val list = mutableListOf<MedicalAnalysisResult>()
        val cursor = readableDatabase.rawQuery(
            "SELECT * FROM appointments ORDER BY id DESC",
            null
        )
        cursor.use {
            while (it.moveToNext()) {
                val symptomsRaw = it.getString(it.getColumnIndexOrThrow("symptoms"))
                list.add(
                    MedicalAnalysisResult(
                        rawTranscript = it.getString(it.getColumnIndexOrThrow("transcript")),
                        detectedSymptoms = symptomsRaw.split(" | "),
                        specialty = it.getString(it.getColumnIndexOrThrow("specialty")),
                        triageLevel = it.getString(it.getColumnIndexOrThrow("triage_level")),
                        triageScore = it.getInt(it.getColumnIndexOrThrow("triage_score")),
                        intentLabel = it.getString(it.getColumnIndexOrThrow("intent_label")),
                        timeModifier = it.getString(it.getColumnIndexOrThrow("time_modifier")),
                        timestamp = it.getString(it.getColumnIndexOrThrow("time_str")),
                        inferenceMs = it.getLong(it.getColumnIndexOrThrow("inference_ms"))
                    )
                )
            }
        }
        return list
    }

    fun clearAllAppointments() {
        writableDatabase.delete("appointments", null, null)
    }

    fun exportToCsv(outputDir: File): File {
        outputDir.mkdirs()
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date())
        val csvFile = File(outputDir, "Sawt-DZ-Med_Appointments_$stamp.csv")
        val cursor = readableDatabase.rawQuery("SELECT * FROM appointments ORDER BY id DESC", null)

        csvFile.outputStream().use { out ->
            // UTF-8 BOM لدعم العربية مباشرة في Microsoft Excel
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            val writer = out.bufferedWriter(Charsets.UTF_8)
            writer.write("التاريخ,الوقت,تصنيف_الاستعجال,التخصص,نوع_الطلب,التوقيت_المطلوب,الأعراض_المرصودة,نص_المكالمة_بالدارجة\n")
            cursor.use {
                while (it.moveToNext()) {
                    fun esc(s: String) = "\"${s.replace("\"", "\"\"")}\""
                    val row = listOf(
                        esc(it.getString(it.getColumnIndexOrThrow("date_str"))),
                        esc(it.getString(it.getColumnIndexOrThrow("time_str"))),
                        esc(it.getString(it.getColumnIndexOrThrow("triage_level"))),
                        esc(it.getString(it.getColumnIndexOrThrow("specialty"))),
                        esc(it.getString(it.getColumnIndexOrThrow("intent_label"))),
                        esc(it.getString(it.getColumnIndexOrThrow("time_modifier"))),
                        esc(it.getString(it.getColumnIndexOrThrow("symptoms"))),
                        esc(it.getString(it.getColumnIndexOrThrow("transcript")))
                    ).joinToString(",")
                    writer.write("$row\n")
                }
            }
            writer.flush()
        }
        return csvFile
    }
}

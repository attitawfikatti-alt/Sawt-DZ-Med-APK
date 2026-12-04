package com.whispercppdemo.ui.main

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun MainScreen(viewModel: MainScreenViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !viewModel.isModelLoaded) {
                viewModel.reloadModelFromStorage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importModelFromUri(uri)
    }

    val micPermissionState = rememberPermissionState(
        permission = android.Manifest.permission.RECORD_AUDIO,
        onPermissionResult = { granted -> if (granted) viewModel.toggleRecord() }
    )
    val callPermissionsState = rememberMultiplePermissionsState(
        permissions = listOf(
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.READ_CALL_LOG,
            android.Manifest.permission.ANSWER_PHONE_CALLS
        )
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "عيادة الشفاء — Sawt-DZ Med",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "الاستقبال الطبي الآلي بالدارجة الجزائرية (أوفلاين)",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF0D47A1),
                        titleContentColor = Color.White
                    )
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. حالة النموذج
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (viewModel.isModelLoaded) Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = viewModel.modelStatusText,
                                color = if (viewModel.isModelLoaded) Color(0xFF1B5E20) else Color(0xFFE65100),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (!viewModel.isModelLoaded) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.reloadModelFromStorage()
                                        modelPickerLauncher.launch(arrayOf("*/*"))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100))
                                ) {
                                    Text("اختيار النموذج", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // 2. مفتاح الرد الآلي لعيادة الشفاء
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (viewModel.autoAnswerEnabled) Color(0xFFE3F2FD) else Color(0xFFF5F5F5)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الرد الآلي (عيادة الشفاء)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF0D47A1)
                                )
                                Text(
                                    text = if (viewModel.autoAnswerEnabled) "مفعّل: يرد ويرحب ثم يطلق الإشارة للتسجيل" else "متوقف: التسجيل اليدوي فقط",
                                    fontSize = 11.sp,
                                    color = Color.DarkGray
                                )
                            }
                            Switch(
                                checked = viewModel.autoAnswerEnabled,
                                onCheckedChange = { checked ->
                                    if (checked) callPermissionsState.launchMultiplePermissionRequest()
                                    viewModel.setAutoAnswer(checked)
                                    if (checked) {
                                        try {
                                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                        } catch (_: Exception) {}
                                    }
                                }
                            )
                        }
                    }
                }

                // 3. زر التسجيل اليدوي أو حالة المعالجة
                item {
                    Button(
                        onClick = {
                            if (micPermissionState.status.isGranted) viewModel.toggleRecord()
                            else micPermissionState.launchPermissionRequest()
                        },
                        enabled = (viewModel.canTranscribe && !viewModel.isProcessingAudio) || viewModel.isRecording,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                viewModel.isRecording -> Color(0xFFD32F2F)
                                viewModel.isProcessingAudio -> Color(0xFFF57C00)
                                else -> Color(0xFF1565C0)
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = when {
                                viewModel.isRecording -> "إيقاف التسجيل وتفريغ الاسم والطلب..."
                                viewModel.isProcessingAudio -> "جاري تفريغ صوت المريض في الخلفية..."
                                else -> "تسجيل يدوي لطلب المريض"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // 4. بطاقة آخر حجز تم تفريغه
                viewModel.latestAnalysis?.let { analysis ->
                    item {
                        val badgeColor = if (analysis.triageScore >= 4) Color(0xFFC62828) else Color(0xFF2E7D32)
                        val triageArabic = if (analysis.triageScore >= 4) "مستعجل 🔴" else "حجز عادي 🟢"

                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F7FA)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(badgeColor, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(triageArabic, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text("الساعة: ${analysis.timestamp} (${analysis.inferenceMs} ms)", fontSize = 12.sp, color = Color.Gray)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "« ${analysis.rawTranscript} »",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color(0xFF1A237E)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("نوع الطلب: ${analysis.intentLabel} | التوجيه: ${analysis.specialty}", fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        val msg = viewModel.formatSingleAppointmentForDoctor(analysis)
                                        viewModel.sendToDoctorViaMessenger(context, msg)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0084FF)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("إرسال نسخة للطبيب عبر Messenger", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }

                // 5. جدول ترتيب الحجوزات اليومية
                if (viewModel.clinicQueue.isNotEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "ترتيب الحجوزات (${viewModel.clinicQueue.size}):",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = Color(0xFF311B92)
                                    )
                                    Row {
                                        TextButton(onClick = { viewModel.exportAppointmentsCsv() }) {
                                            Text("Excel", color = Color(0xFF1B5E20), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        TextButton(onClick = { viewModel.clearQueue() }) {
                                            Text("مسح", color = Color(0xFFC62828), fontSize = 12.sp)
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        val fullList = viewModel.formatAllAppointmentsForDoctor()
                                        viewModel.sendToDoctorViaMessenger(context, fullList)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0084FF)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("إرسال قائمة الحجوزات للطبيب (Messenger)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                    viewModel.exportStatusMessage?.let { status ->
                        item {
                            Text(text = status, color = Color(0xFF1B5E20), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    itemsIndexed(viewModel.clinicQueue) { index, item ->
                        val isUrgent = item.triageScore >= 4
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUrgent) Color(0xFFFFEBEE) else Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${index + 1} | ${item.timestamp} — ${if (isUrgent) "مستعجل 🔴" else "عادي 🟢"}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = if (isUrgent) Color(0xFFC62828) else Color(0xFF0D47A1)
                                    )
                                    TextButton(
                                        onClick = {
                                            val msg = viewModel.formatSingleAppointmentForDoctor(item)
                                            viewModel.sendToDoctorViaMessenger(context, msg)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Messenger ↗", color = Color(0xFF0084FF), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                                val extractedName = if (item.rawTranscript.contains("— الاسم:")) {
                                    item.rawTranscript.substringAfter("— الاسم:").trim()
                                } else {
                                    viewModel.extractPatientName(item.rawTranscript)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .background(Color(0xFFE8EAF6), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "👤 اسم المريض: $extractedName",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color(0xFF1A237E)
                                    )
                                    Text(
                                        text = "حجز رقم #${index + 1}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF0D47A1)
                                    )
                                }
                                Text(text = "« ${item.rawTranscript} »", fontSize = 13.sp, color = Color.DarkGray)
                                Text(
                                    text = "${item.intentLabel} • ${item.detectedSymptoms.joinToString("، ")}",
                                    fontSize = 12.sp,
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                // 6. خانة إرسال القائمة الدائمة للطبيب عبر ماسنجر
                item {
                    Button(
                        onClick = {
                            val fullList = viewModel.formatAllAppointmentsForDoctor()
                            viewModel.sendToDoctorViaMessenger(context, fullList)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0084FF)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = "📤 إرسال قائمة الحجوزات للطبيب عبر Messenger (${viewModel.clinicQueue.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}
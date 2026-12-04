package com.whispercppdemo.ui.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.content.Intent
import android.provider.Settings
import androidx.compose.ui.platform.LocalContext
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
    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importModelFromUri(uri)
        }
    }

    val micPermissionState = rememberPermissionState(
        permission = android.Manifest.permission.RECORD_AUDIO,
        onPermissionResult = { granted ->
            if (granted) viewModel.toggleRecord()
        }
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
                                text = "Sawt-DZ Med — استقبال العيادة",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "مساعد صوتي بالدارجة الجزائرية (100% أوفلاين)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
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
                // 1. بطاقة حالة النموذج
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
                                    onClick = { modelPickerLauncher.launch(arrayOf("*/*")) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100))
                                ) {
                                    Text("اختيار النموذج", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // 1.5 مفتاح الرد الآلي على المكالمات الواردة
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
                                    text = "الرد الآلي على المكالمات الواردة",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF0D47A1)
                                )
                                Text(
                                    text = if (viewModel.autoAnswerEnabled) "مفعّل: يرد، يرحب، ويسجل الموعد تلقائياً" else "متوقف: التسجيل اليدوي فقط",
                                    fontSize = 11.sp,
                                    color = Color.DarkGray
                                )
                            }
                            Switch(
                                checked = viewModel.autoAnswerEnabled,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        callPermissionsState.launchMultiplePermissionRequest()
                                    }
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

                // 2. لوحة الردود الصوتية للسكرتيرة
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "الردود الصوتية الآلية (صوت أمينة):",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.playPrompt("welcome.mp3") },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text("ترحيب", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.playPrompt("confirm.mp3") },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text("تأكيد", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.playPrompt("repeat.mp3") },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text("إعادة", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.playPrompt("urgent.mp3") },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                ) {
                                    Text("استعجالي", fontSize = 12.sp, color = Color(0xFFC62828))
                                }
                            }
                        }
                    }
                }

                // 3. زر تسجيل صوت المريض
                item {
                    Button(
                        onClick = {
                            if (micPermissionState.status.isGranted) {
                                viewModel.toggleRecord()
                            } else {
                                micPermissionState.launchPermissionRequest()
                            }
                        },
                        enabled = viewModel.canTranscribe || viewModel.isRecording,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (viewModel.isRecording) Color(0xFFD32F2F) else Color(0xFF1565C0)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                    ) {
                        Text(
                            text = if (viewModel.isRecording) "إيقاف التسجيل وتحليل كلام المريض..." else "بدء تسجيل مكالمة / طلب المريض",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // 4. بطاقة نتيجة الفرز الطبي الفوري
                viewModel.latestAnalysis?.let { analysis ->
                    item {
                        val badgeColor = when {
                            analysis.triageScore >= 4 -> Color(0xFFC62828)
                            analysis.triageScore == 3 -> Color(0xFFEF6C00)
                            else -> Color(0xFF2E7D32)
                        }
                        val triageArabic = when {
                            analysis.triageScore >= 4 -> "حالة استعجالية (${analysis.triageLevel})"
                            analysis.triageScore == 3 -> "أولوية متوسطة (${analysis.triageLevel})"
                            else -> "فحص عادي (${analysis.triageLevel})"
                        }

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
                                    Text(
                                        text = "الزمن: ${analysis.inferenceMs} ms",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "« ${analysis.rawTranscript} »",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color(0xFF1A237E)
                                )
                                Divider(modifier = Modifier.padding(vertical = 8.dp))
                                Text("الطلب: ${analysis.intentLabel} | التوقيت: ${analysis.timeModifier}", fontSize = 13.sp)
                                Text("الأعراض المرصودة: ${analysis.detectedSymptoms.joinToString("، ")}", fontSize = 13.sp)
                                Text("التوجيه المقترح: ${analysis.specialty}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 5. سجل المواعيد المسجلة اليوم
                if (viewModel.clinicQueue.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سجل المرضى والمواعيد (${viewModel.clinicQueue.size}):",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Row {
                                TextButton(onClick = { viewModel.exportAppointmentsCsv() }) {
                                    Text("تصدير Excel", color = Color(0xFF1B5E20), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                TextButton(onClick = { viewModel.clearQueue() }) {
                                    Text("مسح", color = Color(0xFFC62828), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    viewModel.exportStatusMessage?.let { status ->
                        item {
                            Text(text = status, color = Color(0xFF1B5E20), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    items(viewModel.clinicQueue) { item ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${item.timestamp} — ${item.intentLabel}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = item.specialty,
                                        fontSize = 12.sp,
                                        color = Color(0xFF0D47A1)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = item.rawTranscript, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

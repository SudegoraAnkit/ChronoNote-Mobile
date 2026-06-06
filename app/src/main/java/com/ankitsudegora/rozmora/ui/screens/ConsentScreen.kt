package com.ankitsudegora.rozmora.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankitsudegora.rozmora.presentation.RozmoraViewModel

@Composable
fun ConsentScreen(viewModel: RozmoraViewModel) {
    var language by remember { mutableStateOf("English") } // "English", "Hindi", "Arabic"
    var acceptLocalDb by remember { mutableStateOf(false) }
    var acceptTimerService by remember { mutableStateOf(false) }
    var acceptPrivacyPolicy by remember { mutableStateOf(false) }

    val contentMap = mapOf(
        "English" to mapOf(
            "title" to "Welcome to Rozmora",
            "subtitle" to "Mastering the Everyday",
            "desc" to "In compliance with the Indian Digital Personal Data Protection Act (DPDPA) and global privacy standards, we require your explicit consent before processing any data locally. All data remains 100% on your device.",
            "cb1" to "I consent to store my personal tasks and habits inside the local SQLite database on this device.",
            "cb2" to "I consent to run a background foreground service to track my Pomodoro focus sessions and play sounds.",
            "cb3" to "I accept the Rozmora Privacy Policy and understand I can purge all my data at any time.",
            "btn" to "Agree & Continue",
            "lang" to "Select Language:"
        ),
        "Hindi" to mapOf(
            "title" to "रोज़मोरा में आपका स्वागत है",
            "subtitle" to "हर दिन को बेहतर बनाना",
            "desc" to "भारतीय डिजिटल व्यक्तिगत डेटा संरक्षण अधिनियम (DPDPA) के अनुपालन में, हमें डेटा प्रोसेस करने से पहले आपकी स्पष्ट सहमति की आवश्यकता है। आपका सारा डेटा 100% आपके डिवाइस पर रहता है।",
            "cb1" to "मैं इस डिवाइस पर स्थानीय डेटाबेस में अपने व्यक्तिगत कार्यों और आदतों को सहेजने की सहमति देता हूँ।",
            "cb2" to "मैं पोमोडोरो टाइमर चलाने के लिए पृष्ठभूमि सेवा (background service) चलाने की सहमति देता हूँ।",
            "cb3" to "मैं गोपनीयता नीति स्वीकार करता हूँ और समझता हूँ कि मैं किसी भी समय अपना पूरा डेटा हटा सकता हूँ।",
            "btn" to "सहमत हूँ और आगे बढ़ें",
            "lang" to "भाषा चुनें:"
        ),
        "Arabic" to mapOf(
            "title" to "مرحباً بك في روزمورا",
            "subtitle" to "إتقان الحياة اليومية",
            "desc" to "امتثالاً لقانون حماية البيانات الشخصية الرقمية الهندي (DPDPA) ومعايير الخصوصية العالمية، نطلب موافقتك الصريحة قبل معالجة أي بيانات محلياً. تظل جميع البيانات على جهازك بنسبة 100%.",
            "cb1" to "أوافق على تخزين مهامي وعاداتي الشخصية داخل قاعدة البيانات المحلية على هذا الجهاز.",
            "cb2" to "أوافق على تشغيل خدمة الخلفية لتتبع مؤقت البومودورو وتشغيل الأصوات.",
            "cb3" to "أوافق على سياسة خصوصية روزمورا وأدرك أنه يمكنني مسح جميع بياناتي في أي وقت.",
            "btn" to "موافق ومتابعة",
            "lang" to "اختر اللغة:"
        )
    )

    val currentContent = contentMap[language] ?: contentMap["English"]!!

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = currentContent["title"]!!,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Text(
                text = currentContent["subtitle"]!!,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )

            // Language Selector Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                Text(
                    text = currentContent["lang"]!!,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf("English", "Hindi", "Arabic").forEach { lang ->
                    val isSel = language == lang
                    Button(
                        onClick = { language = lang },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(lang, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = currentContent["desc"]!!,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Checkbox consent options (Non-pre-ticked)
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { acceptLocalDb = !acceptLocalDb }
                ) {
                    Checkbox(
                        checked = acceptLocalDb,
                        onCheckedChange = { acceptLocalDb = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = currentContent["cb1"]!!,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { acceptTimerService = !acceptTimerService }
                ) {
                    Checkbox(
                        checked = acceptTimerService,
                        onCheckedChange = { acceptTimerService = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = currentContent["cb2"]!!,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { acceptPrivacyPolicy = !acceptPrivacyPolicy }
                ) {
                    Checkbox(
                        checked = acceptPrivacyPolicy,
                        onCheckedChange = { acceptPrivacyPolicy = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = currentContent["cb3"]!!,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val allAccepted = acceptLocalDb && acceptTimerService && acceptPrivacyPolicy
            Button(
                onClick = { if (allAccepted) viewModel.grantConsent() },
                enabled = allAccepted,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2E7D32), // Emerald Green
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    text = currentContent["btn"]!!,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

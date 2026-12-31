package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.FORM_LEVELS
import com.example.core.tr
import com.example.data.ExamAttempt
import com.example.data.FeedbackCategory
import com.example.data.FeedbackItem
import com.example.data.LearningProgress
import com.example.data.NotificationItem
import com.example.data.PaymentRecord
import com.example.data.PublicAppConfig
import com.example.data.UserProfile
import com.example.data.local.OfflineExamEntity
import com.example.data.local.OfflineResourceEntity
import com.example.data.local.PendingSyncEntity
import com.example.ui.AiStreamState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.TierBadge
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SavannaGold

private val HUB_SECTIONS = listOf(
    "progress" to ("Maendeleo" to "Progress"),
    "learning_path" to ("Njia Yangu" to "AI Path"),
    "offline" to ("Offline" to "Offline"),
    "subscription" to ("Premium" to "Premium"),
    "notifications" to ("Taarifa" to "Alerts"),
    "feedback" to ("Maoni" to "Feedback"),
    "help" to ("Msaada" to "Help"),
    "account" to ("Akaunti" to "Account")
)

@Composable
fun StudentHubScreen(
    lang: AppLanguage,
    initialSection: String,
    isOnline: Boolean,
    profile: UserProfile?,
    config: PublicAppConfig,
    progressList: List<LearningProgress>,
    examAttempts: List<ExamAttempt>,
    learningPathState: AiStreamState,
    offlineResources: List<OfflineResourceEntity>,
    offlineExams: List<OfflineExamEntity>,
    pendingSync: List<PendingSyncEntity>,
    notifications: List<NotificationItem>,
    myFeedback: List<FeedbackItem>,
    myPayments: List<PaymentRecord>,
    darkModeEnabled: Boolean,
    isVerifiedOwner: Boolean,
    onGenerateLearningPath: () -> Unit,
    onDeleteOffline: (String) -> Unit,
    onSyncPending: () -> Unit,
    onCreatePaymentRef: (gateway: String, phone: String) -> Unit,
    onMarkNotifRead: (String) -> Unit,
    onUpdateNotifPrefs: (Boolean, Boolean, Boolean, Boolean) -> Unit,
    onSubmitFeedback: (cat: String, subj: String, msg: String) -> Unit,
    onSaveProfile: (name: String, school: String, form: String, lang: AppLanguage) -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onOpenTeacherPortal: () -> Unit,
    onOpenOwnerPortal: () -> Unit,
    onSignOut: () -> Unit
) {
    var section by remember(initialSection) {
        mutableStateOf(if (HUB_SECTIONS.any { it.first == initialSection }) initialSection else "progress")
    }
    var offlineReader by remember { mutableStateOf<OfflineResourceEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(HUB_SECTIONS) { (id, labels) ->
                FilterChip(
                    selected = section == id,
                    onClick = { section = id },
                    label = { Text(if (lang == AppLanguage.SW) labels.first else labels.second) },
                    modifier = Modifier.testTag("hub_chip_$id")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (section) {
                "progress" -> {
                    item {
                        Text(tr(lang, "Maendeleo Yangu", "My Progress"), style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        val completed = progressList.count { it.completed }
                        val avg = if (examAttempts.isEmpty()) 0 else examAttempts.map { (it.score * 100 / it.totalQuestions.coerceAtLeast(1)).toInt() }.average().toInt()
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatCard(tr(lang, "Masomo", "Lessons"), "$completed", Modifier.weight(1f))
                            StatCard(tr(lang, "Mitihani", "Exams"), "${examAttempts.size}", Modifier.weight(1f))
                            StatCard(tr(lang, "Wastani", "Avg Score"), "$avg%", Modifier.weight(1f))
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(tr(lang, "Chati ya Alama za Mitihani", "Recent Exam Score Chart"), style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(12.dp))
                                if (examAttempts.isEmpty()) {
                                    Text(tr(lang, "Fanya mtihani wa mazoezi ili kuona chati hapa.", "Complete a practice exam to view your score chart."), style = MaterialTheme.typography.bodySmall)
                                } else {
                                    val chartData = examAttempts.take(6).reversed().map {
                                        (it.score.toFloat() / it.totalQuestions.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                                    }
                                    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                                        val barCount = chartData.size.coerceAtLeast(1)
                                        val slotWidth = size.width / barCount
                                        val barWidth = (slotWidth * 0.55f).coerceAtMost(44.dp.toPx())
                                        chartData.forEachIndexed { i, frac ->
                                            val h = (size.height - 16.dp.toPx()) * frac.coerceAtLeast(0.08f)
                                            val left = i * slotWidth + (slotWidth - barWidth) / 2f
                                            drawRoundRect(
                                                color = if (frac >= 0.6f) EmeraldPrimary else SavannaGold,
                                                topLeft = Offset(left, size.height - h),
                                                size = Size(barWidth, h),
                                                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "learning_path" -> {
                    item {
                        Text(tr(lang, "Njia Yangu ya Kujifunza (AI)", "My AI Learning Path"), style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onGenerateLearningPath,
                            enabled = isOnline && learningPathState !is AiStreamState.Loading,
                            modifier = Modifier.fillMaxWidth().testTag("generate_learning_path_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(tr(lang, "Tengeneza Mpango wa Wiki kwa AI", "Generate Weekly AI Study Plan"))
                        }
                        Spacer(Modifier.height(10.dp))
                        when (learningPathState) {
                            is AiStreamState.Loading -> CircularProgressIndicator()
                            is AiStreamState.Streaming -> Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Text(learningPathState.text, modifier = Modifier.padding(14.dp))
                            }
                            is AiStreamState.Success -> Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                                Text(learningPathState.text, modifier = Modifier.padding(14.dp))
                            }
                            is AiStreamState.Error -> ErrorBanner(learningPathState.message)
                            is AiStreamState.Idle -> EmptyStateCard(
                                Icons.Rounded.AutoAwesome,
                                tr(lang, "Mpango binafsi uko tayari", "Personalized plan ready"),
                                tr(lang, "AI itatumia maendeleo yako na mada ulizokosea kupendekeza hatua zinazofuata.", "AI uses your completed lessons and weak exam topics to map next steps.")
                            )
                        }
                    }
                }

                "offline" -> {
                    item {
                        IntegrationNoticeBanner(
                            title = tr(lang, "Mfumo wa Hybrid Online & Offline", "Hybrid Online & Offline Notice"),
                            body = tr(
                                lang,
                                "Offline: Notes/vitabu vilivyopakuliwa, mitihani iliyohifadhiwa, maendeleo ya kifaa.\nOnline: AI Tutor, AI Special, cloud sync, video streaming na malipo.",
                                "Offline: Downloaded notes/books, cached exams, local sync queue.\nOnline required: AI Tutor, AI Special, video streaming, cloud sync & payments."
                            )
                        )
                    }
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(tr(lang, "Foleni ya Kusawazisha", "Pending Sync Queue"), style = MaterialTheme.typography.titleMedium)
                                    Text("${pendingSync.size} record(s) queued", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(onClick = onSyncPending, enabled = isOnline && pendingSync.isNotEmpty()) {
                                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr(lang, "Sawazisha", "Sync"))
                                }
                            }
                        }
                    }
                    if (offlineResources.isEmpty()) {
                        item {
                            EmptyStateCard(
                                Icons.Rounded.CloudOff,
                                tr(lang, "Hakuna notes zilizopakuliwa", "No offline downloads yet"),
                                tr(lang, "Fungua Digital Library na ubonyeze Offline kuhifadhi notes.", "Open Digital Library and tap Offline inside any lesson.")
                            )
                        }
                    } else {
                        items(offlineResources, key = { it.id }) { res ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth().clickable { offlineReader = res }
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(res.title, style = MaterialTheme.typography.titleMedium)
                                        Text("${res.subject} • ${res.formLevel} • Offline Ready", style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton(onClick = { onDeleteOffline(res.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove download")
                                    }
                                }
                            }
                        }
                    }
                    if (offlineExams.isNotEmpty()) {
                        item { Text(tr(lang, "Mitihani iliyohifadhiwa: ${offlineExams.size}", "Cached Offline Exams: ${offlineExams.size}"), style = MaterialTheme.typography.labelLarge) }
                    }
                }

                "subscription" -> {
                    item {
                        var gateway by remember { mutableStateOf("SELCOM_SANDBOX") }
                        var phone by remember { mutableStateOf("") }
                        IntegrationNoticeBanner(
                            title = "PENDING PAYMENT GATEWAY INTEGRATION",
                            body = tr(
                                lang,
                                "Malipo halisi ya Selcom / Pesapal yanahitaji backend webhook na API credentials za merchant. Hali hii ni Sandbox Reference pekee — haikutozi fedha halisi.",
                                "Production Selcom / Pesapal verification requires server-side webhooks & merchant API keys. This flow records Sandbox references only — no real charge is made."
                            )
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("EDUSERVE PREMIUM", style = MaterialTheme.typography.titleLarge)
                                    TierBadge(profile?.subscriptionTier ?: "FREE")
                                }
                                Text(
                                    "TSh ${config.premiumPriceTzs} / ${config.premiumDurationDays} ${tr(lang, "siku", "days")}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = EmeraldPrimary
                                )
                                Text(
                                    tr(
                                        lang,
                                        "• Maudhui maalumu ya maktaba (Premium)\n• Mitihani na ripoti za kina\n• Video lessons zote zilizoidhinishwa\n• Kumbuka: Subscription haijumuishi mobile data.",
                                        "• Premium library notes & summaries\n• Advanced practice exams & reports\n• Approved video lessons\n• Note: Subscription does NOT include mobile data."
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = gateway == "SELCOM_SANDBOX", onClick = { gateway = "SELCOM_SANDBOX" }, label = { Text("Selcom Sandbox") })
                                    FilterChip(selected = gateway == "PESAPAL_SANDBOX", onClick = { gateway = "PESAPAL_SANDBOX" }, label = { Text("Pesapal Sandbox") })
                                }
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it },
                                    label = { Text(tr(lang, "Namba ya simu (hiari)", "Phone hint (optional)")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { onCreatePaymentRef(gateway, phone) },
                                    modifier = Modifier.fillMaxWidth().testTag("create_payment_ref_btn")
                                ) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr(lang, "Tengeneza Payment Reference (Sandbox)", "Create Sandbox Payment Reference"))
                                }
                            }
                        }
                    }
                    items(myPayments, key = { it.id.ifBlank { it.referenceCode } }) { p ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(p.referenceCode, style = MaterialTheme.typography.titleSmall)
                                    Text("${p.gateway} • TSh ${p.amountTzs}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusPill(p.status)
                            }
                        }
                    }
                }

                "notifications" -> {
                    item {
                        var nContent by remember(profile) { mutableStateOf(profile?.notifNewContent ?: true) }
                        var nExams by remember(profile) { mutableStateOf(profile?.notifExams ?: true) }
                        var nUpdates by remember(profile) { mutableStateOf(profile?.notifUpdates ?: true) }
                        var nAccount by remember(profile) { mutableStateOf(profile?.notifAccount ?: true) }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(tr(lang, "Mipangilio ya Taarifa", "Notification Preferences"), style = MaterialTheme.typography.titleMedium)
                                PrefSwitchRow(tr(lang, "Maudhui mapya", "New lessons & videos"), nContent) { nContent = it }
                                PrefSwitchRow(tr(lang, "Mitihani & Matokeo", "Exams & announcements"), nExams) { nExams = it }
                                PrefSwitchRow(tr(lang, "Maboresho ya app", "App updates"), nUpdates) { nUpdates = it }
                                PrefSwitchRow(tr(lang, "Akaunti & Premium", "Account & subscription"), nAccount) { nAccount = it }
                                Button(onClick = { onUpdateNotifPrefs(nContent, nExams, nUpdates, nAccount) }) { Text(tr(lang, "Hifadhi", "Save")) }
                            }
                        }
                    }
                    items(notifications, key = { it.id.ifBlank { it.title } }) { n ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (n.seen) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth().clickable { if (!n.seen) onMarkNotifRead(n.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(n.category)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(n.body, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                "feedback" -> {
                    item {
                        var cat by remember { mutableStateOf("FEEDBACK") }
                        var subj by remember { mutableStateOf("") }
                        var msg by remember { mutableStateOf("") }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(tr(lang, "Maoni & Mapendekezo Mapya", "Feedback & New Feature Ideas"), style = MaterialTheme.typography.titleMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(FeedbackCategory.entries) { c ->
                                        FilterChip(
                                            selected = cat == c.name,
                                            onClick = { cat = c.name },
                                            label = { Text(if (lang == AppLanguage.SW) c.labelSw else c.labelEn) }
                                        )
                                    }
                                }
                                OutlinedTextField(value = subj, onValueChange = { subj = it }, label = { Text(tr(lang, "Kichwa", "Subject")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text(tr(lang, "Maelezo", "Message")) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onSubmitFeedback(cat, subj, msg)
                                        subj = ""
                                        msg = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("submit_feedback_btn")
                                ) { Text(tr(lang, "Tuma Maoni", "Submit Feedback")) }
                            }
                        }
                    }
                    items(myFeedback, key = { it.id.ifBlank { it.subject } }) { f ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(f.subject, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(f.status)
                                }
                                Text(f.message, style = MaterialTheme.typography.bodySmall)
                                if (f.ownerReply.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Reply: ${f.ownerReply}", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                "help" -> {
                    val faqs = if (lang == AppLanguage.SW) listOf(
                        "Jinsi ya kutumia AI Tutor" to "Fungua tab ya AI Tutor, chagua somo na uliza kwa Kiswahili au English. Inahitaji internet.",
                        "Jinsi ya kusoma Offline" to "Fungua Digital Library, fungua notes kisha bonyeza 'Offline'. Soma kupitia Offline Centre bila internet.",
                        "Jinsi ya kuomba mada inayokosekana" to "Kwenye AI Tutor au Search isiyo na matokeo, bonyeza REQUEST MISSING CONTENT.",
                        "Malipo ya Premium (TSh 3,000/mwezi)" to "Mfumo wa malipo upo kwenye Sandbox mode mpaka gateway ya Selcom/Pesapal iunganishwe upande wa server."
                    ) else listOf(
                        "How to use AI Tutor" to "Open the AI Tutor tab, pick a subject, and ask in Kiswahili or English. Internet is required.",
                        "How to study Offline" to "Open Digital Library, tap a lesson, and press 'Offline'. Read anytime in Offline Centre.",
                        "How to request missing topics" to "Tap REQUEST MISSING CONTENT in AI Tutor or empty Search to notify AI Uchambuzi.",
                        "Premium Plan (TSh 3,000/mo)" to "Payments run in Sandbox reference mode until live Selcom/Pesapal backend webhooks are configured."
                    )
                    items(faqs) { (q, a) ->
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(q, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                "account" -> {
                    item {
                        var name by remember(profile) { mutableStateOf(profile?.fullName ?: "") }
                        var school by remember(profile) { mutableStateOf(profile?.schoolName ?: "") }
                        var form by remember(profile) { mutableStateOf(profile?.formLevel ?: "Form 4") }
                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(tr(lang, "Akaunti Yangu", "My Account"), style = MaterialTheme.typography.titleLarge)
                                Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill("Role: ${profile?.role ?: "STUDENT"}")
                                    TierBadge(profile?.subscriptionTier ?: "FREE")
                                }
                                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(tr(lang, "Jina Kamili", "Full Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = school, onValueChange = { school = it }, label = { Text(tr(lang, "Jina la Shule", "School Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(FORM_LEVELS) { f ->
                                        FilterChip(selected = form == f, onClick = { form = f }, label = { Text(f) })
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr(lang, "Lugha:", "Language:"), style = MaterialTheme.typography.labelLarge)
                                    FilterChip(selected = lang == AppLanguage.SW, onClick = { onToggleLanguage(AppLanguage.SW) }, label = { Text("Kiswahili") })
                                    FilterChip(selected = lang == AppLanguage.EN, onClick = { onToggleLanguage(AppLanguage.EN) }, label = { Text("English") })
                                }
                                PrefSwitchRow(tr(lang, "Muonekano wa Giza (Dark Mode)", "Dark Mode"), darkModeEnabled, onToggleDarkMode)
                                Button(onClick = { onSaveProfile(name, school, form, lang) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(tr(lang, "Hifadhi Taarifa", "Save Profile"))
                                }
                                OutlinedButton(onClick = onOpenTeacherPortal, modifier = Modifier.fillMaxWidth()) {
                                    Text(tr(lang, "Fungua Teacher Portal", "Open Teacher Portal"))
                                }
                                if (isVerifiedOwner) {
                                    Button(onClick = onOpenOwnerPortal, modifier = Modifier.fillMaxWidth()) {
                                        Text(tr(lang, "Fungua Owner Admin Hub", "Open Owner Admin Hub"))
                                    }
                                }
                                TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().testTag("sign_out_btn")) {
                                    Text(tr(lang, "Toka kwenye Akaunti (Logout)", "Sign Out"), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    offlineReader?.let { r ->
        AlertDialog(
            onDismissRequest = { offlineReader = null },
            title = { Text(r.title) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    StatusPill("${r.subject} • Offline Mode")
                    Spacer(Modifier.height(8.dp))
                    Text(r.bodyContent, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { offlineReader = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = EmeraldPrimary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PrefSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

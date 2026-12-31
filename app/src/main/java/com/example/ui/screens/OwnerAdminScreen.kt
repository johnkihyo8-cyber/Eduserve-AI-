package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.FORM_LEVELS
import com.example.core.TANZANIA_SUBJECTS
import com.example.core.tr
import com.example.data.AdminFinanceConfig
import com.example.data.AuditLogEntry
import com.example.data.ContentSubmission
import com.example.data.FeedbackItem
import com.example.data.ImprovementIdea
import com.example.data.LibraryItem
import com.example.data.PaymentRecord
import com.example.data.PublicAppConfig
import com.example.data.TopicGap
import com.example.data.UserProfile
import com.example.ui.AiStreamState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess

private val OWNER_TABS = listOf(
    "overview" to "Overview",
    "entrance" to "Entrance Door",
    "ai_special" to "AI Special",
    "uchambuzi" to "AI Uchambuzi",
    "bulk" to "Bulk Upload",
    "finance" to "Finance",
    "lab" to "Innovation Lab",
    "ops" to "Feedback & Logs"
)

@Composable
fun OwnerAdminScreen(
    lang: AppLanguage,
    config: PublicAppConfig,
    financeConfig: AdminFinanceConfig,
    allUsers: List<UserProfile>,
    libraryItems: List<LibraryItem>,
    allSubmissions: List<ContentSubmission>,
    topicGaps: List<TopicGap>,
    allFeedback: List<FeedbackItem>,
    allPayments: List<PaymentRecord>,
    improvementIdeas: List<ImprovementIdea>,
    auditLogs: List<AuditLogEntry>,
    uchambuziState: AiStreamState,
    innovationPlanState: AiStreamState,
    isBusy: Boolean,
    onBackToStudent: () -> Unit,
    onSeedStarterPack: () -> Unit,
    onRunAiReview: (ContentSubmission) -> Unit,
    onDecideSubmission: (ContentSubmission, status: String, tier: String, note: String) -> Unit,
    onSetAiSpecialEnabled: (Boolean) -> Unit,
    onRunAiSpecial: (subj: String, topic: String, form: String, lang: AppLanguage, type: String) -> Unit,
    onRunUchambuzi: () -> Unit,
    onSubmitBulkBatch: (List<ContentSubmission>) -> Unit,
    onSavePricing: (price: Long, days: Long, version: String, notes: String) -> Unit,
    onSavePayout: (primary: String, secondary: String, pPct: Long, sPct: Long) -> Unit,
    onRunInnovationPlan: (instruction: String, version: String) -> Unit,
    onUpdateIdeaStatus: (ImprovementIdea, String) -> Unit,
    onReplyFeedback: (FeedbackItem, String, String) -> Unit,
    onPublishAnnouncement: (title: String, summary: String, cat: String, src: String, url: String, aud: String) -> Unit
) {
    var activeTab by remember { mutableStateOf("overview") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToStudent) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text("Owner Super Admin", style = MaterialTheme.typography.headlineSmall)
                Text("v${config.currentVersion} • Role-Verified Control Centre", style = MaterialTheme.typography.bodySmall)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(OWNER_TABS) { (id, label) ->
                FilterChip(
                    selected = activeTab == id,
                    onClick = { activeTab = id },
                    label = { Text(label) },
                    modifier = Modifier.testTag("owner_tab_$id")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                "overview" -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OwnerMetric("Users", "${allUsers.size}", Modifier.weight(1f))
                            OwnerMetric("Library", "${libraryItems.size}", Modifier.weight(1f))
                            OwnerMetric("Pending", "${allSubmissions.count { it.status == "PENDING" || it.status == "UNDER_REVIEW" }}", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OwnerMetric("Topic Gaps", "${topicGaps.size}", Modifier.weight(1f))
                            OwnerMetric("Feedback", "${allFeedback.size}", Modifier.weight(1f))
                            OwnerMetric("Payments", "${allPayments.size}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Quick Bootstrap", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Publish the original TIE-aligned Starter Curriculum Pack (4 lessons, 2 timed exams, 2 official info notices) into Firestore.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = onSeedStarterPack,
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth().testTag("seed_starter_pack_btn")
                                ) {
                                    Text(if (isBusy) "Publishing..." else "Publish Starter Curriculum Pack")
                                }
                            }
                        }
                    }
                    item {
                        IntegrationNoticeBanner(
                            title = "System Integration Status",
                            body = "• Firebase Auth (Google Sign-In): CONNECTED\n• Cloud Firestore & App Check: CONNECTED\n• Firebase AI Logic (Gemini): CONNECTED\n• Selcom / Pesapal Webhooks: PENDING INTEGRATION\n• Large Video/PDF Cloud Bucket: PENDING STORAGE INTEGRATION"
                        )
                    }
                }

                "entrance" -> {
                    if (allSubmissions.isEmpty()) {
                        item {
                            EmptyStateCard(Icons.Rounded.AutoAwesome, "Entrance Door is Clear", "Teacher, AI Special, and Bulk uploads wait here for Owner review.")
                        }
                    } else {
                        items(allSubmissions, key = { it.id.ifBlank { it.title } }) { sub ->
                            var chosenTier by remember(sub.id) { mutableStateOf(if (sub.requestedTier == "PREMIUM") "PREMIUM" else "FREE") }
                            var note by remember(sub.id) { mutableStateOf(sub.reviewerNote) }
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        StatusPill("${sub.origin} • ${sub.subject}")
                                        StatusPill(sub.status)
                                    }
                                    Text(sub.title, style = MaterialTheme.typography.titleMedium)
                                    Text(sub.bodyContent.take(260), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (sub.aiReviewSummary.isNotBlank()) {
                                        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp)) {
                                            Text("AI Review: ${sub.aiReviewSummary}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(selected = chosenTier == "FREE", onClick = { chosenTier = "FREE" }, label = { Text("FREE") })
                                        FilterChip(selected = chosenTier == "PREMIUM", onClick = { chosenTier = "PREMIUM" }, label = { Text("PREMIUM") })
                                        FilterChip(selected = chosenTier == "DRAFT", onClick = { chosenTier = "DRAFT" }, label = { Text("DRAFT") })
                                    }
                                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Reviewer Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { onRunAiReview(sub) }, enabled = !isBusy) { Text("AI Check") }
                                        Button(onClick = { onDecideSubmission(sub, "PUBLISHED", chosenTier, note) }, enabled = !isBusy) { Text("Approve & Publish") }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = { onDecideSubmission(sub, "NEEDS_CHANGES", "DRAFT", note) }) { Text("Changes") }
                                        OutlinedButton(onClick = { onDecideSubmission(sub, "REJECTED", "DRAFT", note) }) { Text("Reject", color = StatusError) }
                                    }
                                }
                            }
                        }
                    }
                }

                "ai_special" -> {
                    item {
                        var subject by remember { mutableStateOf("Biology") }
                        var topic by remember { mutableStateOf("Cell Structure") }
                        var formLevel by remember { mutableStateOf("Form 2") }
                        var contentLang by remember { mutableStateOf(AppLanguage.SW) }
                        var type by remember { mutableStateOf("NOTES") }

                        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("AI Special Control", style = MaterialTheme.typography.titleLarge)
                                    StatusPill(
                                        label = if (config.aiSpecialEnabled) "ACTIVE" else "STOPPED",
                                        containerColor = if (config.aiSpecialEnabled) EmeraldPrimary.copy(alpha = 0.14f) else StatusError.copy(alpha = 0.14f),
                                        contentColor = if (config.aiSpecialEnabled) StatusSuccess else StatusError
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onSetAiSpecialEnabled(true) },
                                        enabled = !config.aiSpecialEnabled,
                                        modifier = Modifier.weight(1f).testTag("start_ai_special_btn")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("START")
                                    }
                                    Button(
                                        onClick = { onSetAiSpecialEnabled(false) },
                                        enabled = config.aiSpecialEnabled,
                                        colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                                        modifier = Modifier.weight(1f).testTag("stop_ai_special_btn")
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("STOP")
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(TANZANIA_SUBJECTS) { s -> FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }) }
                                }
                                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Target Topic") }, modifier = Modifier.fillMaxWidth())
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(FORM_LEVELS) { f -> FilterChip(selected = formLevel == f, onClick = { formLevel = f }, label = { Text(f) }) }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = contentLang == AppLanguage.SW, onClick = { contentLang = AppLanguage.SW }, label = { Text("SW") })
                                    FilterChip(selected = contentLang == AppLanguage.EN, onClick = { contentLang = AppLanguage.EN }, label = { Text("EN") })
                                    FilterChip(selected = type == "NOTES", onClick = { type = "NOTES" }, label = { Text("NOTES") })
                                    FilterChip(selected = type == "SUMMARY", onClick = { type = "SUMMARY" }, label = { Text("SUMMARY") })
                                }
                                Button(
                                    onClick = { onRunAiSpecial(subject, topic, formLevel, contentLang, type) },
                                    enabled = config.aiSpecialEnabled && !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                    else Text("Generate Draft -> Entrance Door")
                                }
                                Text(
                                    "Safety Rule: AI Special never auto-publishes. Drafts always enter Entrance Door for Owner approval & FREE/PREMIUM selection.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                "uchambuzi" -> {
                    item {
                        Button(
                            onClick = onRunUchambuzi,
                            enabled = uchambuziState !is AiStreamState.Loading,
                            modifier = Modifier.fillMaxWidth().testTag("run_uchambuzi_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Run AI Uchambuzi Content-Gap Report")
                        }
                        Spacer(Modifier.height(8.dp))
                        when (uchambuziState) {
                            is AiStreamState.Loading -> CircularProgressIndicator()
                            is AiStreamState.Streaming -> Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) { Text(uchambuziState.text, modifier = Modifier.padding(12.dp)) }
                            is AiStreamState.Success -> Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) { Text(uchambuziState.text, modifier = Modifier.padding(12.dp)) }
                            is AiStreamState.Error -> ErrorBanner(uchambuziState.message)
                            else -> Unit
                        }
                    }
                    items(topicGaps, key = { it.id.ifBlank { "${it.subject}_${it.topic}" } }) { gap ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${gap.subject}: ${gap.topic}", style = MaterialTheme.typography.titleSmall)
                                    Text("${gap.formLevel} • ${gap.language} • ${gap.requestCount} requests", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = { onRunAiSpecial(gap.subject, gap.topic, gap.formLevel, AppLanguage.fromCode(gap.language), "NOTES") },
                                    enabled = config.aiSpecialEnabled && !isBusy
                                ) { Text("AI Special") }
                            }
                        }
                    }
                }

                "bulk" -> {
                    item {
                        BulkUploadPanel(
                            existingTitles = libraryItems.map { it.title.lowercase() }.toSet(),
                            isBusy = isBusy,
                            onSubmitBatch = onSubmitBulkBatch
                        )
                    }
                }

                "finance" -> {
                    item {
                        OwnerFinancePanel(
                            config = config,
                            financeConfig = financeConfig,
                            payments = allPayments,
                            onSavePricing = onSavePricing,
                            onSavePayout = onSavePayout
                        )
                    }
                }

                "lab" -> {
                    item {
                        OwnerInnovationLabPanel(
                            currentVersion = config.currentVersion,
                            ideas = improvementIdeas,
                            planState = innovationPlanState,
                            onRunPlan = onRunInnovationPlan,
                            onUpdateStatus = onUpdateIdeaStatus
                        )
                    }
                }

                "ops" -> {
                    item {
                        OwnerOpsPanel(
                            lang = lang,
                            feedback = allFeedback,
                            auditLogs = auditLogs,
                            onReplyFeedback = onReplyFeedback,
                            onPublishAnnouncement = onPublishAnnouncement
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun BulkUploadPanel(
    existingTitles: Set<String>,
    isBusy: Boolean,
    onSubmitBatch: (List<ContentSubmission>) -> Unit
) {
    val staged = remember { mutableStateListOf<ContentSubmission>() }
    var csvText by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        var added = 0
        uris.forEach { uri ->
            val rawName = uri.lastPathSegment?.substringAfterLast('/') ?: "Resource"
            val cleanTitle = rawName.substringBeforeLast('.').replace('_', ' ').take(100)
            if (!existingTitles.contains(cleanTitle.lowercase()) && staged.none { it.title.equals(cleanTitle, true) }) {
                staged.add(
                    ContentSubmission(
                        title = cleanTitle,
                        description = "Staged from device document picker ($rawName)",
                        subject = "General",
                        topic = cleanTitle,
                        formLevel = "Form 4",
                        language = "SW",
                        contentType = "NOTES",
                        requestedTier = "FREE",
                        origin = "BULK_ADMIN",
                        bodyContent = "File reference staged: $uri (Connect Cloud Storage bucket for binary hosting).",
                        copyrightConfirmed = true,
                        status = "PENDING"
                    )
                )
                added++
            }
        }
        statusMsg = "Staged $added file(s). Duplicate titles skipped."
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IntegrationNoticeBanner(
            title = "Cloud Binary Storage Pending",
            body = "Metadata, duplicate detection, and CSV/note batching work live with Firestore. Large PDF/video binary hosting requires Firebase Storage or S3 bucket setup."
        )
        Button(
            onClick = { picker.launch(arrayOf("application/pdf", "text/plain", "text/csv", "image/*")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Select Multiple Files (PDF / Notes / CSV)")
        }
        OutlinedTextField(
            value = csvText,
            onValueChange = { csvText = it },
            label = { Text("Paste Batch Lines: Subject | Form | Topic | Title") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(onClick = {
            var count = 0
            csvText.lines().map { it.trim() }.filter { it.isNotBlank() }.forEach { line ->
                val parts = line.split("|").map { it.trim() }
                if (parts.size >= 4 && !existingTitles.contains(parts[3].lowercase())) {
                    staged.add(
                        ContentSubmission(
                            title = parts[3],
                            subject = parts[0],
                            formLevel = parts[1],
                            topic = parts[2],
                            language = "SW",
                            contentType = "NOTES",
                            requestedTier = "FREE",
                            origin = "BULK_ADMIN",
                            bodyContent = "Batch item queued for ${parts[0]} — ${parts[2]} (${parts[1]}).",
                            copyrightConfirmed = true,
                            status = "PENDING"
                        )
                    )
                    count++
                }
            }
            statusMsg = "Previewed $count line(s)."
            csvText = ""
        }) { Text("Preview Batch Lines") }
        statusMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary) }
        if (staged.isNotEmpty()) {
            Text("Staged Batch (${staged.size}):", style = MaterialTheme.typography.titleSmall)
            staged.forEach { item ->
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Text("${item.subject} • ${item.formLevel} — ${item.title}", modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(
                onClick = {
                    onSubmitBatch(staged.toList())
                    staged.clear()
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Queue Batch into Entrance Door") }
        }
    }
}

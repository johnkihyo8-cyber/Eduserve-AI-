package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.tr
import com.example.data.AnnouncementItem
import com.example.data.ExamAttempt
import com.example.data.ExamItem
import com.example.data.StarterCurriculum
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.TierBadge
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import kotlinx.coroutines.delay

@Composable
fun ExamsScreen(
    lang: AppLanguage,
    exams: List<ExamItem>,
    attempts: List<ExamAttempt>,
    announcements: List<AnnouncementItem>,
    isPremiumUser: Boolean,
    initialTab: Int = 0,
    onCacheOffline: (ExamItem) -> Unit,
    onFinishAttempt: (exam: ExamItem, score: Int, total: Int, weakTopics: String) -> Unit,
    onOpenSubscription: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var activeExam by remember { mutableStateOf<ExamItem?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(tr(lang, "Mitihani", "Exams")) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(tr(lang, "Historia", "History")) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(tr(lang, "Matokeo & Info", "Results Info")) }
            )
        }

        when (selectedTab) {
            0 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (exams.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Quiz,
                            title = tr(lang, "Hakuna mitihani bado", "No published exams yet"),
                            subtitle = tr(
                                lang,
                                "Owner anaweza kuchapisha Starter Curriculum Pack au kuunda mitihani mipya.",
                                "The Owner can publish the Starter Curriculum Pack or add practice exams."
                            )
                        )
                    }
                } else {
                    items(exams, key = { it.id.ifBlank { it.title } }) { exam ->
                        val locked = exam.accessTier == "PREMIUM" && !isPremiumUser
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(exam.subject)
                                        StatusPill(exam.formLevel)
                                    }
                                    TierBadge(exam.accessTier)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(exam.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "${exam.durationMinutes} min • ${StarterCurriculum.parseQuestions(exam.questionsJson).size} Qs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { if (locked) onOpenSubscription() else activeExam = exam },
                                        modifier = Modifier.weight(1f).testTag("start_exam_btn")
                                    ) {
                                        Text(if (locked) tr(lang, "Premium", "Unlock") else tr(lang, "Anza Mtihani", "Start Exam"))
                                    }
                                    OutlinedButton(onClick = { onCacheOffline(exam) }) {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = "Cache offline", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (attempts.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Timer,
                            title = tr(lang, "Bado hujafanya mtihani", "No exam history yet"),
                            subtitle = tr(lang, "Alama zako na mada za kurudia zitaonekana hapa.", "Your scores and revision topics will appear here.")
                        )
                    }
                } else {
                    items(attempts, key = { it.id.ifBlank { "${it.examId}_${it.score}" } }) { a ->
                        val pct = (a.score * 100 / a.totalQuestions.coerceAtLeast(1)).toInt()
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.examTitle, style = MaterialTheme.typography.titleMedium)
                                    Text(a.subject, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (a.weakTopics.isNotBlank()) {
                                        Text(
                                            tr(lang, "Rudia: ${a.weakTopics}", "Revise: ${a.weakTopics}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusError
                                        )
                                    }
                                }
                                StatusPill(
                                    label = "${a.score}/${a.totalQuestions} ($pct%)",
                                    containerColor = if (pct >= 60) EmeraldPrimary.copy(alpha = 0.14f) else StatusError.copy(alpha = 0.14f),
                                    contentColor = if (pct >= 60) StatusSuccess else StatusError
                                )
                            }
                        }
                    }
                }
            }

            2 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    IntegrationNoticeBanner(
                        title = tr(lang, "Taarifa Rasmi za Mitihani", "Official Results Transparency"),
                        body = tr(
                            lang,
                            "EDUSERVE AI haitengenezi matokeo ya uongo ya NECTA. Tumia viungo rasmi pekee kuthibitisha matokeo.",
                            "EDUSERVE AI never fabricates NECTA results. Official exam links are clearly labeled below."
                        )
                    )
                }
                if (announcements.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Campaign,
                            title = tr(lang, "Hakuna matangazo kwa sasa", "No announcements published yet"),
                            subtitle = tr(lang, "Matangazo rasmi ya mitihani yatawekwa na Admin.", "Official exam announcements will be published by Admin.")
                        )
                    }
                } else {
                    items(announcements, key = { it.id.ifBlank { it.title } }) { ann ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                StatusPill(ann.sourceLabel.ifBlank { ann.category })
                                Spacer(Modifier.height(6.dp))
                                Text(ann.title, style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(ann.summary, style = MaterialTheme.typography.bodySmall)
                                if (ann.externalUrl.startsWith("https://")) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ann.externalUrl))
                                            context.startActivity(intent)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Open link", tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(ann.externalUrl, style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeExam?.let { exam ->
        ExamRunnerDialog(
            lang = lang,
            exam = exam,
            onDismiss = { activeExam = null },
            onComplete = { score, total, weakTopics ->
                onFinishAttempt(exam, score, total, weakTopics)
            }
        )
    }
}

@Composable
private fun ExamRunnerDialog(
    lang: AppLanguage,
    exam: ExamItem,
    onDismiss: () -> Unit,
    onComplete: (score: Int, total: Int, weakTopics: String) -> Unit
) {
    val questions = remember(exam) { StarterCurriculum.parseQuestions(exam.questionsJson) }
    val answers = remember { mutableStateMapOf<Int, Int>() }
    var submitted by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf((exam.durationMinutes * 60).toInt().coerceAtLeast(60)) }

    LaunchedEffect(submitted) {
        while (!submitted && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (secondsLeft == 0 && !submitted) {
            submitted = true
        }
    }

    val score = remember(submitted) {
        if (!submitted) 0
        else questions.indices.count { i -> answers[i] == questions[i].correctIndex }
    }
    val weakTopics = remember(submitted) {
        if (!submitted) ""
        else questions.indices
            .filter { i -> answers[i] != questions[i].correctIndex }
            .map { questions[it].topic }
            .distinct()
            .joinToString(", ")
    }

    LaunchedEffect(submitted) {
        if (submitted && questions.isNotEmpty()) {
            onComplete(score, questions.size, weakTopics)
        }
    }

    val mins = secondsLeft / 60
    val secs = secondsLeft % 60

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(exam.subject, fontWeight = FontWeight.Bold)
                StatusPill(label = "%02d:%02d".format(mins, secs), icon = Icons.Rounded.Timer)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (questions.isEmpty()) {
                    Text(tr(lang, "Mtihani huu hauna maswali bado.", "This exam has no questions yet."))
                } else {
                    if (submitted) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    tr(lang, "Matokeo: $score / ${questions.size}", "Score: $score / ${questions.size}"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (weakTopics.isNotBlank()) {
                                    Text(
                                        tr(lang, "Mada za kurudia: $weakTopics", "Revise topics: $weakTopics"),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    questions.forEachIndexed { idx, q ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${idx + 1}. ${q.prompt}", style = MaterialTheme.typography.titleSmall)
                            q.options.forEachIndexed { optIdx, opt ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !submitted) { answers[idx] = optIdx }
                                ) {
                                    RadioButton(
                                        selected = answers[idx] == optIdx,
                                        onClick = { if (!submitted) answers[idx] = optIdx },
                                        enabled = !submitted
                                    )
                                    Text(opt, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (submitted) {
                                val right = answers[idx] == q.correctIndex
                                Text(
                                    text = (if (right) "✓ " else "✗ ") + q.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (right) StatusSuccess else StatusError
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!submitted && questions.isNotEmpty()) {
                Button(onClick = { submitted = true }) {
                    Text(tr(lang, "Wasilisha", "Submit"))
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(tr(lang, "Funga", "Close"))
                }
            }
        },
        dismissButton = {
            if (!submitted) {
                TextButton(onClick = onDismiss) { Text(tr(lang, "Ghairi", "Cancel")) }
            }
        }
    )
}

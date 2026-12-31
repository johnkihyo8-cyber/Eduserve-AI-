package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.TANZANIA_SUBJECTS
import com.example.core.tr
import com.example.data.TutorMessage
import com.example.ui.AiStreamState
import com.example.ui.components.ConnectivityChip
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LocalBannerImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg

@Composable
fun AiTutorScreen(
    lang: AppLanguage,
    isOnline: Boolean,
    formLevel: String,
    messages: List<TutorMessage>,
    aiState: AiStreamState,
    missingTopicSuggestion: Pair<String, String>?,
    onAsk: (question: String, subject: String) -> Unit,
    onRequestMissingContent: (subject: String, topic: String, context: String) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("All") }
    var showTutorial by remember { mutableStateOf(false) }

    val quickPrompts = if (lang == AppLanguage.SW) {
        listOf(
            "Eleza muundo na kazi ya seli (Biology)",
            "Nifundishe quadratic equations hatua kwa hatua",
            "Tofauti ya tashibiha na sitiari"
        )
    } else {
        listOf(
            "Explain the structure and function of a cell",
            "Teach me Ohm's Law with a worked example",
            "How do I solve quadratic equations?"
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    tr(lang, "AI Tutor ($formLevel)", "AI Tutor ($formLevel)"),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    tr(lang, "Inahitaji internet • Kiswahili & English", "Online AI • Bilingual step-by-step"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ConnectivityChip(isOnline)
                IconButton(onClick = { showTutorial = true }, modifier = Modifier.testTag("ai_tutorial_btn")) {
                    Icon(Icons.Rounded.HelpOutline, contentDescription = "AI Tutorial")
                }
            }
        }

        // Subject filter pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(listOf("All") + TANZANIA_SUBJECTS.take(8)) { subj ->
                FilterChip(
                    selected = selectedSubject == subj,
                    onClick = { selectedSubject = subj },
                    label = { Text(subj) }
                )
            }
        }

        // Chat Feed
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (messages.isEmpty() && aiState is AiStreamState.Idle) {
                item {
                    LocalBannerImage(
                        resId = R.drawable.img_ai_tutor_banner,
                        contentDescription = "AI Tutor knowledge book banner",
                        aspectRatio = 16f / 9f,
                        modifier = Modifier.clip(RoundedCornerShape(20.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        tr(lang, "Mada za kuanzia haraka:", "Quick starter questions:"),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        quickPrompts.forEach { prompt ->
                            OutlinedButton(
                                onClick = {
                                    question = prompt
                                    onAsk(prompt, selectedSubject)
                                    question = ""
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(prompt, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id.ifBlank { "${it.sender}_${it.text.hashCode()}" } }) { msg ->
                val isUser = msg.sender == "USER"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (isUser) EmeraldPrimary else MaterialTheme.colorScheme.surface,
                        contentColor = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = if (isUser) 0.dp else 1.dp,
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (!isUser) {
                                val verified = msg.sourceType == "VERIFIED_LIBRARY"
                                StatusPill(
                                    label = if (verified) {
                                        tr(lang, "NYENZO ILIYOTHIBITISHWA", "VERIFIED LIBRARY NOTE")
                                    } else {
                                        tr(lang, "MAELEZO YA AI (SI MAKTABA)", "AI EXPLANATION")
                                    },
                                    containerColor = if (verified) StatusSuccessBg else StatusInfoBg,
                                    contentColor = if (verified) StatusSuccess else StatusInfo,
                                    icon = if (verified) Icons.Rounded.Verified else Icons.Rounded.AutoAwesome
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            when (aiState) {
                is AiStreamState.Loading -> item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(tr(lang, "AI Tutor inafikiria...", "AI Tutor is thinking..."))
                    }
                }
                is AiStreamState.Streaming -> item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(0.92f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            StatusPill(tr(lang, "INAANDIKA...", "STREAMING..."))
                            Spacer(Modifier.height(6.dp))
                            Text(aiState.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is AiStreamState.Error -> item {
                    ErrorBanner(aiState.message)
                }
                else -> Unit
            }

            // AI Uchambuzi trigger button when topic isn't in verified library
            if (missingTopicSuggestion != null) {
                item {
                    Surface(
                        color = GoldContainer,
                        contentColor = OnGoldContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                tr(
                                    lang,
                                    "Mada hii bado haina notes zilizothibitishwa kwenye maktaba.",
                                    "No verified EduServe Library notes were found for this topic yet."
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onRequestMissingContent(
                                        missingTopicSuggestion.first,
                                        missingTopicSuggestion.second,
                                        "Requested from AI Tutor conversation"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OnGoldContainer),
                                modifier = Modifier.testTag("request_missing_content_btn")
                            ) {
                                Icon(Icons.Rounded.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr(lang, "OMBA MAUDHUI (REQUEST MISSING CONTENT)", "REQUEST MISSING CONTENT"))
                            }
                        }
                    }
                }
            }
        }

        // Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    placeholder = {
                        Text(
                            tr(lang, "Uliza swali la somo...", "Ask a subject question..."),
                            maxLines = 1
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_tutor_input")
                )
                IconButton(
                    onClick = {
                        val toSend = question
                        question = ""
                        onAsk(toSend, selectedSubject)
                    },
                    enabled = question.isNotBlank() && aiState !is AiStreamState.Loading && aiState !is AiStreamState.Streaming,
                    modifier = Modifier.testTag("ai_tutor_send_btn")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send question",
                        tint = EmeraldPrimary
                    )
                }
            }
        }
    }

    if (showTutorial) {
        AlertDialog(
            onDismissRequest = { showTutorial = false },
            title = { Text(tr(lang, "AI Tutorial — Mwongozo", "AI Tutorial — How to Learn")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(lang, "1. Chagua somo hapo juu kisha uliza kwa Kiswahili au English.", "1. Select a subject chip above and ask in Kiswahili or English."))
                    Text(tr(lang, "2. AI inakupa jibu kulingana na kidato chako na notes za maktaba.", "2. Replies adapt to your Form level and cite verified Library notes when available."))
                    Text(tr(lang, "3. Ikiwa mada haipo maktabani, bonyeza REQUEST MISSING CONTENT ili AI Uchambuzi na AI Special zitengeneze notes.", "3. If a topic is missing from the library, tap REQUEST MISSING CONTENT to feed AI Uchambuzi & AI Special."))
                    Text(tr(lang, "4. AI Tutor inahitaji internet; notes zilizopakuliwa zinafanya kazi offline.", "4. AI Tutor requires internet; downloaded notes work offline in Offline Centre."))
                }
            },
            confirmButton = {
                TextButton(onClick = { showTutorial = false }) { Text("OK") }
            }
        )
    }
}

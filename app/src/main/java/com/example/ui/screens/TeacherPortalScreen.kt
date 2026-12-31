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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.FORM_LEVELS
import com.example.core.TANZANIA_SUBJECTS
import com.example.core.tr
import com.example.data.ContentSubmission
import com.example.data.ContentType
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldPrimary

@Composable
fun TeacherPortalScreen(
    lang: AppLanguage,
    profile: UserProfile?,
    mySubmissions: List<ContentSubmission>,
    isBusy: Boolean,
    onBackToStudent: () -> Unit,
    onSubmitContent: (
        title: String,
        description: String,
        subject: String,
        topic: String,
        formLevel: String,
        langCode: String,
        contentType: String,
        requestedTier: String,
        bodyContent: String,
        mediaUrl: String,
        sourceAttr: String,
        copyrightOk: Boolean,
        asDraft: Boolean
    ) -> Unit,
    onSaveTeacherProfile: (qual: String, specialty: String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToStudent) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column {
                Text(tr(lang, "Teacher Portal — Studio ya Walimu", "Teacher Portal"), style = MaterialTheme.typography.headlineSmall)
                Text(tr(lang, "Maudhui yote hupitia Entrance Door", "All submissions pass Entrance Door review"), style = MaterialTheme.typography.bodySmall)
            }
        }

        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(tr(lang, "Pakia", "Upload")) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(tr(lang, "Niliyowasilisha", "Submissions")) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(tr(lang, "Wasifu & Mapato", "Profile & Pay")) })
        }

        when (tab) {
            0 -> {
                var title by remember { mutableStateOf("") }
                var description by remember { mutableStateOf("") }
                var subject by remember { mutableStateOf(TANZANIA_SUBJECTS.first()) }
                var topic by remember { mutableStateOf("") }
                var formLevel by remember { mutableStateOf("Form 4") }
                var langCode by remember { mutableStateOf("SW") }
                var contentType by remember { mutableStateOf("NOTES") }
                var requestedTier by remember { mutableStateOf("FREE") }
                var bodyContent by remember { mutableStateOf("") }
                var mediaUrl by remember { mutableStateOf("") }
                var sourceAttr by remember { mutableStateOf("") }
                var copyrightOk by remember { mutableStateOf(false) }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr(lang, "Kichwa cha Somo", "Lesson Title")) }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(tr(lang, "Maelezo Mafupi", "Short Description")) }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Text(tr(lang, "Somo", "Subject"), style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(TANZANIA_SUBJECTS) { s -> FilterChip(selected = subject == s, onClick = { subject = s }, label = { Text(s) }) }
                        }
                        OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text(tr(lang, "Mada", "Topic")) }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Text(tr(lang, "Kidato", "Class / Form"), style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(FORM_LEVELS) { f -> FilterChip(selected = formLevel == f, onClick = { formLevel = f }, label = { Text(f) }) }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ContentType.entries) { c ->
                                FilterChip(selected = contentType == c.name, onClick = { contentType = c.name }, label = { Text(c.labelEn) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = langCode == "SW", onClick = { langCode = "SW" }, label = { Text("SW") })
                            FilterChip(selected = langCode == "EN", onClick = { langCode = "EN" }, label = { Text("EN") })
                            FilterChip(selected = langCode == "BOTH", onClick = { langCode = "BOTH" }, label = { Text("SW/EN") })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = requestedTier == "FREE", onClick = { requestedTier = "FREE" }, label = { Text("Request FREE") })
                            FilterChip(selected = requestedTier == "PREMIUM", onClick = { requestedTier = "PREMIUM" }, label = { Text("Request PREMIUM") })
                        }
                        OutlinedTextField(
                            value = bodyContent,
                            onValueChange = { bodyContent = it },
                            label = { Text(tr(lang, "Maudhui ya Notes / Maswali", "Lesson Notes / Summary / Q&A")) },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = mediaUrl, onValueChange = { mediaUrl = it }, label = { Text("Optional Video/Resource URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(value = sourceAttr, onValueChange = { sourceAttr = it }, label = { Text(tr(lang, "Chanzo / Hakimiliki", "Source Attribution")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = copyrightOk, onCheckedChange = { copyrightOk = it })
                            Text(
                                tr(lang, "Nathibitisha maudhui haya yana ruhusa na hayavunji hakimiliki.", "I confirm these materials are original or properly licensed."),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    onSubmitContent(title, description, subject, topic, formLevel, langCode, contentType, requestedTier, bodyContent, mediaUrl, sourceAttr, copyrightOk, true)
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) { Text(tr(lang, "Hifadhi Draft", "Save Draft")) }
                            Button(
                                onClick = {
                                    onSubmitContent(title, description, subject, topic, formLevel, langCode, contentType, requestedTier, bodyContent, mediaUrl, sourceAttr, copyrightOk, false)
                                    title = ""; bodyContent = ""; topic = ""
                                },
                                enabled = !isBusy && copyrightOk,
                                modifier = Modifier.weight(1f).testTag("teacher_submit_btn")
                            ) { Text(tr(lang, "Tuma Entrance Door", "Submit for Review")) }
                        }
                    }
                }
            }

            1 -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mySubmissions.isEmpty()) {
                    item {
                        EmptyStateCard(
                            Icons.Rounded.UploadFile,
                            tr(lang, "Bado hujawasilisha maudhui", "No submissions yet"),
                            tr(lang, "Maudhui yako yataonyesha hali ya ukaguzi wa Entrance Door hapa.", "Your submitted notes and review decisions will appear here.")
                        )
                    }
                } else {
                    items(mySubmissions, key = { it.id.ifBlank { it.title } }) { sub ->
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    StatusPill(sub.subject)
                                    StatusPill(sub.status)
                                }
                                Text(sub.title, style = MaterialTheme.typography.titleMedium)
                                Text("${sub.formLevel} • Req: ${sub.requestedTier} • Approved: ${sub.approvedTier}", style = MaterialTheme.typography.bodySmall)
                                if (sub.reviewerNote.isNotBlank()) {
                                    Text("Owner Note: ${sub.reviewerNote}", style = MaterialTheme.typography.bodySmall, color = EmeraldPrimary)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                var qual by remember(profile) { mutableStateOf(profile?.teacherQualification ?: "") }
                var specialty by remember(profile) { mutableStateOf(profile?.teacherSubjectSpecialty ?: "") }
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(tr(lang, "Taarifa za Kitaaluma", "Academic Credentials"), style = MaterialTheme.typography.titleMedium)
                                StatusPill(if (profile?.teacherVerified == true) "VERIFIED TEACHER" else "PENDING VERIFICATION")
                                OutlinedTextField(value = qual, onValueChange = { qual = it }, label = { Text(tr(lang, "Shahada / Stashahada", "Qualification")) }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = specialty, onValueChange = { specialty = it }, label = { Text(tr(lang, "Masomo unayofundisha", "Subject Specialty")) }, modifier = Modifier.fillMaxWidth())
                                Button(onClick = { onSaveTeacherProfile(qual, specialty) }) { Text(tr(lang, "Hifadhi", "Save Credentials")) }
                            }
                        }
                    }
                    item {
                        IntegrationNoticeBanner(
                            title = tr(lang, "Mapato ya Walimu (PENDING)", "Teacher Revenue Share (Pending)"),
                            body = tr(
                                lang,
                                "Mawasilisho yaliyochapishwa: ${mySubmissions.count { it.status == "PUBLISHED" }}. Mfumo wa malipo ya walimu utaamilishwa baada ya makubaliano ya kisheria na muunganisho wa Selcom/Pesapal.",
                                "Published items: ${mySubmissions.count { it.status == "PUBLISHED" }}. Teacher payouts require a signed agreement and live gateway integration."
                            )
                        )
                    }
                }
            }
        }
    }
}

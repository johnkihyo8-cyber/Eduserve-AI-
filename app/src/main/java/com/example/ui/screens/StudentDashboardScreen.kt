package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Help
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.tr
import com.example.data.AnnouncementItem
import com.example.data.ExamAttempt
import com.example.data.LearningProgress
import com.example.data.LibraryItem
import com.example.data.UserProfile
import com.example.ui.components.ConnectivityChip
import com.example.ui.components.LocalBannerImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TierBadge
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.SavannaGold

data class DashboardTile(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun StudentDashboardScreen(
    lang: AppLanguage,
    profile: UserProfile?,
    isOnline: Boolean,
    libraryItems: List<LibraryItem>,
    progressList: List<LearningProgress>,
    examAttempts: List<ExamAttempt>,
    announcements: List<AnnouncementItem>,
    offlineCount: Int,
    unreadNotifs: Int,
    isVerifiedOwner: Boolean,
    onSearchSubmit: (String) -> Unit,
    onNavigateTab: (Int) -> Unit,
    onOpenHubSection: (String) -> Unit,
    onOpenTeacherPortal: () -> Unit,
    onOpenOwnerPortal: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val completedCount = remember(progressList) { progressList.count { it.completed } }
    val totalLibrary = libraryItems.size.coerceAtLeast(1)
    val completionFraction = (completedCount.toFloat() / totalLibrary.toFloat()).coerceIn(0f, 1f)
    val avgScore = remember(examAttempts) {
        if (examAttempts.isEmpty()) 0
        else examAttempts.map { (it.score * 100 / it.totalQuestions.coerceAtLeast(1)).toInt() }.average().toInt()
    }

    val modules = remember(lang, isVerifiedOwner) {
        listOf(
            DashboardTile("ai_tutor", tr(lang, "AI Tutor", "AI Tutor"), Icons.Rounded.AutoAwesome, EmeraldPrimary),
            DashboardTile("ai_tutorial", tr(lang, "AI Tutorial", "AI Tutorial"), Icons.Rounded.Lightbulb, SavannaGold),
            DashboardTile("library", tr(lang, "Maktaba", "Library"), Icons.Rounded.MenuBook, Color(0xFF1A7F7D)),
            DashboardTile("videos", tr(lang, "Video", "Videos"), Icons.Rounded.VideoLibrary, Color(0xFF2563EB)),
            DashboardTile("exams", tr(lang, "Mitihani", "Exams"), Icons.Rounded.Quiz, Color(0xFF7C3AED)),
            DashboardTile("results", tr(lang, "Matokeo", "Results Info"), Icons.Rounded.Campaign, Color(0xFFB45309)),
            DashboardTile("progress", tr(lang, "Maendeleo", "My Progress"), Icons.Rounded.AutoGraph, EmeraldDark),
            DashboardTile("learning_path", tr(lang, "Njia Yangu", "Learning Path"), Icons.Rounded.School, Color(0xFF0F766E)),
            DashboardTile("offline", tr(lang, "Offline ($offlineCount)", "Offline ($offlineCount)"), Icons.Rounded.CloudDownload, Color(0xFF475569)),
            DashboardTile("subscription", tr(lang, "Premium", "Subscription"), Icons.Rounded.WorkspacePremium, SavannaGold),
            DashboardTile("notifications", tr(lang, "Taarifa", "Alerts"), Icons.Rounded.Notifications, Color(0xFFDC2626)),
            DashboardTile("feedback", tr(lang, "Maoni", "Feedback"), Icons.Rounded.Feedback, Color(0xFF059669)),
            DashboardTile("help", tr(lang, "Msaada", "Help Centre"), Icons.Rounded.Help, Color(0xFF334155)),
            DashboardTile("account", tr(lang, "Akaunti", "My Account"), Icons.Rounded.AccountCircle, EmeraldPrimary),
            DashboardTile("teacher", tr(lang, "Mwalimu", "Teacher Hub"), Icons.Rounded.School, Color(0xFF0369A1))
        ) + if (isVerifiedOwner) {
            listOf(DashboardTile("owner", tr(lang, "Owner Admin", "Owner Admin"), Icons.Rounded.AdminPanelSettings, Color(0xFF991B1B)))
        } else emptyList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting & Status Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "Karibu tena,", "Welcome back,"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = profile?.fullName?.ifBlank { "Mwanafunzi" } ?: "EduServe Learner",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(label = profile?.formLevel ?: "Form 4")
                        TierBadge(profile?.subscriptionTier ?: "FREE")
                    }
                }
                ConnectivityChip(isOnline)
            }
        }

        // Smart Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        tr(lang, "Tafuta somo, mada, kitabu, au mtihani...", "Smart Search: subject, topic, book, exam..."),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    Surface(
                        color = EmeraldPrimary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clickable { onSearchSubmit(searchQuery) }
                            .testTag("dashboard_search_go")
                    ) {
                        Text(
                            tr(lang, "Tafuta", "Go"),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_search_input")
            )
        }

        // Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onNavigateTab(1) }
                    .testTag("hero_ai_tutor_card")
            ) {
                LocalBannerImage(
                    resId = R.drawable.img_hero_eduserve,
                    contentDescription = "Tanzanian secondary students learning with EduServe AI",
                    aspectRatio = 16f / 9f
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xE6063B2A),
                                    Color(0x88063B2A),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp)
                        .fillMaxWidth(0.70f)
                ) {
                    StatusPill(
                        label = "EDUSERVE AI",
                        containerColor = SavannaGold,
                        contentColor = Color(0xFF2B1C00),
                        icon = Icons.Rounded.Star
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr(lang, "Uliza AI Tutor Saa Yoyote", "Ask AI Tutor Anything"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr(
                            lang,
                            "Pata maelezo hatua kwa hatua kwa Kiswahili au Kiingereza.",
                            "Step-by-step help tailored to your Form level."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Progress Snapshot Row
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenHubSection("progress") }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = EmeraldPrimary,
                                startAngle = -90f,
                                sweepAngle = 360f * completionFraction.coerceAtLeast(0.05f),
                                useCenter = false,
                                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${(completionFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            tr(lang, "Maendeleo ya Masomo", "Learning Progress"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            tr(
                                lang,
                                "$completedCount masomo • ${examAttempts.size} mitihani • Wastani $avgScore%",
                                "$completedCount completed • ${examAttempts.size} exams • Avg $avgScore%"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (unreadNotifs > 0) {
                            Text(
                                tr(lang, "Una taarifa $unreadNotifs mpya", "$unreadNotifs unread notification(s)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SavannaGold
                            )
                        }
                    }
                }
            }
        }

        // Quick Module Grid (3 per row inside LazyColumn item)
        item {
            SectionHeader(title = tr(lang, "Moduli Zote za Kujifunza", "All Learning Modules"))
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                modules.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { tile ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        when (tile.id) {
                                            "ai_tutor" -> onNavigateTab(1)
                                            "library", "videos" -> onNavigateTab(2)
                                            "exams" -> onNavigateTab(3)
                                            "teacher" -> onOpenTeacherPortal()
                                            "owner" -> onOpenOwnerPortal()
                                            else -> onOpenHubSection(tile.id)
                                        }
                                    }
                                    .testTag("tile_${tile.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(tile.tint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(tile.icon, contentDescription = tile.title, tint = tile.tint, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Recommended Library Items
        item {
            SectionHeader(
                title = tr(lang, "Maudhui Yanayopendekezwa", "Recommended Lessons"),
                actionText = tr(lang, "Ona Yote", "See All"),
                onAction = { onNavigateTab(2) }
            )
            Spacer(Modifier.height(8.dp))
            if (libraryItems.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr(
                            lang,
                            "Maktaba bado haina maudhui yaliyochapishwa. Owner anaweza kuchapisha Starter Curriculum Pack au kutumia AI Special.",
                            "No published lessons yet. The Owner can publish the Starter Curriculum Pack or run AI Special from Owner Admin."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(libraryItems.take(6)) { item ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { onNavigateTab(2) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatusPill(item.subject)
                                    TierBadge(item.accessTier)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${item.formLevel} • ${item.contentType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Educational News & Official Exam Info
        item {
            SectionHeader(
                title = tr(lang, "Habari za Elimu & Mitihani", "Educational News & Info"),
                actionText = tr(lang, "Matokeo", "Info"),
                onAction = { onOpenHubSection("results") }
            )
            Spacer(Modifier.height(8.dp))
            if (announcements.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GoldContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        tr(
                            lang,
                            "Taarifa rasmi za NECTA na shule zitaonekana hapa. EduServe AI haibuni matokeo ya uongo.",
                            "Official exam updates and verified result links will appear here. EduServe AI never fabricates exam results."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = OnGoldContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    announcements.take(3).forEach { ann ->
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
                                Text(
                                    ann.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.TANZANIA_SUBJECTS
import com.example.core.tr
import com.example.data.ContentType
import com.example.data.LibraryItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LocalBannerImage
import com.example.ui.components.StatusPill
import com.example.ui.components.TierBadge
import com.example.ui.theme.EmeraldPrimary

@Composable
fun LibraryScreen(
    lang: AppLanguage,
    initialQuery: String = "",
    libraryItems: List<LibraryItem>,
    downloadedIds: Set<String>,
    completedIds: Set<String>,
    isPremiumUser: Boolean,
    onDownloadOffline: (LibraryItem) -> Unit,
    onMarkComplete: (LibraryItem, Boolean) -> Unit,
    onOpenSubscription: () -> Unit,
    onRequestMissingTopic: (subject: String, topic: String, note: String) -> Unit
) {
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedSubject by remember { mutableStateOf("All") }
    var selectedType by remember { mutableStateOf("ALL") }
    var selectedTier by remember { mutableStateOf("ALL") }
    var readerItem by remember { mutableStateOf<LibraryItem?>(null) }

    val filtered = remember(query, selectedSubject, selectedType, selectedTier, libraryItems) {
        val q = query.trim().lowercase()
        libraryItems.filter { item ->
            (selectedSubject == "All" || item.subject.equals(selectedSubject, ignoreCase = true)) &&
                (selectedType == "ALL" || item.contentType == selectedType) &&
                (selectedTier == "ALL" || item.accessTier == selectedTier) &&
                (q.isBlank() ||
                    item.title.lowercase().contains(q) ||
                    item.topic.lowercase().contains(q) ||
                    item.subject.lowercase().contains(q) ||
                    item.formLevel.lowercase().contains(q) ||
                    item.authorName.lowercase().contains(q))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LocalBannerImage(
                resId = R.drawable.img_library_banner,
                contentDescription = "EduServe AI digital library banner",
                aspectRatio = 16f / 7f,
                modifier = Modifier.clip(RoundedCornerShape(20.dp))
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr(lang, "Tafuta kitabu, notes, mada, darasa...", "Search books, notes, topics, Form...")) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("All") + TANZANIA_SUBJECTS.take(8)) { subj ->
                        FilterChip(
                            selected = selectedSubject == subj,
                            onClick = { selectedSubject = subj },
                            label = { Text(subj) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTier == "ALL",
                            onClick = { selectedTier = "ALL" },
                            label = { Text(tr(lang, "Yote", "All")) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTier == "FREE",
                            onClick = { selectedTier = "FREE" },
                            label = { Text("FREE") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTier == "PREMIUM",
                            onClick = { selectedTier = "PREMIUM" },
                            label = { Text("PREMIUM") }
                        )
                    }
                    items(ContentType.entries) { type ->
                        FilterChip(
                            selected = selectedType == type.name,
                            onClick = { selectedType = if (selectedType == type.name) "ALL" else type.name },
                            label = { Text(if (lang == AppLanguage.SW) type.labelSw else type.labelEn) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.MenuBook,
                    title = tr(lang, "Hakuna maudhui yaliyopatikana", "No matching resources found"),
                    subtitle = tr(
                        lang,
                        "Tuma ombi la mada hii ili AI Uchambuzi na AI Special ziandae notes.",
                        "Request this missing topic to notify AI Uchambuzi & the Owner."
                    )
                )
                if (query.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            onRequestMissingTopic(
                                if (selectedSubject == "All") "General" else selectedSubject,
                                query,
                                "Requested via Digital Library Smart Search"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr(lang, "OMBA MADA: \"$query\"", "REQUEST TOPIC: \"$query\""))
                    }
                }
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.title } }) { item ->
                val locked = item.accessTier == "PREMIUM" && !isPremiumUser
                val isDownloaded = downloadedIds.contains(item.id)
                val isDone = completedIds.contains(item.id)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (locked) onOpenSubscription() else readerItem = item
                        }
                        .testTag("library_item_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(item.subject)
                                StatusPill(item.formLevel)
                            }
                            TierBadge(item.accessTier)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        if (item.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${item.contentType} • ${item.language} • ${item.authorName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isDone) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                }
                                if (isDownloaded) {
                                    Icon(Icons.Rounded.CloudDownload, contentDescription = "Offline ready", tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                }
                                if (locked) {
                                    Icon(Icons.Rounded.Lock, contentDescription = "Premium locked", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    readerItem?.let { item ->
        val isDownloaded = downloadedIds.contains(item.id)
        val isDone = completedIds.contains(item.id)
        AlertDialog(
            onDismissRequest = { readerItem = null },
            title = { Text(item.title, fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(item.subject)
                        StatusPill(item.formLevel)
                        TierBadge(item.accessTier)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(item.bodyContent, style = MaterialTheme.typography.bodyMedium)
                    if (item.sourceAttribution.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Source: ${item.sourceAttribution}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onDownloadOffline(item) },
                            enabled = item.offlineAllowed && !isDownloaded
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isDownloaded) "Saved" else "Offline")
                        }
                        Button(onClick = { onMarkComplete(item, !isDone) }) {
                            Text(if (isDone) "Completed" else "Mark Done")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { readerItem = null }) { Text(tr(lang, "Funga", "Close")) }
            }
        )
    }
}

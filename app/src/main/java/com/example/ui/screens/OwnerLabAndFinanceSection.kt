package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.data.AdminFinanceConfig
import com.example.data.AuditLogEntry
import com.example.data.FeedbackItem
import com.example.data.ImprovementIdea
import com.example.data.PaymentRecord
import com.example.data.PublicAppConfig
import com.example.ui.AiStreamState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.IntegrationNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.StatusError

@Composable
fun OwnerFinancePanel(
    config: PublicAppConfig,
    financeConfig: AdminFinanceConfig,
    payments: List<PaymentRecord>,
    onSavePricing: (price: Long, days: Long, version: String, notes: String) -> Unit,
    onSavePayout: (primary: String, secondary: String, pPct: Long, sPct: Long) -> Unit
) {
    var priceText by remember(config) { mutableStateOf(config.premiumPriceTzs.toString()) }
    var daysText by remember(config) { mutableStateOf(config.premiumDurationDays.toString()) }
    var versionText by remember(config) { mutableStateOf(config.currentVersion) }
    var releaseNotes by remember(config) { mutableStateOf(config.releaseNotes) }

    var primaryLabel by remember(financeConfig) { mutableStateOf(financeConfig.primaryAccountLabel) }
    var secondaryLabel by remember(financeConfig) { mutableStateOf(financeConfig.secondaryAccountLabel) }
    var primaryPct by remember(financeConfig) { mutableStateOf(financeConfig.primaryPercent.toString()) }
    var secondaryPct by remember(financeConfig) { mutableStateOf(financeConfig.secondaryPercent.toString()) }

    val confirmedTotal = payments.filter { it.status == "SANDBOX_CONFIRMED" }.sumOf { it.amountTzs }
    val pendingCount = payments.count { it.status == "PENDING_VERIFICATION" }
    val splitSum = (primaryPct.toLongOrNull() ?: 0L) + (secondaryPct.toLongOrNull() ?: 0L)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IntegrationNoticeBanner(
            title = "Gateway Reconciliation Mode (Sandbox)",
            body = "Allocation splits generate reports only; no real bank transfers occur until live Selcom/Pesapal merchant API credentials & webhooks are connected server-side."
        )
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Revenue Summary (Sandbox)", style = MaterialTheme.typography.titleMedium)
                Text("Confirmed: TSh $confirmedTotal • Pending Verification: $pendingCount • Records: ${payments.size}", style = MaterialTheme.typography.bodySmall)
            }
        }
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Subscription & App Version", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Premium Price (TSh)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = daysText, onValueChange = { daysText = it }, label = { Text("Duration (Days)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = versionText, onValueChange = { versionText = it }, label = { Text("Current App Version") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = releaseNotes, onValueChange = { releaseNotes = it }, label = { Text("Release Notes") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onSavePricing(priceText.toLongOrNull() ?: 3000L, daysText.toLongOrNull() ?: 30L, versionText, releaseNotes)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Subscription Config") }
            }
        }
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Payout Account Allocation (Must = 100%)", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = primaryLabel, onValueChange = { primaryLabel = it }, label = { Text("Primary Account Label") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = secondaryLabel, onValueChange = { secondaryLabel = it }, label = { Text("Secondary Account Label") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = primaryPct, onValueChange = { primaryPct = it }, label = { Text("Primary %") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = secondaryPct, onValueChange = { secondaryPct = it }, label = { Text("Secondary %") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Total: $splitSum%", color = if (splitSum == 100L) EmeraldPrimary else StatusError, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { onSavePayout(primaryLabel, secondaryLabel, primaryPct.toLongOrNull() ?: 0L, secondaryPct.toLongOrNull() ?: 0L) },
                    enabled = splitSum == 100L,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Allocation (Audit Logged)") }
            }
        }
    }
}

@Composable
fun OwnerInnovationLabPanel(
    currentVersion: String,
    ideas: List<ImprovementIdea>,
    planState: AiStreamState,
    onRunPlan: (instruction: String, version: String) -> Unit,
    onUpdateStatus: (ImprovementIdea, String) -> Unit
) {
    var unlocked by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var targetVersion by remember { mutableStateOf("1.1.0") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!unlocked) {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = EmeraldPrimary)
                        Text("Innovation & Improvement Lab (Owner Only)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Protected workspace. Nothing is ever pushed to users without Owner review, test plan validation, and rollback documentation. Confirm session to continue.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = { unlocked = true }, modifier = Modifier.fillMaxWidth().testTag("unlock_lab_btn")) {
                        Text("Confirm Verified Owner Access")
                    }
                }
            }
        } else {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Propose Improvement (Current: v$currentVersion)", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Plain-language instruction (e.g. Ongeza kipengele kipya cha sauti)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = targetVersion, onValueChange = { targetVersion = it }, label = { Text("Target Version") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onRunPlan(prompt, targetVersion)
                            prompt = ""
                        },
                        enabled = prompt.trim().length >= 4 && planState !is AiStreamState.Loading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Generate Controlled AI Plan")
                    }
                    when (planState) {
                        is AiStreamState.Loading -> CircularProgressIndicator()
                        is AiStreamState.Streaming -> Text(planState.text, style = MaterialTheme.typography.bodySmall)
                        is AiStreamState.Success -> Text(planState.text, style = MaterialTheme.typography.bodySmall)
                        is AiStreamState.Error -> ErrorBanner(planState.message)
                        else -> Unit
                    }
                }
            }
            ideas.forEach { idea ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            StatusPill("v${idea.targetVersion}")
                            StatusPill(idea.status)
                        }
                        Text(idea.prompt, style = MaterialTheme.typography.titleSmall)
                        if (idea.aiPlanSummary.isNotBlank()) {
                            Text(idea.aiPlanSummary.take(400), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onUpdateStatus(idea, "APPROVED") }) { Text("Approve") }
                            Button(onClick = { onUpdateStatus(idea, "RELEASED") }) { Text("Release Update") }
                            OutlinedButton(onClick = { onUpdateStatus(idea, "ROLLED_BACK") }) { Text("Rollback") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerOpsPanel(
    lang: AppLanguage,
    feedback: List<FeedbackItem>,
    auditLogs: List<AuditLogEntry>,
    onReplyFeedback: (FeedbackItem, String, String) -> Unit,
    onPublishAnnouncement: (title: String, summary: String, cat: String, src: String, url: String, aud: String) -> Unit
) {
    var annTitle by remember { mutableStateOf("") }
    var annSummary by remember { mutableStateOf("") }
    var annSource by remember { mutableStateOf("EduServe Editorial") }
    var annUrl by remember { mutableStateOf("") }
    var annCat by remember { mutableStateOf("EDUCATION_NEWS") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Publish Announcement / Official Exam Info", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = annCat == "EDUCATION_NEWS", onClick = { annCat = "EDUCATION_NEWS" }, label = { Text("News") })
                    FilterChip(selected = annCat == "OFFICIAL_RESULT_LINK", onClick = { annCat = "OFFICIAL_RESULT_LINK" }, label = { Text("Official Link") })
                }
                OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = annSummary, onValueChange = { annSummary = it }, label = { Text("Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = annSource, onValueChange = { annSource = it }, label = { Text("Source Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = annUrl, onValueChange = { annUrl = it }, label = { Text("Official URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onPublishAnnouncement(annTitle, annSummary, annCat, annSource, annUrl, "ALL")
                        annTitle = ""; annSummary = ""; annUrl = ""
                    },
                    enabled = annTitle.isNotBlank() && annSummary.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Publish Announcement") }
            }
        }

        Text("Feedback Triage (${feedback.size})", style = MaterialTheme.typography.titleMedium)
        feedback.take(10).forEach { f ->
            var reply by remember(f.id) { mutableStateOf(f.ownerReply) }
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(f.subject, style = MaterialTheme.typography.titleSmall)
                        StatusPill(f.status)
                    }
                    Text(f.message, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Owner Reply") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onReplyFeedback(f, "INVESTIGATING", reply) }) { Text("Investigate") }
                        Button(onClick = { onReplyFeedback(f, "RESOLVED", reply) }) { Text("Resolve & Notify") }
                    }
                }
            }
        }

        Text("Recent Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleMedium)
        auditLogs.take(8).forEach { log ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(log.action, style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                    Text(log.detail, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

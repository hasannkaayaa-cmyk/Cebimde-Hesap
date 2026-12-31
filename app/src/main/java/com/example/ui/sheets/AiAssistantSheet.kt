package com.example.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.AiAnomalyFinding
import com.example.data.AiAppAuditSummary
import com.example.model.AppLanguage
import com.example.model.ChatMessage
import com.example.ui.components.AppHaptics
import com.example.ui.components.PullDownSheetContainer
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.InfoBlue
import com.example.ui.viewmodel.FinanceViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantSheet(
    viewModel: FinanceViewModel,
    messages: List<ChatMessage>,
    streamingReply: String?,
    isBusy: Boolean,
    anomalyFinding: AiAnomalyFinding?,
    auditSummary: AiAppAuditSummary? = null,
    isFromCache: Boolean = false,
    preferOfflineScan: Boolean = false,
    lastScanEngineLabel: String? = null,
    expandOrigin: Offset = Offset(0.86f, 0.78f),
    onJumpToTransaction: (String) -> Unit,
    onOpenBugNotes: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isEn = lang == AppLanguage.EN
    val strings = stringsFor(lang)
    val view = LocalView.current
    var inputText by remember { mutableStateOf("") }

    val aiViolet = Color(0xFF7C3AED)
    PullDownSheetContainer(
        title = if (isEn) "AI Financial Assistant" else "Yapay Zekâ Finans Asistanı",
        expandOrigin = expandOrigin,
        accentColor = aiViolet,
        onDismiss = onDismiss
    ) { requestDismiss ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEn) "Saved history • ${messages.size - 1} messages" else "Kayıtlı geçmiş • ${messages.size - 1} mesaj",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = { viewModel.clearAiChatHistory() },
                        modifier = Modifier.testTag("ai_clear_chat_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = if (isEn) "Clear chat history" else "Sohbet geçmişini temizle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isFromCache) {
                    item(key = "ai_cache_hint") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = InfoBlue.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, InfoBlue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_cache_indicator")
                        ) {
                            Text(
                                text = if (isEn) {
                                    "Served from cache — zero quota used • Smart rate protection active"
                                } else {
                                    "Önbellekten yanıtlandı — kota harcanmadı • Akıllı hız koruması aktif"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InfoBlue,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Anomaly Notification Card with Edit and Correct buttons
                anomalyFinding?.let { finding ->
                    item(key = "ai_anomaly_card") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = aiViolet.copy(alpha = 0.14f)),
                            border = BorderStroke(1.2.dp, aiViolet.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = aiViolet)
                                    Text(
                                        if (isEn) "Suspicious / Misentered Record Alert" else "Şüpheli / Yanlış İşlenmiş Kayıt Önerisi",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                if (finding.summaryLine.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = finding.summaryLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text("${finding.title}: ${finding.reason}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        onJumpToTransaction(finding.transactionId)
                                        viewModel.markAnomalyAsValid(
                                            transactionId = finding.transactionId,
                                            silent = true,
                                            explicitFinding = finding
                                        )
                                        requestDismiss()
                                    }) {
                                        Text(if (isEn) "Detail" else "Detay")
                                    }
                                    OutlinedButton(onClick = {
                                        viewModel.markAnomalyAsValid(
                                            transactionId = finding.transactionId,
                                            explicitFinding = finding
                                        )
                                    }) {
                                        Text(strings.correctButton)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "ai_scan_mode_selector") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = !preferOfflineScan,
                                onClick = {
                                    AppHaptics.tick(view)
                                    viewModel.setPreferOfflineScan(false)
                                },
                                label = {
                                    Text(
                                        text = if (isEn) "Auto (Online + Offline)" else "Otomatik (Online + Offline)",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("ai_mode_auto_chip")
                            )
                            FilterChip(
                                selected = preferOfflineScan,
                                onClick = {
                                    AppHaptics.tick(view)
                                    viewModel.setPreferOfflineScan(true)
                                },
                                label = {
                                    Text(
                                        text = if (isEn) "Offline (Unlimited)" else "Çevrimdışı (Limitsiz)",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("ai_mode_offline_chip")
                            )
                        }
                        if (!lastScanEngineLabel.isNullOrBlank()) {
                            val isLocal = lastScanEngineLabel.contains("Yerel", ignoreCase = true)
                            val badgeColor = if (isLocal) Color(0xFF0F766E) else aiViolet
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeColor.copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_scan_engine_badge")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        if (isLocal) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Last scan: $lastScanEngineLabel • No daily limit"
                                        } else {
                                            "Son tarama: $lastScanEngineLabel • Günlük limit yok"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeColor
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "ai_action_buttons") {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                AppHaptics.tap(view)
                                viewModel.runAiAnomalyScan()
                            },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("ai_scan_data_button")
                        ) {
                            Icon(Icons.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(if (isEn) "Scan Data & Find Errors" else "Verileri Tara & Hata Bul")
                        }
                        OutlinedButton(
                            onClick = {
                                AppHaptics.tap(view)
                                viewModel.runAiAppImprovementAudit()
                            },
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, aiViolet.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("ai_app_audit_button")
                        ) {
                            Icon(
                                Icons.Rounded.TipsAndUpdates,
                                contentDescription = null,
                                tint = aiViolet,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(if (isEn) "Audit Design & Features" else "Tasarım / Özellik İncele")
                        }
                    }
                }

                auditSummary?.let { summary ->
                    item(key = "ai_audit_summary") {
                        val accent = if (summary.addedBugs > 0) Color(0xFFEA580C) else InfoBlue
                        Card(
                            colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_audit_summary_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        if (summary.addedBugs > 0) Icons.Rounded.BugReport else Icons.Rounded.TipsAndUpdates,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isEn) {
                                            "Saved: ${summary.addedIdeas} idea(s), ${summary.addedBugs} bug(s)"
                                        } else {
                                            "Kaydedildi: ${summary.addedIdeas} öneri • ${summary.addedBugs} hata (bildirim gönderildi)"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent
                                    )
                                }
                                summary.highlights.take(3).forEach { line ->
                                    Text(
                                        text = "• $line",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            AppHaptics.tick(view)
                                            requestDismiss()
                                            onOpenBugNotes()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                                        modifier = Modifier.testTag("ai_audit_open_bug_notes_button")
                                    ) {
                                        Text(if (isEn) "Open Bugs & Ideas" else "Hata & Öneri'yi Aç")
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "ai_quick_prompts") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val quickPrompts = if (isEn) {
                            listOf(
                                "Analyze my budget",
                                "Give debt payoff advice",
                                "Savings ideas",
                                "Evaluate my VAT burden"
                            )
                        } else {
                            listOf(
                                "Bütçemi analiz et",
                                "Borç kapatma önerisi ver",
                                "Tasarruf fikirleri",
                                "KDV yükümü değerlendir"
                            )
                        }
                        quickPrompts.forEach { prompt ->
                            AssistChip(
                                onClick = { viewModel.sendAiChatMessage(prompt) },
                                label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            Text(
                                text = msg.text,
                                color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                if (streamingReply != null) {
                    item(key = "ai_streaming_reply") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            Text(
                                text = streamingReply.ifBlank { if (isEn) "Thinking..." else "Düşünüyor..." },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(if (isEn) "Ask about your finances..." else "Finansal durumunuz hakkında sorun...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_chat_input")
                )
                IconButton(
                    enabled = !isBusy && inputText.isNotBlank(),
                    onClick = {
                        viewModel.sendAiChatMessage(inputText)
                        inputText = ""
                    },
                    modifier = Modifier.testTag("ai_chat_send")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = if (isEn) "Send" else "Gönder"
                        )
                    }
                }
            }
        }
    }
}

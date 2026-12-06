package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.db.AiConversationEntity
import com.example.data.membership.AiCapacityConfig
import com.example.domain.ai.KaplanAiDisciplineDetector
import com.example.domain.ai.VerifiedEngineCalculationBundle
import com.example.domain.platform.EngineeringDiscipline
import com.example.domain.platform.PlatformModuleRegistry
import com.example.ui.components.KaplanMetallicCard
import com.example.ui.components.LocalKaplanLayoutInfo
import com.example.ui.theme.KaplanAnthracite
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiWorkspaceHeaderBar(
    isOnline: Boolean,
    activeProjectTitle: String,
    conversationCount: Int,
    onNewChat: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
    aiServiceEnabled: Boolean = true,
    onOpenCapacityInfo: () -> Unit = {}
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0B0E))
            .padding(horizontal = layoutInfo.horizontalPadding, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        FlowRow(
            modifier = Modifier
                .widthIn(max = layoutInfo.singleColumnMaxWidth)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isOnline) KaplanSuccessGreen.copy(alpha = 0.14f) else KaplanWarningAmber.copy(alpha = 0.16f),
                border = BorderStroke(
                    0.8.dp,
                    if (isOnline) KaplanSuccessGreen.copy(alpha = 0.55f) else KaplanWarningAmber.copy(alpha = 0.55f)
                ),
                modifier = Modifier.testTag("ai_connectivity_badge")
            ) {
                Text(
                    text = if (isOnline) "Çevrimiçi AI" else "Çevrimdışı (Motor Hazır)",
                    color = if (isOnline) KaplanSuccessGreen else KaplanWarningAmber,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (aiServiceEnabled) KaplanOrangePrimary.copy(alpha = 0.14f) else KaplanWarningAmber.copy(alpha = 0.18f),
                border = BorderStroke(
                    0.8.dp,
                    if (aiServiceEnabled) KaplanOrangePrimary.copy(alpha = 0.55f) else KaplanWarningAmber.copy(alpha = 0.7f)
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenCapacityInfo)
                    .testTag("btn_ai_capacity_info")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Servis kapasitesi ve güvenlik bilgisi",
                        tint = if (aiServiceEnabled) KaplanOrangePrimary else KaplanWarningAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (aiServiceEnabled) "Ücretsiz • Kapasite" else "Servis Bakımda",
                        color = if (aiServiceEnabled) KaplanOrangePrimary else KaplanWarningAmber,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = KaplanDarkSurface,
                border = BorderStroke(0.8.dp, KaplanBorderGray)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = KaplanOrangePrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = activeProjectTitle,
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            OutlinedButton(
                onClick = onNewChat,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = KaplanOrangePrimary),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_ai_new_chat")
            ) {
                Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Yeni Sohbet", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onOpenHistory,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                border = BorderStroke(1.dp, KaplanBorderGray),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_ai_history")
            ) {
                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Geçmiş ($conversationCount)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun AiDisciplineSelectorBar(
    selectedDiscipline: EngineeringDiscipline,
    isAutoMode: Boolean,
    detectedReason: String?,
    onSelectAuto: () -> Unit,
    onSelectDiscipline: (EngineeringDiscipline) -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutInfo = LocalKaplanLayoutInfo.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0B0E)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyRow(
            modifier = Modifier
                .widthIn(max = layoutInfo.singleColumnMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = layoutInfo.horizontalPadding, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item(key = "auto_mode") {
                val bg = if (isAutoMode) KaplanOrangePrimary else Color(0xFF111317)
                val border = if (isAutoMode) Color(0xFFFFD54F) else Color(0xFF2D3139)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSelectAuto)
                        .testTag("chip_ai_discipline_auto")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = if (isAutoMode) Color(0xFF060709) else KaplanOrangePrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isAutoMode) "Oto (${shortDisciplineLabel(selectedDiscipline)})" else "Oto Algıla",
                            color = if (isAutoMode) Color(0xFF060709) else Color(0xFFD4D8DF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            items(KaplanAiDisciplineDetector.supportedEngineeringDisciplines, key = { it.id }) { disc ->
                val isSelected = selectedDiscipline == disc
                val bg = when {
                    isSelected && !isAutoMode -> KaplanOrangePrimary
                    isSelected && isAutoMode -> Color(0xFF1D2028)
                    else -> Color(0xFF111317)
                }
                val border = if (isSelected) KaplanOrangePrimary else Color(0xFF2D3139)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = bg,
                    border = BorderStroke(1.dp, border),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectDiscipline(disc) }
                        .testTag("chip_ai_discipline_${disc.id}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shortDisciplineLabel(disc),
                            color = if (isSelected && !isAutoMode) Color(0xFF060709) else if (isSelected) Color.White else KaplanMetallicGray,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (!detectedReason.isNullOrBlank()) {
            Text(
                text = detectedReason,
                color = Color(0xFFD4D8DF),
                fontSize = 10.5.sp,
                modifier = Modifier
                    .widthIn(max = layoutInfo.singleColumnMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = layoutInfo.horizontalPadding)
                    .padding(bottom = 4.dp)
                    .testTag("ai_detected_discipline_label")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerifiedEngineCalculationCard(
    bundle: VerifiedEngineCalculationBundle,
    isSavedToHistory: Boolean,
    isSavedToFavorites: Boolean,
    onOpenModule: () -> Unit,
    onSaveHistory: () -> Unit,
    onSaveFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    KaplanMetallicCard(
        accentColor = KaplanSuccessGreen,
        cornerRadius = 14.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    tint = KaplanSuccessGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "DOĞRULANMIŞ HESAPLAMA MOTORU • ${bundle.moduleTitleTr}",
                    color = KaplanSuccessGreen,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    modifier = Modifier.testTag("result_origin_verified_badge")
                )
            }

            Text(
                text = "Özet Sonuç: ${bundle.primarySummaryTr}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp
            )

            if (bundle.inputs.isNotEmpty()) {
                Text(
                    text = "Girdiler: ${bundle.inputs.joinToString(" | ") { "${it.first}: ${it.second}" }}",
                    color = KaplanMetallicGray,
                    fontSize = 11.sp
                )
            }

            if (bundle.formulasUsed.isNotEmpty()) {
                Text(
                    text = "Formüller: ${bundle.formulasUsed.joinToString(" ; ")}",
                    color = Color(0xFFD4D8DF),
                    fontSize = 11.sp
                )
            }

            if (bundle.results.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    bundle.results.forEach { (k, v) ->
                        Text(
                            text = "• $k: $v",
                            color = Color(0xFFE5E7EB),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (bundle.calculationSteps.isNotEmpty()) {
                Text(
                    text = "İşlem Adımları:\n${bundle.calculationSteps.take(4).joinToString("\n")}",
                    color = Color(0xFFD4D8DF),
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp
                )
            }

            if (bundle.standardsUsed.isNotEmpty()) {
                Text(
                    text = "Standartlar: ${bundle.standardsUsed.joinToString(", ")}",
                    color = KaplanOrangePrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (bundle.assumptions.isNotEmpty()) {
                Text(
                    text = "Varsayımlar: ${bundle.assumptions.joinToString("; ")}",
                    color = KaplanWarningAmber,
                    fontSize = 10.5.sp
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenModule,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, KaplanOrangePrimary.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KaplanOrangePrimary),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_engine_open_module")
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Modüle Git", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onSaveHistory,
                    enabled = !isSavedToHistory,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, if (isSavedToHistory) KaplanSuccessGreen else KaplanBorderGray),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isSavedToHistory) KaplanSuccessGreen else Color.White
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_engine_save_history")
                ) {
                    Icon(
                        imageVector = if (isSavedToHistory) Icons.Default.CheckCircle else Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (isSavedToHistory) "Geçmişe Kaydedildi" else "Geçmişe Kaydet",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onSaveFavorite,
                    enabled = !isSavedToFavorites,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, if (isSavedToFavorites) KaplanSuccessGreen else KaplanBorderGray),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isSavedToFavorites) KaplanSuccessGreen else Color.White
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("btn_engine_save_favorite")
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (isSavedToFavorites) "Favoride" else "Favorilere Ekle",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMessageExportActionsRow(
    isSavedToNotes: Boolean,
    onExportToNotes: () -> Unit,
    onExportToPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TextButton(
            onClick = onExportToNotes,
            colors = ButtonDefaults.textButtonColors(
                contentColor = if (isSavedToNotes) KaplanSuccessGreen else KaplanOrangePrimary
            ),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_ai_export_note")
        ) {
            Icon(Icons.Default.NoteAdd, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                if (isSavedToNotes) "Not Defterim'e Aktarıldı" else "Not Defterim'e Aktar",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        TextButton(
            onClick = onExportToPdf,
            colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("btn_ai_export_pdf")
        ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("PDF Raporu", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun AiConversationHistoryDialog(
    conversations: List<AiConversationEntity>,
    activeConversationUuid: String?,
    currentProjectTitle: String,
    onDismiss: () -> Unit,
    onCreateProjectChat: (projectTitle: String) -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onRenameConversation: (conversationUuid: String, newTitle: String, newProjectTitle: String) -> Unit = { _, _, _ -> }
) {
    var newProjectInput by remember { mutableStateOf(currentProjectTitle) }
    var renamingTarget by remember { mutableStateOf<AiConversationEntity?>(null) }
    var renameTitleInput by remember { mutableStateOf("") }
    var renameProjectInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = {
            if (renamingTarget != null) renamingTarget = null else onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = KaplanDarkSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .padding(16.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .testTag("ai_history_dialog"),
        confirmButton = {},
        text = {
            val activeRenameTarget = renamingTarget
            if (activeRenameTarget != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_rename_chat_dialog"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sohbeti Yeniden Adlandır",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { renamingTarget = null },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Geri", tint = KaplanMetallicGray)
                        }
                    }
                    OutlinedTextField(
                        value = renameTitleInput,
                        onValueChange = { renameTitleInput = it },
                        label = { Text("Sohbet Başlığı", fontSize = 11.5.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KaplanOrangePrimary,
                            unfocusedBorderColor = KaplanBorderGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rename_chat_title")
                    )
                    OutlinedTextField(
                        value = renameProjectInput,
                        onValueChange = { renameProjectInput = it },
                        label = { Text("Proje Adı", fontSize = 11.5.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KaplanOrangePrimary,
                            unfocusedBorderColor = KaplanBorderGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rename_project_title")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { renamingTarget = null },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_cancel_rename_chat")
                        ) {
                            Text("İptal", color = KaplanMetallicGray)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onRenameConversation(
                                    activeRenameTarget.conversationUuid,
                                    renameTitleInput,
                                    renameProjectInput
                                )
                                renamingTarget = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary, contentColor = Color(0xFF060709)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_confirm_rename_chat")
                        ) {
                            Text("Kaydet", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Proje & Sohbet Geçmişi",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Kapat", tint = KaplanMetallicGray)
                        }
                    }

                    Text(
                        text = "Sohbet geçmişi aktif kullanıcı oturumunuza özel saklanır ve projelere göre ayrılır.",
                        color = KaplanMetallicGray,
                        fontSize = 11.5.sp
                    )

                    OutlinedTextField(
                        value = newProjectInput,
                        onValueChange = { newProjectInput = it },
                        label = { Text("Proje Adı", fontSize = 11.5.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KaplanOrangePrimary,
                            unfocusedBorderColor = KaplanBorderGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_new_project_title")
                    )

                    Button(
                        onClick = {
                            onCreateProjectChat(newProjectInput)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary, contentColor = Color(0xFF060709)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_create_project_chat")
                    ) {
                        Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bu Proje İçin Yeni Sohbet Başlat", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    HorizontalDivider(color = KaplanBorderGray)

                    if (conversations.isEmpty()) {
                        Text(
                            text = "Henüz kayıtlı AI sohbet geçmişi yok. İlk sorunuzla otomatik proje sohbeti oluşturulur.",
                            color = KaplanMetallicGray,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            conversations.forEach { conv ->
                                val isActive = conv.conversationUuid == activeConversationUuid
                                val discTitle = PlatformModuleRegistry.findDisciplineById(conv.disciplineId)?.titleTr
                                    ?: "Genel Mühendislik"
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isActive) Color(0xFF1D2028) else Color(0xFF17191F)
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActive) KaplanOrangePrimary else KaplanBorderGray
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectConversation(conv.conversationUuid)
                                            onDismiss()
                                        }
                                        .testTag("ai_history_item_${conv.conversationUuid}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = conv.title,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                            Text(
                                                text = "Proje: ${conv.projectTitle} • $discTitle",
                                                color = KaplanOrangePrimary,
                                                fontSize = 10.5.sp
                                            )
                                            Text(
                                                text = formatAiDate(conv.updatedAt),
                                                color = KaplanMetallicGray,
                                                fontSize = 10.sp
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                renamingTarget = conv
                                                renameTitleInput = conv.title
                                                renameProjectInput = conv.projectTitle
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("btn_rename_chat_${conv.conversationUuid}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Sohbeti Yeniden Adlandır",
                                                tint = Color(0xFFD4D8DF)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteConversation(conv.conversationUuid) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("btn_delete_chat_${conv.conversationUuid}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Sohbeti Sil",
                                                tint = KaplanErrorRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun AiServiceCapacityDialog(
    aiCapacityConfig: AiCapacityConfig,
    isOnline: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = KaplanDarkSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .padding(16.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .testTag("ai_capacity_dialog"),
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = KaplanOrangePrimary, contentColor = Color(0xFF060709)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("btn_close_ai_capacity_dialog")
            ) {
                Text("Anlaşıldı", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = KaplanOrangePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "KAPLAN AI Kapasite & Güvenlik",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Kapat", tint = KaplanMetallicGray)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(KaplanAnthracite)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "• Erişim Modeli: Tüm mühendislik ve KAPLAN AI özellikleri her kullanıcıya ÜCRETSİZ açıktır (abonelik / PRO kilidi yoktur).",
                        color = KaplanSuccessGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    val activeProviderText = when {
                        com.example.domain.ai.provider.AiSecretsConfig.isGeminiKeyConfigured ->
                            "Google Gemini API (Özel Anahtar: ${com.example.domain.ai.provider.AiSecretsConfig.maskApiKey(com.example.domain.ai.provider.AiSecretsConfig.getGeminiApiKey())})"
                        com.example.domain.ai.provider.AiSecretsConfig.isGroqKeyConfigured ->
                            "Groq Cloud API (Özel Anahtar: ${com.example.domain.ai.provider.AiSecretsConfig.maskApiKey(com.example.domain.ai.provider.AiSecretsConfig.getGroqApiKey())})"
                        else ->
                            "${aiCapacityConfig.providerName} (gemini-3.8-flash) • Firebase AI Logic"
                    }
                    Text(
                        text = "• Sağlayıcı & Model: $activeProviderText",
                        color = Color.White,
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = "• Güvenlik: Secrets Gradle Plugin + BuildConfig ortam değişkeni güvenliği aktiftir; APK kaynak kodunda sabit anahtar bulunmaz.",
                        color = Color(0xFFD4D8DF),
                        fontSize = 11.5.sp
                    )
                    Text(
                        text = "• Bağlantı Durumu: ${if (isOnline) "Çevrimiçi" else "Çevrimdışı (yerel hesaplama motorları aktif)"} • Servis: ${if (aiCapacityConfig.aiServiceEnabled) "Aktif" else "Bakım / Geçici Kapalı"}",
                        color = if (aiCapacityConfig.aiServiceEnabled) Color(0xFFD4D8DF) else KaplanWarningAmber,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = "Kullanım Sınırları ve Kapasite Şeffaflığı:",
                    color = KaplanOrangePrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• ${aiCapacityConfig.dailySoftLimitInfo}\n" +
                        "• ${aiCapacityConfig.monthlyCapacityNote}\n" +
                        "• Durum Notu: ${aiCapacityConfig.providerStatusNote}\n" +
                        "• Medya/Belge Sınırları: Görsel analizde oturum başına en fazla 4 fotoğraf; teknik belgede PDF/PNG/JPG en fazla 20 MB ve tek seferde 8 sayfa.",
                    color = Color(0xFFE5E7EB),
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )

            }
        }
    )
}

fun shortDisciplineLabel(discipline: EngineeringDiscipline): String = when (discipline) {
    EngineeringDiscipline.MECHANICAL -> "Makine"
    EngineeringDiscipline.ELECTRICAL_ELECTRONICS -> "Elektrik"
    EngineeringDiscipline.HYDRAULIC_PNEUMATIC -> "Hidrolik/Pnömatik"
    EngineeringDiscipline.AUTOMATION_CONTROL -> "Otomasyon"
    EngineeringDiscipline.MANUFACTURING_PRODUCTION -> "İmalat/CNC"
    EngineeringDiscipline.MAINTENANCE_RELIABILITY -> "Bakım/Güvenilirlik"
    EngineeringDiscipline.CIVIL_STRUCTURAL -> "İnşaat/Yapı"
    EngineeringDiscipline.SHARED_ENGINEERING_TOOLS -> "Ortak Araçlar"
    EngineeringDiscipline.KAPLAN_AI -> "KAPLAN AI"
}

private fun formatAiDate(epochMs: Long): String {
    return runCatching {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date(epochMs))
    }.getOrDefault("")
}

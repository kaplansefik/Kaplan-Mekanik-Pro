package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.NoteCategories
import com.example.ui.components.kaplanOutlinedFieldColors
import com.example.ui.theme.KaplanBorderGray
import com.example.ui.theme.KaplanDarkSurface
import com.example.ui.theme.KaplanErrorRed
import com.example.ui.theme.KaplanMetallicGray
import com.example.ui.theme.KaplanMetallicSilver
import com.example.ui.theme.KaplanOrangePrimary
import com.example.ui.theme.KaplanSuccessGreen
import com.example.ui.theme.KaplanWarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditorPane(
    editor: NoteEditorState,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onTogglePin: () -> Unit,
    onCopyText: () -> Unit,
    onDuplicateNote: () -> Unit,
    onShareText: () -> Unit,
    onExportPdf: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val dateTimeFormatter = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .imePadding()
    ) {
        // Persistent Action Toolbar (stays accessible even when soft keyboard is open)
        Surface(
            color = Color(0xD90D0F13),
            border = BorderStroke(1.dp, KaplanBorderGray),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AutoSaveBadge(
                        status = editor.saveStatus,
                        updatedAt = editor.updatedAt,
                        formatter = dateTimeFormatter,
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = onSaveClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KaplanOrangePrimary,
                            contentColor = Color(0xFF060709)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_save_note")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kaydet", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EditorActionChip(
                        icon = if (editor.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                        label = if (editor.isPinned) "Sabitlendi" else "Sabitle",
                        accentColor = if (editor.isPinned) KaplanOrangePrimary else KaplanMetallicGray,
                        onClick = onTogglePin,
                        testTag = "btn_pin_note"
                    )
                    EditorActionChip(
                        icon = Icons.Default.ContentCopy,
                        label = "Metni Kopyala",
                        accentColor = KaplanMetallicSilver,
                        onClick = onCopyText,
                        testTag = "btn_copy_note_text"
                    )
                    EditorActionChip(
                        icon = Icons.Default.FileCopy,
                        label = "Çoğalt",
                        accentColor = KaplanMetallicSilver,
                        onClick = onDuplicateNote,
                        testTag = "btn_duplicate_note"
                    )
                    EditorActionChip(
                        icon = Icons.Default.Share,
                        label = "Paylaş",
                        accentColor = KaplanSuccessGreen,
                        onClick = onShareText,
                        testTag = "btn_share_note"
                    )
                    EditorActionChip(
                        icon = Icons.Default.PictureAsPdf,
                        label = "PDF",
                        accentColor = KaplanWarningAmber,
                        onClick = onExportPdf,
                        testTag = "btn_export_note_pdf"
                    )
                    EditorActionChip(
                        icon = Icons.Default.Delete,
                        label = "Sil",
                        accentColor = KaplanErrorRed,
                        onClick = onRequestDelete,
                        testTag = "btn_delete_note"
                    )
                }
            }
        }

        // Scrollable Wide Writing Canvas & Metadata
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Timestamps Card
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(KaplanDarkSurface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Oluşturma: ${dateTimeFormatter.format(Date(editor.createdAt))}",
                    color = KaplanMetallicGray,
                    fontSize = 11.sp
                )
                Text(
                    text = "Son Düzenleme: ${dateTimeFormatter.format(Date(editor.updatedAt))}",
                    color = KaplanOrangePrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Title Field
            OutlinedTextField(
                value = editor.title,
                onValueChange = onTitleChange,
                label = { Text("Not Başlığı", fontSize = 12.sp) },
                placeholder = {
                    Text(
                        text = "Örn: Pompa-2 Rulman Değişim Notları",
                        color = Color(0xFF7D8594)
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_note_title")
            )

            // Category Selection Strip
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Kategori",
                    color = KaplanMetallicGray,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NoteCategories.entries.forEach { cat ->
                        val selected = editor.category.equals(cat, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { onCategoryChange(cat) },
                            label = {
                                Text(
                                    text = cat,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = KaplanDarkSurface,
                                labelColor = Color.White,
                                selectedContainerColor = KaplanOrangePrimary,
                                selectedLabelColor = Color(0xFF060709)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = KaplanBorderGray,
                                selectedBorderColor = KaplanOrangePrimary
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        )
                    }
                }
            }

            // Tags Input
            OutlinedTextField(
                value = editor.tagsCsv,
                onValueChange = onTagsChange,
                label = { Text("Etiketler (virgülle ayırın)", fontSize = 12.sp) },
                placeholder = {
                    Text(
                        text = "Örn: skf-6205, bakım, acil, hat-3",
                        color = Color(0xFF7D8594),
                        fontSize = 12.5.sp
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_note_tags")
            )

            // Wide Free-Text Engineering Note Area
            OutlinedTextField(
                value = editor.content,
                onValueChange = onContentChange,
                label = { Text("Mühendislik Notu / Teknik Açıklama", fontSize = 12.sp) },
                placeholder = {
                    Text(
                        text = "Ölçüleri, toleransları, arıza gözlemlerini veya bakım adımlarını buraya yazın... Yazarken otomatik kaydedilir.",
                        color = Color(0xFF7D8594),
                        fontSize = 13.5.sp
                    )
                },
                singleLine = false,
                minLines = 10,
                shape = RoundedCornerShape(14.dp),
                colors = kaplanOutlinedFieldColors(focusColor = KaplanOrangePrimary),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = Color.White,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp)
                    .testTag("input_note_content")
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AutoSaveBadge(
    status: NoteSaveStatus,
    updatedAt: Long,
    formatter: SimpleDateFormat,
    modifier: Modifier = Modifier
) {
    val (label, dotColor) = when (status) {
        NoteSaveStatus.IDLE -> "Çevrimdışı Hazır" to KaplanMetallicGray
        NoteSaveStatus.SAVING -> "Otomatik kaydediliyor..." to KaplanWarningAmber
        NoteSaveStatus.SAVED -> "Kaydedildi • ${formatter.format(Date(updatedAt))}" to KaplanSuccessGreen
        NoteSaveStatus.ERROR -> "Kayıt hatası" to KaplanErrorRed
    }
    Row(
        modifier = modifier.padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = dotColor,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = dotColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2
        )
    }
}

@Composable
private fun EditorActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = KaplanDarkSurface,
        border = BorderStroke(1.dp, KaplanBorderGray),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2
            )
        }
    }
}

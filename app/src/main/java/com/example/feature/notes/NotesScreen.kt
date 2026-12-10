package com.example.feature.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.user.NoteEntity
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.ui.components.CircleIconButton
import com.example.ui.components.QuranCard
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun NotesScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenReader: (surahId: Int, ayah: Int, page: Int) -> Unit
) {
    val colors = LocalQuranColors.current
    val notes by container.userRepository.observeNotes().collectAsStateWithLifecycle(initialValue = emptyList())
    val surahs by container.quranRepository.observeAllSurahs().collectAsStateWithLifecycle(initialValue = emptyList())
    val surahMap = remember(surahs) { surahs.associateBy { it.id } }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var editingAyahText by remember { mutableStateOf("") }
    var editingAyahPage by remember { mutableStateOf(1) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(editingNote) {
        val n = editingNote
        if (n != null) {
            val ayah = container.quranRepository.getAyah(n.ayahGlobalIndex)
            editingAyahText = ayah?.textUthmani ?: ""
            editingAyahPage = ayah?.page ?: surahMap[n.surahId]?.startPage ?: 1
        } else {
            editingAyahText = ""
            editingAyahPage = 1
        }
    }

    if (editingNote != null) {
        val note = editingNote!!
        val surahName = surahMap[note.surahId]?.nameTransliteration ?: "Surah ${note.surahId}"
        var text by remember(note.id) { mutableStateOf(note.text) }

        BackHandler {
            if (showDeleteConfirm) {
                showDeleteConfirm = false
            } else {
                editingNote = null
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(appBackdropBrush())
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    StandardTopBar(
                        title = "$surahName ${note.surahId}:${note.ayahNumber}",
                        onBack = { editingNote = null },
                        trailing = {
                            CircleIconButton(
                                icon = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.testTag("note_delete_button")
                            )
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (editingAyahText.isNotBlank()) {
                        QuranCard(
                            onClick = { onOpenReader(note.surahId, note.ayahNumber, editingAyahPage) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val activeScript = LocalArabicScript.current
                                Text(
                                    text = ArabicDiacriticsHelper.formatForScript(editingAyahText, activeScript),
                                    style = QuranTypographyTokens.quranText(24, activeScript),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.open_in_reader),
                                        style = QuranTypographyTokens.Label,
                                        color = colors.primary
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (colors.isAtmospheric || colors.isClassic) colors.chip else neumorphicRecessedColor(colors))
                            .then(
                                if (colors.isAtmospheric || colors.isClassic) {
                                    Modifier
                                } else {
                                    Modifier.neumorphicInset(
                                        cornerRadius = 22.dp,
                                        isDark = colors.isDark,
                                        offset = 3.5.dp,
                                        blurRadius = 6.dp
                                    )
                                }
                            )
                    ) {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            placeholder = { Text(stringResource(R.string.note_hint), color = colors.textTertiary) },
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = { editingNote = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                        }
                        QuranPrimaryButton(
                            text = stringResource(R.string.action_save),
                            onClick = {
                                if (text.trim().isEmpty()) {
                                    showDeleteConfirm = true
                                } else {
                                    scope.launch {
                                        container.userRepository.saveNote(
                                            note.ayahGlobalIndex,
                                            note.surahId,
                                            note.ayahNumber,
                                            text
                                        )
                                        editingNote = null
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (showDeleteConfirm) {
            val popupColors = colors.asPopup()
            QuranOpaqueDialog(
                onDismissRequest = { showDeleteConfirm = false },
                extendedColors = popupColors,
                title = {
                    Text(
                        text = stringResource(R.string.note_delete_empty),
                        style = QuranTypographyTokens.SectionTitle,
                        color = popupColors.textPrimary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            container.userRepository.deleteNoteByAyah(note.ayahGlobalIndex)
                            showDeleteConfirm = false
                            editingNote = null
                        }
                    }) {
                        Text(stringResource(R.string.action_delete), color = popupColors.primary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text(stringResource(R.string.action_cancel), color = popupColors.textSecondary)
                    }
                }
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                StandardTopBar(
                    title = stringResource(R.string.notes_title),
                    onBack = onBack
                )
            },
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("notes_screen")
    ) { padding ->
        if (notes.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.notes_empty_title),
                    style = QuranTypographyTokens.SectionTitle,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.notes_empty_subtitle),
                    style = QuranTypographyTokens.Body,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val grouped = remember(notes) { notes.groupBy { it.surahId } }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(
                    horizontal = QuranDimens.ScreenHorizontalPadding,
                    vertical = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                grouped.forEach { (surahId, itemsForSurah) ->
                    val surahName = surahMap[surahId]?.nameTransliteration ?: "Surah $surahId"
                    item(key = "note_header_$surahId") {
                        Text(
                            text = surahName,
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary
                        )
                    }
                    items(itemsForSurah, key = { it.id }) { note ->
                        val dateStr = remember(note.updatedAt) {
                            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(note.updatedAt))
                        }
                        QuranCard(
                            onClick = { editingNote = note },
                            cornerRadius = 20.dp
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "$surahName ${note.surahId}:${note.ayahNumber}",
                                        style = QuranTypographyTokens.Label,
                                        color = colors.primary
                                    )
                                    Text(
                                        text = dateStr,
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textTertiary
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = note.text,
                                    style = QuranTypographyTokens.Body,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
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

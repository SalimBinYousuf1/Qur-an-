package com.example.feature.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import com.example.ui.components.QuranGlassCard
import com.example.ui.components.QuranPrimaryButton
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appleBackdropBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun NotesScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val notes by container.userRepository.observeNotes().collectAsStateWithLifecycle(initialValue = emptyList())
    val surahs by container.quranRepository.observeAllSurahs().collectAsStateWithLifecycle(initialValue = emptyList())
    val surahMap = remember(surahs) { surahs.associateBy { it.id } }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var editingAyahText by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(editingNote) {
        val n = editingNote
        editingAyahText = if (n != null) {
            container.quranRepository.getAyah(n.ayahGlobalIndex)?.textUthmani ?: ""
        } else ""
    }

    if (editingNote != null) {
        val note = editingNote!!
        val surahName = surahMap[note.surahId]?.nameTransliteration ?: "Surah ${note.surahId}"
        var text by remember(note.id) { mutableStateOf(note.text) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(appleBackdropBrush())
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    StandardTopBar(
                        title = "$surahName ${note.surahId}:${note.ayahNumber}",
                        onBack = { editingNote = null }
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
                        QuranGlassCard {
                            Text(
                                text = ArabicDiacriticsHelper.formatSilkDisplay(editingAyahText),
                                style = QuranTypographyTokens.quranText(24),
                                color = colors.textPrimary,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text(stringResource(R.string.note_hint), color = colors.textTertiary) },
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.divider,
                            focusedContainerColor = colors.surface.copy(alpha = 0.56f),
                            unfocusedContainerColor = colors.surface.copy(alpha = 0.40f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )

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
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                containerColor = colors.surface,
                titleContentColor = colors.textPrimary,
                textContentColor = colors.textSecondary,
                tonalElevation = 0.dp,
                title = {
                    Text(
                        text = stringResource(R.string.note_delete_empty),
                        style = QuranTypographyTokens.SectionTitle,
                        color = colors.textPrimary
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
                        Text(stringResource(R.string.action_delete), color = colors.primary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                    }
                }
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appleBackdropBrush())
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
                        QuranGlassCard(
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

package com.example.feature.bookmarks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.user.BookmarkEntity
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.ui.components.QuranCard
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.neumorphicInset
import com.example.ui.components.neumorphicRecessedColor
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun BookmarksScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenReader: (surahId: Int, ayah: Int, page: Int) -> Unit
) {
    val colors = LocalQuranColors.current
    val bookmarks by container.userRepository.observeBookmarks().collectAsStateWithLifecycle(initialValue = emptyList())
    val surahs by container.quranRepository.observeAllSurahs().collectAsStateWithLifecycle(initialValue = emptyList())
    val surahMap = remember(surahs) { surahs.associateBy { it.id } }
    val ayahTexts = remember { mutableStateMapOf<Int, String>() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val removedMsg = stringResource(R.string.bookmark_removed)
    val undoLabel = stringResource(R.string.action_undo)

    LaunchedEffect(bookmarks) {
        bookmarks.forEach { bm ->
            val g = bm.ayahGlobalIndex
            if (g != null && !ayahTexts.containsKey(g)) {
                container.quranRepository.getAyah(g)?.let { ayahTexts[g] = it.textUthmani }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { QuranSnackbarHost(snackbarHostState) },
            topBar = {
                StandardTopBar(
                    title = stringResource(R.string.bookmarks_title),
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("bookmarks_screen")
        ) { padding ->
            if (bookmarks.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.paper,
                        border = BorderStroke(1.dp, GoldAccent),
                        tonalElevation = 0.dp,
                        modifier = Modifier.size(92.dp)
                    ) {
                    Image(
                        painter = painterResource(R.drawable.img_quran_book_icon),
                        contentDescription = stringResource(R.string.bookmarks_empty_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.bookmarks_empty_title),
                    style = QuranTypographyTokens.SectionTitle,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.bookmarks_empty_subtitle),
                    style = QuranTypographyTokens.Body,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val grouped = remember(bookmarks) { bookmarks.groupBy { it.surahId } }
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
                    val surah = surahMap[surahId]
                    item(key = "header_$surahId") {
                        Text(
                            text = surah?.nameTransliteration ?: "Surah $surahId",
                            style = QuranTypographyTokens.Caption,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(itemsForSurah, key = { it.id }) { bm ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    scope.launch {
                                        container.userRepository.deleteBookmark(bm)
                                        val res = snackbarHostState.showSnackbar(
                                            message = removedMsg,
                                            actionLabel = undoLabel,
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            container.userRepository.restoreBookmark(bm)
                                        }
                                    }
                                    true
                                } else false
                            }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(QuranDimens.CardRadius))
                                        .background(if (colors.isDark) Color(0xFF3E1B18) else Color(0xFFFBE9E7))
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = ErrorRed
                                    )
                                }
                            }
                        ) {
                            BookmarkRowCard(
                                bookmark = bm,
                                surahName = surah?.nameTransliteration ?: "Surah ${bm.surahId}",
                                ayahText = bm.ayahGlobalIndex?.let { ayahTexts[it] },
                                onClick = {
                                    onOpenReader(bm.surahId, bm.ayahNumber ?: 1, bm.page)
                                }
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkRowCard(
    bookmark: BookmarkEntity,
    surahName: String,
    ayahText: String?,
    onClick: () -> Unit
) {
    val colors = LocalQuranColors.current
    val dateStr = remember(bookmark.createdAt) {
        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(bookmark.createdAt))
    }
    val refTitle = if (bookmark.ayahNumber != null) {
        "$surahName ${bookmark.surahId}:${bookmark.ayahNumber}"
    } else {
        "$surahName • Page ${bookmark.page}"
    }

    QuranCard(
        onClick = onClick,
        cornerRadius = 20.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (colors.isAtmospheric || colors.isClassic) colors.primarySoft else neumorphicRecessedColor(colors))
                    .then(
                        if (colors.isAtmospheric || colors.isClassic) {
                            Modifier
                        } else {
                            Modifier.neumorphicInset(
                                cornerRadius = 20.dp,
                                isDark = colors.isDark,
                                offset = 3.dp,
                                blurRadius = 5.dp
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = bookmark.surahId.toString(),
                    style = QuranTypographyTokens.Label,
                    color = colors.primary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = refTitle,
                    style = QuranTypographyTokens.Body,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!ayahText.isNullOrBlank()) {
                    val activeScript = LocalArabicScript.current
                    Text(
                        text = ArabicDiacriticsHelper.formatForScript(ayahText, activeScript),
                        style = QuranTypographyTokens.arabicListName(activeScript),
                        color = colors.textSecondary,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = dateStr,
                    style = QuranTypographyTokens.Caption,
                    color = colors.textTertiary
                )
            }
        }
    }
}

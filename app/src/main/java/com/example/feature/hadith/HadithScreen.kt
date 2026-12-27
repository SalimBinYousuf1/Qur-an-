package com.example.feature.hadith

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.hadith.HadithBook
import com.example.data.hadith.HadithBookDownloadStatus
import com.example.data.hadith.HadithEntry
import com.example.data.prefs.UserSettings
import com.example.domain.usecase.ArabicDiacriticsHelper
import com.example.domain.usecase.QuranSearchEngine
import com.example.ui.components.CardSection
import com.example.ui.components.CircleIconButton
import com.example.ui.components.LocalBottomChromePadding
import com.example.ui.components.QuranCard
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch

@Composable
fun HadithScreen(
    container: AppContainer,
    initialBookId: String? = null,
    initialHadithNumber: Int? = null
) {
    val colors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current
    val settings by container.preferences.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
    val bookStatuses by container.hadithRepository.bookStatuses.collectAsStateWithLifecycle()
    val books = remember { container.hadithRepository.getBooks() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val bottomChromePad = LocalBottomChromePadding.current

    var selectedBookId by remember(initialBookId) {
        mutableStateOf(initialBookId?.takeIf { id -> books.any { it.id == id } })
    }
    var highlightedHadithNumber by remember(initialBookId, initialHadithNumber) {
        mutableStateOf(initialHadithNumber?.takeIf { it > 0 })
    }
    var shelfSearchQuery by remember { mutableStateOf("") }
    var bookSearchQuery by remember { mutableStateOf("") }
    var selectedChapter by remember(selectedBookId) { mutableIntStateOf(-1) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var pendingShareData by remember { mutableStateOf<com.example.feature.share.ShareContentData?>(null) }

    val selectedBook = remember(selectedBookId, books) {
        books.firstOrNull { it.id == selectedBookId }
    }

    var bookEntries by remember { mutableStateOf<List<HadithEntry>>(emptyList()) }
    var globalSearchResults by remember { mutableStateOf<List<HadithEntry>>(emptyList()) }
    var isLoadingBook by remember { mutableStateOf(false) }

    val currentStatus = selectedBook?.let { bookStatuses[it.id] }
    LaunchedEffect(selectedBookId, currentStatus?.isDownloaded, currentStatus?.cachedCount) {
        val id = selectedBookId
        if (id != null) {
            isLoadingBook = true
            bookEntries = container.hadithRepository.getHadithsForBook(id)
            isLoadingBook = false
        } else {
            bookEntries = emptyList()
        }
    }

    LaunchedEffect(shelfSearchQuery, selectedBookId) {
        if (selectedBookId == null && shelfSearchQuery.isNotBlank()) {
            globalSearchResults = container.hadithRepository.searchHadiths(shelfSearchQuery)
        } else {
            globalSearchResults = emptyList()
        }
    }

    val chapterTabs by remember(bookEntries) {
        derivedStateOf {
            bookEntries
                .map { it.chapterNumber to it.chapterTitle }
                .distinctBy { it.first }
                .sortedBy { it.first }
        }
    }

    val filteredBookEntries by remember(bookEntries, bookSearchQuery, selectedChapter) {
        derivedStateOf {
            val q = QuranSearchEngine.toLatinDigits(bookSearchQuery).trim()
            val intent = QuranSearchEngine.parseHadithReference(q)
            val qNum = intent?.hadithNumber ?: q.toIntOrNull()
            val effectiveText = when {
                intent != null && intent.hadithNumber == null -> intent.textQuery.trim()
                else -> q
            }
            val filtered = bookEntries.filter { entry ->
                val chapterOk = selectedChapter < 0 || entry.chapterNumber == selectedChapter
                val queryOk = when {
                    q.isEmpty() || (intent != null && qNum == null && effectiveText.isEmpty()) -> true
                    qNum != null -> entry.hadithNumber == qNum || entry.hadithNumber.toString().contains(qNum.toString())
                    effectiveText.isNotEmpty() -> {
                        entry.englishText.contains(effectiveText, ignoreCase = true) ||
                            entry.arabicText.contains(effectiveText, ignoreCase = true) ||
                            entry.chapterTitle.contains(effectiveText, ignoreCase = true) ||
                            entry.narrator.contains(effectiveText, ignoreCase = true)
                    }
                    else -> true
                }
                chapterOk && queryOk
            }
            if (qNum != null) {
                filtered.sortedByDescending { it.hadithNumber == qNum }
            } else {
                filtered
            }
        }
    }

    val readerListState = rememberLazyListState()
    LaunchedEffect(selectedBookId, highlightedHadithNumber, bookEntries.size) {
        val target = highlightedHadithNumber
        if (selectedBookId != null && target != null && bookEntries.isNotEmpty()) {
            val idx = filteredBookEntries.indexOfFirst { it.hadithNumber == target }
            if (idx >= 0) {
                readerListState.scrollToItem(idx)
            }
        }
    }

    BackHandler(enabled = selectedBook != null) {
        selectedBookId = null
        bookSearchQuery = ""
        highlightedHadithNumber = null
    }

    val copiedMsg = stringResource(R.string.copied_to_clipboard)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackdropBrush())
            .testTag("hadith_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            val horizontalPad = if (maxWidth < 360.dp) 14.dp else QuranDimens.ScreenHorizontalPadding
            val gridColumns = if (maxWidth >= 720.dp) 2 else 1

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1040.dp)
            ) {
                if (selectedBook == null) {
                    // Hadith Collections Shelf
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(QuranDimens.TopBarHeight)
                            .padding(horizontal = horizontalPad),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.hadith_collections_title),
                                style = QuranTypographyTokens.ScreenTitle,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val downloadedCount = bookStatuses.values.count { it.isDownloaded }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.primarySoft,
                            border = BorderStroke(0.8.dp, colors.primary.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = "${books.size} books • $downloadedCount offline",
                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = shelfSearchQuery,
                        onValueChange = { shelfSearchQuery = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.hadith_search_hint),
                                color = colors.textTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.reader_search),
                                tint = colors.primary
                            )
                        },
                        trailingIcon = {
                            if (shelfSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { shelfSearchQuery = "" },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("hadith_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_close),
                                        tint = colors.textSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.divider,
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad)
                            .testTag("hadith_search_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (shelfSearchQuery.isNotBlank()) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = horizontalPad,
                                end = horizontalPad,
                                bottom = 24.dp + bottomChromePad
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (globalSearchResults.isEmpty()) {
                                item(key = "search_empty") {
                                    CardSection {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = stringResource(R.string.hadith_empty_search),
                                                style = QuranTypographyTokens.Body,
                                                color = colors.textSecondary,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = globalSearchResults,
                                    key = { "search_${it.bookId}_${it.hadithNumber}" }
                                ) { entry ->
                                    val parentBook = books.firstOrNull { it.id == entry.bookId }
                                    HadithEntryCard(
                                        entry = entry,
                                        bookTitle = parentBook?.titleEnglish ?: entry.bookId,
                                        arabicFontSp = (settings.fontSize.arabicSp - 4).coerceAtLeast(20),
                                        translationFontSp = settings.fontSize.translationSp,
                                        isHighlighted = false,
                                        onCopy = {
                                            val text = formatShareText(parentBook?.titleEnglish, entry)
                                            clipboard.setText(AnnotatedString(text))
                                            scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                                        },
                                        onShare = {
                                            val text = formatShareText(parentBook?.titleEnglish, entry)
                                            val ref = "${parentBook?.titleEnglish ?: entry.bookId} #${entry.hadithNumber}"
                                            val engBody = buildString {
                                                if (entry.narrator.isNotBlank()) append("Narrated by ${entry.narrator}: ")
                                                append(entry.englishText)
                                            }
                                            pendingShareData = com.example.feature.share.ShareContentData(
                                                arabicText = entry.arabicText,
                                                translationText = engBody,
                                                reference = ref,
                                                rawShareText = text
                                            )
                                        },
                                        onOpenInBook = {
                                            highlightedHadithNumber = entry.hadithNumber
                                            selectedBookId = entry.bookId
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = horizontalPad,
                                end = horizontalPad,
                                bottom = 24.dp + bottomChromePad
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (gridColumns > 1) {
                                val rows = books.chunked(gridColumns)
                                items(rows.size, key = { "book_row_$it" }) { idx ->
                                    val rowBooks = rows[idx]
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowBooks.forEach { book ->
                                            HadithBookCard(
                                                book = book,
                                                status = bookStatuses[book.id] ?: HadithBookDownloadStatus(book.id),
                                                onOpen = {
                                                    highlightedHadithNumber = null
                                                    selectedBookId = book.id
                                                },
                                                onDownload = {
                                                    container.hadithRepository.startBookDownload(book) { err ->
                                                        scope.launch { snackbarHostState.showSnackbar(err) }
                                                    }
                                                },
                                                onCancel = {
                                                    container.hadithRepository.cancelBookDownload(book.id)
                                                },
                                                onDelete = {
                                                    scope.launch {
                                                        container.hadithRepository.deleteBookDownload(book.id)
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(gridColumns - rowBooks.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(books, key = { it.id }) { book ->
                                    HadithBookCard(
                                        book = book,
                                        status = bookStatuses[book.id] ?: HadithBookDownloadStatus(book.id),
                                        onOpen = {
                                            highlightedHadithNumber = null
                                            selectedBookId = book.id
                                        },
                                        onDownload = {
                                            container.hadithRepository.startBookDownload(book) { err ->
                                                scope.launch { snackbarHostState.showSnackbar(err) }
                                            }
                                        },
                                        onCancel = {
                                            container.hadithRepository.cancelBookDownload(book.id)
                                        },
                                        onDelete = {
                                            scope.launch {
                                                container.hadithRepository.deleteBookDownload(book.id)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Inside a Hadith Book
                    val status = bookStatuses[selectedBook.id] ?: HadithBookDownloadStatus(selectedBook.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(QuranDimens.TopBarHeight)
                            .padding(horizontal = horizontalPad),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircleIconButton(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            onClick = {
                                selectedBookId = null
                                bookSearchQuery = ""
                                highlightedHadithNumber = null
                            },
                            modifier = Modifier.testTag("hadith_back_to_books")
                        )
                        Image(
                            painter = painterResource(hadithBookCoverRes(selectedBook.id)),
                            contentDescription = selectedBook.titleEnglish,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(0.75.dp, colors.gold.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedBook.titleEnglish,
                                style = QuranTypographyTokens.SectionTitle,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ArabicDiacriticsHelper.formatForScript(selectedBook.titleArabic, activeScript) +
                                    " • ${bookEntries.size} loaded",
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        CircleIconButton(
                            icon = Icons.Outlined.Tag,
                            contentDescription = stringResource(R.string.hadith_jump_button),
                            onClick = { showJumpDialog = true },
                            modifier = Modifier.testTag("hadith_jump_button")
                        )
                    }

                    if (!status.isDownloaded) {
                        QuranCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPad, vertical = 4.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (status.isDownloading) {
                                                stringResource(R.string.downloading_status_pct, status.progressPercent)
                                            } else {
                                                stringResource(R.string.hadith_starter_banner, bookEntries.size, selectedBook.totalCount)
                                            },
                                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                            color = colors.textPrimary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    if (status.isDownloading) {
                                        TextButton(
                                            onClick = { container.hadithRepository.cancelBookDownload(selectedBook.id) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text(stringResource(R.string.action_cancel), color = colors.primary)
                                        }
                                    } else {
                                        Surface(
                                            onClick = {
                                                container.hadithRepository.startBookDownload(selectedBook) { err ->
                                                    scope.launch { snackbarHostState.showSnackbar(err) }
                                                }
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = colors.primary,
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 40.dp)
                                                .testTag("hadith_book_download_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CloudDownload,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "${stringResource(R.string.download_action)} (${selectedBook.approxSizeLabel})",
                                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                                if (status.isDownloading) {
                                    LinearProgressIndicator(
                                        progress = { (status.progressPercent / 100f).coerceIn(0.05f, 1f) },
                                        color = colors.primary,
                                        trackColor = colors.chip,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = bookSearchQuery,
                        onValueChange = { bookSearchQuery = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.hadith_book_search_hint, selectedBook.titleEnglish),
                                color = colors.textTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = stringResource(R.string.reader_search),
                                tint = colors.primary
                            )
                        },
                        trailingIcon = {
                            if (bookSearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { bookSearchQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_close),
                                        tint = colors.textSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.divider,
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad)
                            .testTag("hadith_book_search_input")
                    )

                    if (chapterTabs.size > 1) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = horizontalPad),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChapterFilterChip(
                                label = stringResource(R.string.hadith_all_chapters),
                                selected = selectedChapter == -1,
                                onClick = { selectedChapter = -1 }
                            )
                            chapterTabs.take(40).forEach { (chapNum, chapTitle) ->
                                ChapterFilterChip(
                                    label = "$chapNum. ${chapTitle.ifBlank { "Chapter $chapNum" }}",
                                    selected = selectedChapter == chapNum,
                                    onClick = { selectedChapter = chapNum }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        state = readerListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = horizontalPad,
                            end = horizontalPad,
                            bottom = 24.dp + bottomChromePad
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isLoadingBook && filteredBookEntries.isEmpty()) {
                            item(key = "loading_book") {
                                LinearProgressIndicator(
                                    color = colors.primary,
                                    trackColor = colors.chip,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else if (filteredBookEntries.isEmpty()) {
                            item(key = "empty_book_search") {
                                CardSection {
                                    Text(
                                        text = stringResource(R.string.hadith_empty_search),
                                        style = QuranTypographyTokens.Body,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp)
                                    )
                                }
                            }
                        } else {
                            items(
                                items = filteredBookEntries,
                                key = { "${it.bookId}_${it.hadithNumber}" }
                            ) { entry ->
                                HadithEntryCard(
                                    entry = entry,
                                    bookTitle = selectedBook.titleEnglish,
                                    arabicFontSp = (settings.fontSize.arabicSp - 4).coerceAtLeast(20),
                                    translationFontSp = settings.fontSize.translationSp,
                                    isHighlighted = highlightedHadithNumber == entry.hadithNumber,
                                    onCopy = {
                                        val text = formatShareText(selectedBook.titleEnglish, entry)
                                        clipboard.setText(AnnotatedString(text))
                                        scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
                                    },
                                    onShare = {
                                        val text = formatShareText(selectedBook.titleEnglish, entry)
                                        val ref = "${selectedBook.titleEnglish} #${entry.hadithNumber}"
                                        val engBody = buildString {
                                            if (entry.narrator.isNotBlank()) append("Narrated by ${entry.narrator}: ")
                                            append(entry.englishText)
                                        }
                                        pendingShareData = com.example.feature.share.ShareContentData(
                                            arabicText = entry.arabicText,
                                            translationText = engBody,
                                            reference = ref,
                                            rawShareText = text
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = bottomChromePad + 8.dp)
        )
    }

    pendingShareData?.let { shareData ->
        com.example.feature.share.ShareChoiceAndImageSheet(
            data = shareData,
            onDismiss = { pendingShareData = null }
        )
    }

    if (showJumpDialog && selectedBook != null) {
        var numInput by remember { mutableStateOf("") }
        val pColors = remember(colors) { colors.asPopup() }
        androidx.compose.runtime.CompositionLocalProvider(LocalQuranColors provides pColors) {
            AlertDialog(
                onDismissRequest = { showJumpDialog = false },
                containerColor = pColors.sheetSurface,
                title = {
                    Text(
                        text = stringResource(R.string.hadith_jump_button),
                        color = pColors.textPrimary
                    )
                },
                text = {
                    OutlinedTextField(
                        value = numInput,
                        onValueChange = { ch -> numInput = ch.filter { it.isDigit() } },
                        singleLine = true,
                        label = {
                            Text(stringResource(R.string.hadith_jump_hint, selectedBook.totalCount))
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                val target = numInput.toIntOrNull()
                                if (target != null) {
                                    selectedChapter = -1
                                    bookSearchQuery = ""
                                    highlightedHadithNumber = target
                                    showJumpDialog = false
                                }
                            }
                        )
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val target = numInput.toIntOrNull()
                            if (target != null) {
                                selectedChapter = -1
                                bookSearchQuery = ""
                                highlightedHadithNumber = target
                            }
                            showJumpDialog = false
                        }
                    ) {
                        Text(stringResource(R.string.action_go), color = pColors.primary)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showJumpDialog = false }) {
                        Text(stringResource(R.string.action_cancel), color = pColors.textSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun HadithBookCard(
    book: HadithBook,
    status: HadithBookDownloadStatus,
    onOpen: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current

    QuranCard(
        modifier = modifier
            .clickable(onClick = onOpen)
            .testTag("hadith_book_${book.id}"),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(hadithBookCoverRes(book.id)),
                        contentDescription = book.titleEnglish,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(0.85.dp, colors.gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = book.titleEnglish,
                            style = QuranTypographyTokens.SectionTitle.copy(fontSize = 16.sp),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ArabicDiacriticsHelper.formatForScript(book.titleArabic, activeScript),
                            style = QuranTypographyTokens.quranText(18, activeScript),
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (status.isDownloaded) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_delete_${book.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = colors.textSecondary
                        )
                    }
                } else if (status.isDownloading) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_cancel_${book.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = colors.primary
                        )
                    }
                } else {
                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_download_${book.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = stringResource(R.string.download_action),
                            tint = colors.primary
                        )
                    }
                }
            }

            Text(
                text = book.compilerEnglish,
                style = QuranTypographyTokens.Caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (status.isDownloaded) {
                        "${status.cachedCount} hadiths • ${formatBytesShort(status.sizeBytes)}"
                    } else {
                        "${status.cachedCount} starter / ${book.totalCount} total • ${book.approxSizeLabel}"
                    },
                    style = QuranTypographyTokens.Caption,
                    color = colors.textTertiary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (status.isDownloaded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.hadith_offline_ready),
                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primary
                        )
                    }
                }
            }

            if (status.isDownloading) {
                LinearProgressIndicator(
                    progress = { (status.progressPercent / 100f).coerceIn(0.05f, 1f) },
                    color = colors.primary,
                    trackColor = colors.chip,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HadithEntryCard(
    entry: HadithEntry,
    bookTitle: String,
    arabicFontSp: Int,
    translationFontSp: Int,
    isHighlighted: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onOpenInBook: (() -> Unit)? = null
) {
    val colors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current

    QuranCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onOpenInBook != null) Modifier.clickable(onClick = onOpenInBook) else Modifier
            )
            .testTag("hadith_card_${entry.bookId}_${entry.hadithNumber}"),
        shape = RoundedCornerShape(20.dp),
        borderColor = if (isHighlighted) colors.primary else colors.divider
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.primarySoft
                    ) {
                        Text(
                            text = "$bookTitle #${entry.hadithNumber}",
                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (entry.grade.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.chip
                        ) {
                            Text(
                                text = entry.grade,
                                style = QuranTypographyTokens.Caption,
                                color = colors.textSecondary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_copy_${entry.hadithNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.ayah_copy),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("hadith_share_${entry.hadithNumber}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.ayah_share),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (entry.chapterTitle.isNotBlank()) {
                Text(
                    text = entry.chapterTitle,
                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (entry.arabicText.isNotBlank()) {
                androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = ArabicDiacriticsHelper.formatForScript(entry.arabicText, activeScript),
                        style = QuranTypographyTokens.quranText(arabicFontSp, activeScript),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (entry.narrator.isNotBlank()) {
                Text(
                    text = "Narrated by ${entry.narrator}:",
                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary
                )
            }

            if (entry.englishText.isNotBlank()) {
                Text(
                    text = entry.englishText,
                    style = QuranTypographyTokens.translationText(translationFontSp),
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun ChapterFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalQuranColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) colors.primary else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.divider),
        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
    ) {
        Text(
            text = label,
            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
            color = if (selected) Color.White else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .widthIn(max = 220.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

private fun formatShareText(bookTitle: String?, entry: HadithEntry): String {
    return buildString {
        if (!bookTitle.isNullOrBlank()) {
            append(bookTitle).append(" #").append(entry.hadithNumber).append("\n")
        }
        if (entry.arabicText.isNotBlank()) {
            append(entry.arabicText).append("\n\n")
        }
        if (entry.narrator.isNotBlank()) {
            append("Narrated by ").append(entry.narrator).append(":\n")
        }
        append(entry.englishText)
    }
}

private fun formatBytesShort(bytes: Long): String {
    if (bytes <= 0L) return "Offline"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format("%.1f MB", mb) else "${bytes / 1024L} KB"
}

@DrawableRes
fun hadithBookCoverRes(bookId: String): Int = when (bookId) {
    "bukhari" -> R.drawable.img_hadith_bukhari
    "muslim" -> R.drawable.img_hadith_muslim
    "abudawud" -> R.drawable.img_hadith_abudawud
    "tirmidhi" -> R.drawable.img_hadith_tirmidhi
    "nasai" -> R.drawable.img_hadith_nasai
    "ibnmajah" -> R.drawable.img_hadith_ibnmajah
    "nawawi" -> R.drawable.img_hadith_nawawi
    "malik" -> R.drawable.img_hadith_malik
    else -> R.drawable.img_hadith_bukhari
}

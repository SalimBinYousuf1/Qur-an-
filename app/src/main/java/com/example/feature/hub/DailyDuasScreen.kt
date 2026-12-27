package com.example.feature.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserSettings
import com.example.feature.share.ShareChoiceAndImageSheet
import com.example.feature.share.ShareContentData
import com.example.ui.components.CardSection
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.SegmentedControl
import com.example.ui.components.StandardTopBar
import com.example.ui.components.TactileHapticOnPress
import com.example.ui.components.appBackdropBrush
import com.example.ui.components.tactile3DPress
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun DailyDuasScreen(
    container: AppContainer? = null,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settingsFlow = container?.preferences?.settings
    val settings by if (settingsFlow != null) {
        settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
    } else {
        remember { mutableStateOf(UserSettings()) }
    }

    val todayKey = remember { LocalDate.now().toString() }
    val persistedCounts = remember(settings.adhkarChecklistDate, settings.adhkarProgressRaw, todayKey) {
        if (settings.adhkarChecklistDate == todayKey) {
            AppPreferences.parseAdhkarProgress(settings.adhkarProgressRaw)
        } else {
            emptyMap()
        }
    }
    var localFallbackCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val counts = if (container != null) persistedCounts else localFallbackCounts

    // 0 = All Duas, 1 = Morning Checklist, 2 = Evening Checklist
    var modeIndex by remember { mutableStateOf(0) }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var pendingShareData by remember { mutableStateOf<ShareContentData?>(null) }

    var fallbackShowTranslit by remember { mutableStateOf(true) }
    var fallbackShowUrdu by remember { mutableStateOf(true) }
    val showTranslit = if (container != null) settings.duaShowTransliteration else fallbackShowTranslit
    val showUrdu = if (container != null) settings.duaShowUrdu else fallbackShowUrdu

    fun updateDuaCount(duaId: String, nextCount: Int) {
        if (container != null) {
            scope.launch {
                container.preferences.setAdhkarItemCount(todayKey, duaId, nextCount)
            }
        } else {
            localFallbackCounts = localFallbackCounts.toMutableMap().apply {
                if (nextCount <= 0) remove(duaId) else put(duaId, nextCount)
            }
        }
    }

    fun resetCategoryCounts(ids: Set<String>, label: String) {
        if (container != null) {
            scope.launch {
                container.preferences.resetAdhkarForIds(todayKey, ids)
                snackbarHostState.showSnackbar("$label checklist reset")
            }
        } else {
            localFallbackCounts = localFallbackCounts.filterKeys { it !in ids }
            scope.launch { snackbarHostState.showSnackbar("$label checklist reset") }
        }
    }

    val morningDuas = remember { DailyDuasData.duas.filter { it.category == "Morning" } }
    val eveningDuas = remember { DailyDuasData.duas.filter { it.category == "Evening" } }

    val baseList = remember(modeIndex, selectedCategory) {
        when (modeIndex) {
            1 -> morningDuas
            2 -> eveningDuas
            else -> if (selectedCategory == "All") {
                DailyDuasData.duas
            } else {
                DailyDuasData.duas.filter { it.category == selectedCategory }
            }
        }
    }

    val filtered = remember(baseList, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            baseList
        } else {
            baseList.filter {
                it.title.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    it.english.lowercase().contains(q) ||
                    it.transliteration.lowercase().contains(q) ||
                    it.reference.lowercase().contains(q)
            }
        }
    }

    val activeChecklistItems = when (modeIndex) {
        1 -> morningDuas
        2 -> eveningDuas
        else -> emptyList()
    }
    val completedChecklistCount = activeChecklistItems.count { (counts[it.id] ?: 0) >= it.recommendedCount }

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
                    title = "Duas & Adhkar (${DailyDuasData.duas.size})",
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("daily_duas_screen")
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .padding(padding),
                    contentPadding = PaddingValues(
                        horizontal = QuranDimens.ScreenHorizontalPadding,
                        vertical = 10.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Mode switcher: All Duas / Morning Adhkar / Evening Adhkar
                    item {
                        SegmentedControl(
                            options = listOf(
                                "All (${DailyDuasData.duas.size})",
                                "Morning (${morningDuas.size})",
                                "Evening (${eveningDuas.size})"
                            ),
                            selectedIndex = modeIndex,
                            onSelect = { modeIndex = it },
                            modifier = Modifier.testTag("duas_mode_segmented")
                        )
                    }

                    // Morning / Evening Adhkar daily progress checklist banner
                    if (modeIndex == 1 || modeIndex == 2) {
                        val isMorning = modeIndex == 1
                        val label = if (isMorning) "Morning Adhkar" else "Evening Adhkar"
                        val total = activeChecklistItems.size
                        val progress = if (total > 0) completedChecklistCount.toFloat() / total else 0f
                        val allDone = total > 0 && completedChecklistCount == total

                        item {
                            CardSection(
                                backgroundColor = if (allDone) colors.primarySoft else colors.surface,
                                modifier = Modifier.testTag("adhkar_progress_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (allDone) Icons.Outlined.CheckCircle
                                                else if (isMorning) Icons.Outlined.WbSunny
                                                else Icons.Outlined.NightsStay,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = if (allDone) "$label Complete" else "$label Checklist",
                                                    style = QuranTypographyTokens.SectionTitle,
                                                    color = colors.textPrimary
                                                )
                                                Text(
                                                    text = "$completedChecklistCount of $total done today • auto-resets daily",
                                                    style = QuranTypographyTokens.Caption,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
                                        if (completedChecklistCount > 0 || activeChecklistItems.any { (counts[it.id] ?: 0) > 0 }) {
                                            TextButton(
                                                onClick = {
                                                    resetCategoryCounts(
                                                        activeChecklistItems.map { it.id }.toSet(),
                                                        label
                                                    )
                                                },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("adhkar_reset_button")
                                            ) {
                                                Text("Reset", color = colors.primary)
                                            }
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = colors.primary,
                                        trackColor = colors.chip,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }

                    // Search + display toggles row
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(
                                        if (modeIndex == 0) "Search ${DailyDuasData.duas.size} authentic duas…"
                                        else "Filter checklist…",
                                        style = QuranTypographyTokens.Body,
                                        color = colors.textTertiary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Search,
                                        contentDescription = "Search duas",
                                        tint = colors.textSecondary
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Close,
                                                contentDescription = "Clear search",
                                                tint = colors.textSecondary
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colors.surface,
                                    unfocusedContainerColor = colors.surface,
                                    focusedBorderColor = colors.primary,
                                    unfocusedBorderColor = colors.divider,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("duas_search_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Translate,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                FilterChip(
                                    selected = showTranslit,
                                    onClick = {
                                        if (container != null) {
                                            scope.launch { container.preferences.setDuaShowTransliteration(!showTranslit) }
                                        } else {
                                            fallbackShowTranslit = !showTranslit
                                        }
                                    },
                                    label = { Text("Transliteration") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primarySoft,
                                        selectedLabelColor = colors.primary,
                                        containerColor = colors.surface,
                                        labelColor = colors.textSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = showTranslit,
                                        borderColor = colors.divider,
                                        selectedBorderColor = colors.primary
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("toggle_dua_translit")
                                )
                                FilterChip(
                                    selected = showUrdu,
                                    onClick = {
                                        if (container != null) {
                                            scope.launch { container.preferences.setDuaShowUrdu(!showUrdu) }
                                        } else {
                                            fallbackShowUrdu = !showUrdu
                                        }
                                    },
                                    label = { Text("Urdu") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.primarySoft,
                                        selectedLabelColor = colors.primary,
                                        containerColor = colors.surface,
                                        labelColor = colors.textSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = showUrdu,
                                        borderColor = colors.divider,
                                        selectedBorderColor = colors.primary
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("toggle_dua_urdu")
                                )
                            }
                        }
                    }

                    // Category chips shown in All Duas mode
                    if (modeIndex == 0) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(DailyDuasData.categories) { cat ->
                                    val catCount = if (cat == "All") {
                                        DailyDuasData.duas.size
                                    } else {
                                        DailyDuasData.duas.count { it.category == cat }
                                    }
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text("$cat ($catCount)") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.primary,
                                            selectedLabelColor = Color.White,
                                            containerColor = colors.surface,
                                            labelColor = colors.textPrimary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selectedCategory == cat,
                                            borderColor = colors.divider,
                                            selectedBorderColor = colors.primary
                                        ),
                                        modifier = Modifier.height(48.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No duas match \"$searchQuery\"",
                                    style = QuranTypographyTokens.Body,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { dua ->
                            val count = counts[dua.id] ?: 0
                            val isCompleted = count >= dua.recommendedCount
                            val countInteraction = remember { MutableInteractionSource() }
                            val countPressed by countInteraction.collectIsPressedAsState()
                            TactileHapticOnPress(countInteraction)

                            CardSection(
                                backgroundColor = if ((modeIndex == 1 || modeIndex == 2) && isCompleted) {
                                    colors.primarySoft
                                } else {
                                    colors.surface
                                }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (isCompleted) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = "Completed",
                                                    tint = colors.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = dua.title,
                                                    style = QuranTypographyTokens.SectionTitle,
                                                    color = colors.textPrimary
                                                )
                                                Text(
                                                    text = "${dua.category} • ${dua.reference}",
                                                    style = QuranTypographyTokens.Caption,
                                                    color = colors.primary
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    val parts = buildList {
                                                        add(dua.title)
                                                        add(dua.arabic)
                                                        if (showTranslit) add(dua.transliteration)
                                                        add(dua.english)
                                                        if (showUrdu) add(dua.urdu)
                                                    }
                                                    val txt = parts.joinToString("\n\n") + "\n(${dua.reference})"
                                                    clipboard.setText(AnnotatedString(txt))
                                                    scope.launch { snackbarHostState.showSnackbar("Dua copied") }
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.ContentCopy,
                                                    contentDescription = "Copy dua",
                                                    tint = colors.textSecondary
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val urduOut = if (showUrdu) dua.urdu else ""
                                                    val txt = buildString {
                                                        append("${dua.title}\n\n${dua.arabic}\n\n${dua.english}")
                                                        if (showUrdu) append("\n\n${dua.urdu}")
                                                        append("\n(${dua.reference})")
                                                    }
                                                    pendingShareData = ShareContentData(
                                                        arabicText = dua.arabic,
                                                        translationText = dua.english,
                                                        urduText = urduOut,
                                                        reference = "${dua.title} • ${dua.reference}",
                                                        rawShareText = txt
                                                    )
                                                },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Share,
                                                    contentDescription = "Share dua",
                                                    tint = colors.textSecondary
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if ((modeIndex == 1 || modeIndex == 2) && isCompleted) {
                                            colors.surface
                                        } else {
                                            colors.primarySoft
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = dua.arabic,
                                            fontFamily = AmiriFamily,
                                            fontSize = 22.sp,
                                            lineHeight = 38.sp,
                                            color = colors.textPrimary,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }

                                    if (showTranslit) {
                                        Text(
                                            text = dua.transliteration,
                                            style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                            color = colors.textSecondary
                                        )
                                    }
                                    Text(
                                        text = dua.english,
                                        style = QuranTypographyTokens.Body,
                                        color = colors.textPrimary
                                    )
                                    if (showUrdu) {
                                        Text(
                                            text = dua.urdu,
                                            fontFamily = AmiriFamily,
                                            fontSize = 17.sp,
                                            lineHeight = 28.sp,
                                            color = colors.textSecondary,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { updateDuaCount(dua.id, count + 1) },
                                            interactionSource = countInteraction,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isCompleted) colors.primary else colors.divider
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .tactile3DPress(countPressed)
                                        ) {
                                            Text(
                                                text = if (isCompleted) {
                                                    "Done: $count / ${dua.recommendedCount}"
                                                } else {
                                                    "Recite: $count / ${dua.recommendedCount}"
                                                },
                                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isCompleted) colors.primary else colors.textPrimary
                                            )
                                        }
                                        if (count > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedButton(
                                                onClick = { updateDuaCount(dua.id, 0) },
                                                border = BorderStroke(1.dp, colors.divider),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Text(
                                                    "Reset",
                                                    style = QuranTypographyTokens.Caption,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(14.dp)) }
                }
            }
        }
    }

    pendingShareData?.let { shareData ->
        ShareChoiceAndImageSheet(
            data = shareData,
            onDismiss = { pendingShareData = null }
        )
    }
}

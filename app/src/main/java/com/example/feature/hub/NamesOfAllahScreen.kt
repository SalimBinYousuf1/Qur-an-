package com.example.feature.hub

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.QuranOpaqueDialog
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalArabicScript
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.launch

@Composable
fun NamesOfAllahScreen(onBack: () -> Unit) {
    val colors = LocalQuranColors.current
    val activeScript = LocalArabicScript.current
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var query by remember { mutableStateOf("") }
    var selectedName by remember { mutableStateOf<AllahName?>(null) }
    var dhikrCount by remember(selectedName) { mutableIntStateOf(0) }

    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) IslamicHubData.allahNames
        else IslamicHubData.allahNames.filter {
            it.transliteration.lowercase().contains(q) ||
                it.meaning.lowercase().contains(q) ||
                it.arabic.contains(q) ||
                it.number.toString() == q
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
                StandardTopBar(title = "99 Names of Allah", onBack = onBack)
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("names_of_allah_screen")
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp)
                        .padding(padding)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search name, meaning, or number…", color = colors.textSecondary) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.textSecondary) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = colors.textSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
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
                            .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 8.dp)
                    )

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(
                            horizontal = QuranDimens.ScreenHorizontalPadding,
                            vertical = 8.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.number }) { item ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.surface,
                                border = BorderStroke(0.9.dp, colors.divider),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedName = item }
                                    .testTag("allah_name_${item.number}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.primarySoft,
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = "${item.number}",
                                                style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Bold),
                                                color = colors.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = item.arabic,
                                        style = QuranTypographyTokens.calligraphy(activeScript).copy(fontSize = 26.sp, lineHeight = 40.sp),
                                        color = colors.primary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.transliteration,
                                        style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = item.meaning,
                                        style = QuranTypographyTokens.Caption,
                                        color = colors.textSecondary,
                                        textAlign = TextAlign.Center,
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

    selectedName?.let { item ->
        val popupColors = colors.asPopup()
        QuranOpaqueDialog(
            onDismissRequest = { selectedName = null },
            extendedColors = popupColors,
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "#${item.number} of 99",
                        style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                        color = popupColors.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = item.arabic,
                        style = QuranTypographyTokens.calligraphy(activeScript).copy(fontSize = 36.sp, lineHeight = 54.sp),
                        color = popupColors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.transliteration,
                        style = QuranTypographyTokens.SectionTitle,
                        color = popupColors.textPrimary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = item.meaning,
                        style = QuranTypographyTokens.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = popupColors.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = item.reflection,
                        style = QuranTypographyTokens.Body,
                        color = popupColors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        onClick = {
                            dhikrCount++
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = popupColors.primarySoft,
                        border = BorderStroke(1.dp, popupColors.primary.copy(alpha = 0.3f)),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Tap to recite • $dhikrCount",
                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                                color = popupColors.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedName = null },
                    colors = ButtonDefaults.buttonColors(containerColor = popupColors.primary, contentColor = Color.White)
                ) {
                    Text("Done")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(
                            ClipData.newPlainText(
                                "Name of Allah",
                                "${item.arabic} — ${item.transliteration}: ${item.meaning}\n${item.reflection}"
                            )
                        )
                        scope.launch { snackbarHostState.showSnackbar("Copied ${item.transliteration}") }
                    },
                    border = BorderStroke(1.dp, popupColors.divider)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = popupColors.textPrimary)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Copy", color = popupColors.textPrimary)
                }
            }
        )
    }
}

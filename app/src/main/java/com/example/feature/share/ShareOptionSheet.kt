package com.example.feature.share

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.QuranOpaqueBottomSheet
import com.example.ui.theme.AmiriFamily
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareChoiceAndImageSheet(
    data: ShareContentData,
    onDismiss: () -> Unit
) {
    val colors = LocalQuranColors.current
    val popupColors = colors.asPopup()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showImageStudio by remember(data) { mutableStateOf(false) }
    var selectedBg by remember { mutableStateOf(ShareCardBackground.CREAM) }
    var selectedEnglishFont by remember { mutableStateOf(ShareEnglishFont.INTER) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    LaunchedEffect(showImageStudio, data, selectedBg, selectedEnglishFont) {
        if (showImageStudio) {
            val bmp = withContext(Dispatchers.Default) {
                ShareCardRenderer.renderShareCardBitmap(
                    context = context,
                    data = data,
                    background = selectedBg,
                    englishFont = selectedEnglishFont,
                    widthPx = 1080
                )
            }
            previewBitmap = bmp
        }
    }

    QuranOpaqueBottomSheet(
        onDismissRequest = onDismiss,
        extendedColors = popupColors
    ) {
        if (!showImageStudio) {
            // Step 1: Minimalist 2-button Share choice
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 22.dp)
                    .testTag("share_choice_sheet"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Share",
                        style = QuranTypographyTokens.SectionTitle.copy(fontWeight = FontWeight.SemiBold),
                        color = popupColors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = popupColors.textSecondary
                        )
                    }
                }

                // Calm compact snippet preview
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = popupColors.primarySoft.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, popupColors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (data.arabicText.isNotBlank()) {
                            Text(
                                text = data.arabicText.trim(),
                                fontFamily = AmiriFamily,
                                fontSize = 18.sp,
                                color = popupColors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (data.reference.isNotBlank()) {
                            Text(
                                text = data.reference,
                                style = QuranTypographyTokens.Caption,
                                color = popupColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            ShareCardRenderer.sharePlainText(
                                context = context,
                                text = data.rawShareText,
                                title = data.reference.ifBlank { null }
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, popupColors.divider),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = popupColors.surface,
                            contentColor = popupColors.textPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("share_as_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TextFields,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share as Text",
                            style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { showImageStudio = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = popupColors.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("share_as_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Share as Image",
                            style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1
                        )
                    }
                }
            }
        } else {
            // Step 2: Clean, curved-edge Image Preview Studio
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp)
                    .testTag("share_image_studio"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showImageStudio = false }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = popupColors.textPrimary
                        )
                    }
                    Text(
                        text = "Share Image",
                        style = QuranTypographyTokens.SectionTitle.copy(fontWeight = FontWeight.SemiBold),
                        color = popupColors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = popupColors.textSecondary
                        )
                    }
                }

                // Curved-edge card preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 380.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Share card preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .border(
                                    width = 1.dp,
                                    color = popupColors.divider,
                                    shape = RoundedCornerShape(24.dp)
                                )
                        )
                    } else {
                        CircularProgressIndicator(
                            color = popupColors.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Background swatches (Cream, Oat, Sage, Dawn, Sand, Midnight, Masjid, Obsidian)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShareCardBackground.entries.forEach { bg ->
                        val isSelected = selectedBg == bg
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedBg = bg }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("share_bg_${bg.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(bg.swatchColor)
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) popupColors.primary else popupColors.divider,
                                        shape = CircleShape
                                    )
                            )
                            Text(
                                text = bg.label,
                                style = QuranTypographyTokens.Caption.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSelected) popupColors.primary else popupColors.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Clean English font pills (Arabic & Urdu always use Amiri)
                if (data.translationText.isNotBlank() && !ShareCardRenderer.containsArabicOrUrdu(data.translationText)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShareEnglishFont.entries.forEach { font ->
                            val isSelected = selectedEnglishFont == font
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isSelected) popupColors.primary else popupColors.surface,
                                border = BorderStroke(1.dp, if (isSelected) popupColors.primary else popupColors.divider),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedEnglishFont = font }
                                    .testTag("share_font_${font.name.lowercase()}")
                            ) {
                                Text(
                                    text = font.label,
                                    style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.Medium),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else popupColors.textPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "Arabic/Urdu: Amiri",
                            style = QuranTypographyTokens.Caption.copy(fontSize = 11.sp),
                            color = popupColors.textSecondary
                        )
                    }
                }

                // Save locally OR Share PNG
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isBusy) return@OutlinedButton
                            isBusy = true
                            scope.launch {
                                val bmp = previewBitmap ?: withContext(Dispatchers.Default) {
                                    ShareCardRenderer.renderShareCardBitmap(context, data, selectedBg, selectedEnglishFont)
                                }
                                val res = withContext(Dispatchers.IO) {
                                    ShareCardRenderer.saveBitmapToGallery(context, bmp, data.reference.ifBlank { "quran_card" })
                                }
                                isBusy = false
                                val msg = res.getOrElse { it.message ?: "Could not save image." }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, popupColors.divider),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = popupColors.surface,
                            contentColor = popupColors.textPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("share_save_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save",
                            style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    Button(
                        onClick = {
                            if (isBusy) return@Button
                            isBusy = true
                            scope.launch {
                                val bmp = previewBitmap ?: withContext(Dispatchers.Default) {
                                    ShareCardRenderer.renderShareCardBitmap(context, data, selectedBg, selectedEnglishFont)
                                }
                                val res = withContext(Dispatchers.IO) {
                                    ShareCardRenderer.shareBitmapViaFileProvider(context, bmp, data.reference.ifBlank { "quran_card" })
                                }
                                isBusy = false
                                res.onFailure {
                                    Toast.makeText(context, it.message ?: "Could not share image.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = popupColors.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("share_send_image_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Share",
                                style = QuranTypographyTokens.Label.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }
    }
}

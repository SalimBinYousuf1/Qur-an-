package com.example.feature.hub

import android.app.WallpaperManager
import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WallpapersScreen(onBack: () -> Unit) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedCategory by remember { mutableStateOf(WallpaperCategory.ALL) }
    var previewItem by remember { mutableStateOf<IslamicWallpaperSpec?>(null) }
    var applying by remember { mutableStateOf(false) }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == WallpaperCategory.ALL) IslamicWallpaperCatalog.all
        else IslamicWallpaperCatalog.all.filter { it.category == selectedCategory }
    }

    fun applyWallpaper(item: IslamicWallpaperSpec, flags: Int, label: String) {
        if (applying) return
        applying = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = IslamicWallpaperRenderer.loadBitmap(context, item, 1080, 1920)
                    val wm = WallpaperManager.getInstance(context)
                    wm.setBitmap(bitmap, null, true, flags)
                    bitmap.recycle()
                }
            }
            applying = false
            previewItem = null
            snackbarHostState.showSnackbar(
                if (result.isSuccess) "Set \"${item.title}\" as $label"
                else "Unable to set wallpaper on this device"
            )
        }
    }

    fun saveWallpaperToGallery(item: IslamicWallpaperSpec) {
        if (applying) return
        applying = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = IslamicWallpaperRenderer.loadBitmap(context, item, 1080, 1920)
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "quran_${item.id}.jpg")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Quran Wallpapers")
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("No URI")
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                        resolver.update(uri, done, null, null)
                    }
                    bitmap.recycle()
                }.isSuccess
            }
            applying = false
            snackbarHostState.showSnackbar(
                if (ok) "Saved \"${item.title}\" to Photos"
                else "Could not save wallpaper"
            )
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
                    title = "Islamic Wallpapers (${IslamicWallpaperCatalog.all.size})",
                    onBack = onBack
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("wallpapers_screen")
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 880.dp)
                        .padding(padding)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = QuranDimens.ScreenHorizontalPadding, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WallpaperCategory.entries.forEach { cat ->
                            val selected = selectedCategory == cat
                            val count = if (cat == WallpaperCategory.ALL) IslamicWallpaperCatalog.all.size
                            else IslamicWallpaperCatalog.all.count { it.category == cat }
                            Surface(
                                onClick = { selectedCategory = cat },
                                shape = RoundedCornerShape(50),
                                color = if (selected) colors.primary else colors.surface,
                                border = BorderStroke(1.dp, if (selected) colors.primary else colors.divider),
                                tonalElevation = 0.dp,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${cat.label} ($count)",
                                        style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) Color.White else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 152.dp),
                        contentPadding = PaddingValues(
                            horizontal = QuranDimens.ScreenHorizontalPadding,
                            vertical = 8.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            WallpaperGridTile(
                                item = item,
                                onClick = { previewItem = item }
                            )
                        }
                    }
                }
            }
        }
    }

    previewItem?.let { item ->
        val fullBmp by produceState<Bitmap?>(initialValue = null, item.id) {
            value = withContext(Dispatchers.IO) {
                IslamicWallpaperRenderer.loadBitmap(context, item, 1080, 1920)
            }
        }
        Dialog(
            onDismissRequest = { if (!applying) previewItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                fullBmp?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
                Surface(
                    onClick = { if (!applying) previewItem = null },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))))
                        .navigationBarsPadding()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Wallpaper, contentDescription = null, tint = Color.White)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = QuranTypographyTokens.SectionTitle, color = Color.White)
                            Text(item.subtitle, style = QuranTypographyTokens.Caption, color = Color.White.copy(alpha = 0.82f))
                        }
                        Surface(
                            onClick = { saveWallpaperToGallery(item) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Download, contentDescription = "Save to Photos", tint = Color.White)
                            }
                        }
                    }
                    if (applying) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(modifier = Modifier.size(10.dp))
                            Text("Working…", style = QuranTypographyTokens.Body, color = Color.White)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { applyWallpaper(item, WallpaperManager.FLAG_SYSTEM, "Home Screen") },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Home", color = Color.White, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { applyWallpaper(item, WallpaperManager.FLAG_LOCK, "Lock Screen") },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Lock", color = Color.White, maxLines = 1)
                            }
                        }
                        Button(
                            onClick = {
                                applyWallpaper(
                                    item,
                                    WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK,
                                    "Home & Lock Screen"
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("Set Both Home & Lock")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperGridTile(
    item: IslamicWallpaperSpec,
    onClick: () -> Unit
) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, item.id) {
        value = withContext(Dispatchers.IO) {
            IslamicWallpaperRenderer.loadBitmap(context, item, 360, 640)
        }
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(item.colorBottom),
        border = BorderStroke(1.dp, colors.divider),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 15f)
            .clickable(onClick = onClick)
            .testTag("wallpaper_${item.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            thumb?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                    .padding(10.dp)
            ) {
                Column {
                    Text(
                        text = item.title,
                        style = QuranTypographyTokens.Caption.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = item.category.label,
                        style = QuranTypographyTokens.Caption,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

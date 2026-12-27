package com.example.feature.hub

import android.app.WallpaperManager
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.AppContainer
import com.example.data.prefs.UserSettings
import com.example.ui.components.QuranSnackbarHost
import com.example.ui.components.StandardTopBar
import com.example.ui.components.appBackdropBrush
import com.example.ui.theme.LocalQuranColors
import com.example.ui.theme.QuranDimens
import com.example.ui.theme.QuranTypographyTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private val wallpaperHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
}

private fun fetchWallpaperBytes(url: String): ByteArray {
    val req = Request.Builder()
        .url(url)
        .header("User-Agent", "QuranApp/1.0")
        .build()
    wallpaperHttpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) error("HTTP ${resp.code}")
        return resp.body?.bytes() ?: error("Empty body")
    }
}

@Composable
fun WallpapersScreen(
    container: AppContainer? = null,
    onBack: () -> Unit
) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val settingsFlow = container?.preferences?.settings
    val settings by if (settingsFlow != null) {
        settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
    } else {
        remember { mutableStateOf(UserSettings()) }
    }
    var localFavorites by remember { mutableStateOf<Set<String>>(emptySet()) }
    val favoriteIds = if (container != null) settings.favoriteWallpaperIds else localFavorites

    fun toggleFavorite(id: String) {
        val wasFav = id in favoriteIds
        if (container != null) {
            scope.launch {
                container.preferences.toggleFavoriteWallpaper(id)
                snackbarHostState.showSnackbar(
                    if (wasFav) "Removed from Favorites" else "Saved to Favorites"
                )
            }
        } else {
            localFavorites = if (wasFav) localFavorites - id else localFavorites + id
        }
    }

    var showFavoritesOnly by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(WallpaperCategory.ALL) }
    var previewItem by remember { mutableStateOf<IslamicWallpaperSpec?>(null) }
    var applying by remember { mutableStateOf(false) }

    val filtered = remember(selectedCategory, showFavoritesOnly, favoriteIds) {
        if (showFavoritesOnly) {
            IslamicWallpaperCatalog.all.filter { it.id in favoriteIds }
        } else if (selectedCategory == WallpaperCategory.ALL) {
            IslamicWallpaperCatalog.all
        } else {
            IslamicWallpaperCatalog.all.filter { it.category == selectedCategory }
        }
    }

    fun applyWallpaper(item: IslamicWallpaperSpec, flags: Int, label: String) {
        if (applying) return
        applying = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = fetchWallpaperBytes(item.ultraHdUrl)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: error("Could not decode image")
                    val wm = WallpaperManager.getInstance(context)
                    wm.setBitmap(bitmap, null, true, flags)
                    bitmap.recycle()
                }
            }
            applying = false
            previewItem = null
            snackbarHostState.showSnackbar(
                if (result.isSuccess) "Set \"${item.title}\" (4K) as $label"
                else "Check internet connection to load 4K wallpaper"
            )
        }
    }

    fun saveWallpaperToGallery(item: IslamicWallpaperSpec) {
        if (applying) return
        applying = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = fetchWallpaperBytes(item.ultraHdUrl)
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: error("Could not decode image")
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "quran_4k_${item.id}.jpg")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            put(
                                MediaStore.Images.Media.RELATIVE_PATH,
                                "${Environment.DIRECTORY_PICTURES}/Quran Wallpapers"
                            )
                            put(MediaStore.Images.Media.IS_PENDING, 1)
                        }
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("No URI")
                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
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
                if (ok) "Saved \"${item.title}\" (4K) to Photos"
                else "Could not download 4K wallpaper"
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
                    title = "4K Wallpapers (${IslamicWallpaperCatalog.all.size})",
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
                            .padding(
                                horizontal = QuranDimens.ScreenHorizontalPadding,
                                vertical = 6.dp
                            ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Favorites filter chip
                        Surface(
                            onClick = { showFavoritesOnly = true },
                            shape = RoundedCornerShape(50),
                            color = if (showFavoritesOnly) colors.primary else colors.surface,
                            border = BorderStroke(
                                1.dp,
                                if (showFavoritesOnly) colors.primary else colors.divider
                            ),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("wallpaper_filter_favorites")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (showFavoritesOnly || favoriteIds.isNotEmpty()) {
                                        Icons.Filled.Favorite
                                    } else {
                                        Icons.Outlined.FavoriteBorder
                                    },
                                    contentDescription = null,
                                    tint = if (showFavoritesOnly) Color.White else colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Favorites (${favoriteIds.size})",
                                    style = QuranTypographyTokens.Caption.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (showFavoritesOnly) Color.White else colors.textPrimary
                                )
                            }
                        }

                        WallpaperCategory.entries.forEach { cat ->
                            val selected = !showFavoritesOnly && selectedCategory == cat
                            val count = if (cat == WallpaperCategory.ALL) {
                                IslamicWallpaperCatalog.all.size
                            } else {
                                IslamicWallpaperCatalog.all.count { it.category == cat }
                            }
                            Surface(
                                onClick = {
                                    showFavoritesOnly = false
                                    selectedCategory = cat
                                },
                                shape = RoundedCornerShape(50),
                                color = if (selected) colors.primary else colors.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.primary else colors.divider
                                ),
                                tonalElevation = 0.dp,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${cat.label} ($count)",
                                        style = QuranTypographyTokens.Caption.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (selected) Color.White else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (showFavoritesOnly && filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FavoriteBorder,
                                    contentDescription = null,
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "No favorite wallpapers yet",
                                    style = QuranTypographyTokens.SectionTitle,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Tap the heart icon on any 4K wallpaper to save it here.",
                                    style = QuranTypographyTokens.Caption,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 152.dp),
                            contentPadding = PaddingValues(
                                horizontal = QuranDimens.ScreenHorizontalPadding,
                                vertical = 8.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filtered, key = { it.id }) { item ->
                                WallpaperGridTile(
                                    item = item,
                                    isFavorite = item.id in favoriteIds,
                                    onToggleFavorite = { toggleFavorite(item.id) },
                                    onClick = { previewItem = item }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewItem?.let { item ->
        Dialog(
            onDismissRequest = { if (!applying) previewItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(item.previewUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    loading = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.BrokenImage,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    "Connect to internet to load preview",
                                    style = QuranTypographyTokens.Caption,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Top 4K badge + Close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.56f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "4K UHD",
                            style = QuranTypographyTokens.Caption.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        onClick = { if (!applying) previewItem = null },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Close preview",
                                tint = Color.White
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Wallpaper,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.title,
                                style = QuranTypographyTokens.SectionTitle,
                                color = Color.White
                            )
                            Text(
                                item.subtitle,
                                style = QuranTypographyTokens.Caption,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        val itemIsFav = item.id in favoriteIds
                        Surface(
                            onClick = { toggleFavorite(item.id) },
                            shape = CircleShape,
                            color = if (itemIsFav) colors.primary else Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("preview_favorite_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (itemIsFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (itemIsFav) "Remove from favorites" else "Save to favorites",
                                    tint = Color.White
                                )
                            }
                        }
                        Surface(
                            onClick = { saveWallpaperToGallery(item) },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Download,
                                    contentDescription = "Save 4K to Photos",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                    if (applying) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                "Downloading 4K…",
                                style = QuranTypographyTokens.Body,
                                color = Color.White
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    applyWallpaper(item, WallpaperManager.FLAG_SYSTEM, "Home Screen")
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Home", color = Color.White, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    applyWallpaper(item, WallpaperManager.FLAG_LOCK, "Lock Screen")
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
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
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Set 4K Home & Lock")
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
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val colors = LocalQuranColors.current
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.divider),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 15f)
            .clickable(onClick = onClick)
            .testTag("wallpaper_${item.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.thumbUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.chip),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary
                        )
                    }
                },
                error = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.chip),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Wallpaper,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Top-left favorite heart button (48.dp touch target)
            Surface(
                onClick = onToggleFavorite,
                shape = CircleShape,
                color = Color.Transparent,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(48.dp)
                    .testTag("fav_${item.id}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = if (isFavorite) colors.primary.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.48f),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.52f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = "4K",
                    style = QuranTypographyTokens.Caption.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.74f))
                        )
                    )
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
                        style = QuranTypographyTokens.Caption.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

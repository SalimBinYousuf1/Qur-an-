package com.example.feature.hub

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class WallpaperCategory(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    CALLIGRAPHY("Calligraphy"),
    GEOMETRIC("Geometric"),
    ARCHITECTURE("Architecture"),
    NIGHT_SKY("Night Sky")
}

enum class ProceduralArtStyle {
    STAR_LATTICE,
    CALLIGRAPHY_MEDALLION,
    ARCH_SILHOUETTE,
    CRESCENT_NIGHT,
    KISWAH_BAND,
    LANTERN_BOKEH,
    ZELLIJ_MOSAIC,
    MASHRABIYA_GLOW
}

data class IslamicWallpaperSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: WallpaperCategory,
    @DrawableRes val drawableRes: Int? = null,
    val artStyle: ProceduralArtStyle? = null,
    val colorTop: Int = 0xFF0A2E23.toInt(),
    val colorBottom: Int = 0xFF04140F.toInt(),
    val accent: Int = 0xFFD9B263.toInt(),
    val secondaryAccent: Int = 0xFF1F6A52.toInt(),
    val calligraphyText: String? = null,
    val seed: Int = 1
)

object IslamicWallpaperCatalog {

    val all: List<IslamicWallpaperSpec> = listOf(
        // 4 Photographic HD Wallpapers (bundled in drawable-nodpi)
        IslamicWallpaperSpec("golden_arch", "Golden Archway", "Morning sunrise serenity", WallpaperCategory.PHOTOS, drawableRes = R.drawable.img_wallpaper_golden_arch),
        IslamicWallpaperSpec("emerald_gold", "Emerald Arabesque", "Velvet jade & matte gold", WallpaperCategory.PHOTOS, drawableRes = R.drawable.img_wallpaper_emerald_gold),
        IslamicWallpaperSpec("desert_crescent", "Desert Crescent", "Twilight dunes & moon", WallpaperCategory.PHOTOS, drawableRes = R.drawable.img_wallpaper_desert_crescent),
        IslamicWallpaperSpec("lantern_calm", "Quiet Lantern", "Warm brass on marble", WallpaperCategory.PHOTOS, drawableRes = R.drawable.img_wallpaper_lantern_calm),

        // 7 Calligraphy Editions
        IslamicWallpaperSpec("cal_bismillah_obs", "Bismillah Obsidian", "Gold ink on matte black", WallpaperCategory.CALLIGRAPHY, artStyle = ProceduralArtStyle.CALLIGRAPHY_MEDALLION, colorTop = 0xFF181A1F.toInt(), colorBottom = 0xFF090A0D.toInt(), accent = 0xFFE2BE6B.toInt(), secondaryAccent = 0xFF3A3528.toInt(), calligraphyText = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", seed = 101),
        IslamicWallpaperSpec("cal_alhamdulillah_em", "Alhamdulillah Jade", "Gratitude in emerald & gold", WallpaperCategory.CALLIGRAPHY, artStyle = ProceduralArtStyle.CALLIGRAPHY_MEDALLION, colorTop = 0xFF0E4032.toInt(), colorBottom = 0xFF061E18.toInt(), accent = 0xFFDFB969.toInt(), secondaryAccent = 0xFF1E6E58.toInt(), calligraphyText = "ٱلْحَمْدُ لِلَّهِ", seed = 102),
        IslamicWallpaperSpec("cal_subhanallah_sap", "SubhanAllah Sapphire", "Deep royal blue medallion", WallpaperCategory.CALLIGRAPHY, artStyle = ProceduralArtStyle.CALLIGRAPHY_MEDALLION, colorTop = 0xFF11294B.toInt(), colorBottom = 0xFF071122.toInt(), accent = 0xFFD9C082.toInt(), secondaryAccent = 0xFF284F86.toInt(), calligraphyText = "سُبْحَانَ ٱللَّهِ", seed = 103),
        IslamicWallpaperSpec("cal_allahuakbar_burg", "Allahu Akbar Velvet", "Imperial burgundy & brass", WallpaperCategory.CALLIGRAPHY, artStyle = ProceduralArtStyle.CALLIGRAPHY_MEDALLION, colorTop = 0xFF471825.toInt(), colorBottom = 0xFF1F0A10.toInt(), accent = 0xFFE6C57D.toInt(), secondaryAccent = 0xFF7B2F42.toInt(), calligraphyText = "ٱللَّهُ أَكْبَرُ", seed = 104),
        IslamicWallpaperSpec("cal_kiswah_band", "Kiswah Heritage", "Kaaba gold woven band", WallpaperCategory.CALLIGRAPHY, artStyle = ProceduralArtStyle.KISWAH_BAND, colorTop = 0xFF141414.toInt(), colorBottom = 0xFF080808.toInt(), accent = 0xFFD8AF4E.toInt(), secondaryAccent = 0xFF332A16.toInt(), calligraphyText = "لَا إِلَٰهَ إِلَّا ٱللَّهُ", seed = 105),
        IslamicWallpaperSpec("cal_mashallah_pearl", "MashaAllah Ivory", "Minimalist parchment & bronze", WallpaperCategory.CALLIGRAPHY, artStyle = ProceduralArtStyle.CALLIGRAPHY_MEDALLION, colorTop = 0xFFF7F2E8.toInt(), colorBottom = 0xFFE6DCC8.toInt(), accent = 0xFF8C6B32.toInt(), secondaryAccent = 0xFFCDB993.toInt(), calligraphyText = "مَا شَاءَ ٱللَّهُ", seed = 106),
        IslamicWallpaperSpec("cal_quran_plum", "Al-Quran Plum", "Evening amethyst script", WallpaperCategory.CALLIGRAPHY, artStyle = ProceduralArtStyle.CALLIGRAPHY_MEDALLION, colorTop = 0xFF2D1B3B.toInt(), colorBottom = 0xFF140B1B.toInt(), accent = 0xFFE5C486.toInt(), secondaryAccent = 0xFF5C3A75.toInt(), calligraphyText = "ٱلْقُرْآنُ ٱلْكَرِيمُ", seed = 107),

        // 8 Geometric Masterpieces
        IslamicWallpaperSpec("geo_alhambra_em", "Alhambra Star", "8-point Andalusian lattice", WallpaperCategory.GEOMETRIC, artStyle = ProceduralArtStyle.STAR_LATTICE, colorTop = 0xFF0D3A30.toInt(), colorBottom = 0xFF071E19.toInt(), accent = 0xFFD7B267.toInt(), secondaryAccent = 0xFF1C6B5A.toInt(), seed = 201),
        IslamicWallpaperSpec("geo_zellij_cobalt", "Moroccan Zellij", "Fez cobalt & white tilework", WallpaperCategory.GEOMETRIC, artStyle = ProceduralArtStyle.ZELLIJ_MOSAIC, colorTop = 0xFF123663.toInt(), colorBottom = 0xFF091B33.toInt(), accent = 0xFF63B3ED.toInt(), secondaryAccent = 0xFFEAD7A4.toInt(), seed = 202),
        IslamicWallpaperSpec("geo_iznik_teal", "Ottoman Iznik", "Deep turquoise rosette grid", WallpaperCategory.GEOMETRIC, artStyle = ProceduralArtStyle.STAR_LATTICE, colorTop = 0xFF0F4C5C.toInt(), colorBottom = 0xFF08242E.toInt(), accent = 0xFFE4C07A.toInt(), secondaryAccent = 0xFF258199.toInt(), seed = 203),
        IslamicWallpaperSpec("geo_mashrabiya_amber", "Amber Mashrabiya", "Warm carved cedar lattice", WallpaperCategory.GEOMETRIC, artStyle = ProceduralArtStyle.MASHRABIYA_GLOW, colorTop = 0xFF422914.toInt(), colorBottom = 0xFF1C1007.toInt(), accent = 0xFFF2BC6D.toInt(), secondaryAccent = 0xFF8C5327.toInt(), seed = 204),
        IslamicWallpaperSpec("geo_damascus_slate", "Damascus Steel", "Architectural slate stars", WallpaperCategory.GEOMETRIC, artStyle = ProceduralArtStyle.STAR_LATTICE, colorTop = 0xFF242B35.toInt(), colorBottom = 0xFF12161C.toInt(), accent = 0xFFC5CDD8.toInt(), secondaryAccent = 0xFF4C596C.toInt(), seed = 205),
        IslamicWallpaperSpec("geo_safavid_azure", "Safavid Azure", "Isfahan tile geometry", WallpaperCategory.GEOMETRIC, artStyle = ProceduralArtStyle.ZELLIJ_MOSAIC, colorTop = 0xFF164A6A.toInt(), colorBottom = 0xFF0A2438.toInt(), accent = 0xFFE8CA88.toInt(), secondaryAccent = 0xFF3F8FB8.toInt(), seed = 206),
        IslamicWallpaperSpec("geo_ivory_champagne", "Pearl Lattice", "Soft linen & champagne gold", WallpaperCategory.GEOMETRIC, artStyle = ProceduralArtStyle.STAR_LATTICE, colorTop = 0xFFFAF6EE.toInt(), colorBottom = 0xFFEDE3D2.toInt(), accent = 0xFFB08D4F.toInt(), secondaryAccent = 0xFFD8C6A2.toInt(), seed = 207),
        IslamicWallpaperSpec("geo_olive_zen", "Olive Grove", "Muted sage star motif", WallpaperCategory.GEOMETRIC, artStyle = ProceduralArtStyle.MASHRABIYA_GLOW, colorTop = 0xFF2B3A2A.toInt(), colorBottom = 0xFF151E15.toInt(), accent = 0xFFD7C88B.toInt(), secondaryAccent = 0xFF4E6B4C.toInt(), seed = 208),

        // 8 Architecture & Sanctuary Views
        IslamicWallpaperSpec("arch_nabawi_dawn", "Nabawi Green Dome", "Serene dawn silhouette", WallpaperCategory.ARCHITECTURE, artStyle = ProceduralArtStyle.ARCH_SILHOUETTE, colorTop = 0xFF1D4E56.toInt(), colorBottom = 0xFF0E2A2D.toInt(), accent = 0xFFF3D49B.toInt(), secondaryAccent = 0xFF2E7D67.toInt(), seed = 301),
        IslamicWallpaperSpec("arch_cordoba_gold", "Cordoba Arches", "Layered Andalusian glow", WallpaperCategory.ARCHITECTURE, artStyle = ProceduralArtStyle.ARCH_SILHOUETTE, colorTop = 0xFF5D2A24.toInt(), colorBottom = 0xFF240E0C.toInt(), accent = 0xFFE9BA73.toInt(), secondaryAccent = 0xFF9C4D3B.toInt(), seed = 302),
        IslamicWallpaperSpec("arch_fajr_horizon", "Fajr Horizon", "Soft rose-blue dawn mosque", WallpaperCategory.ARCHITECTURE, artStyle = ProceduralArtStyle.ARCH_SILHOUETTE, colorTop = 0xFF283C63.toInt(), colorBottom = 0xFFB87C6F.toInt(), accent = 0xFFFFE5B8.toInt(), secondaryAccent = 0xFF161E30.toInt(), seed = 303),
        IslamicWallpaperSpec("arch_maghrib_amber", "Maghrib Dusk", "Sunset minaret & clouds", WallpaperCategory.ARCHITECTURE, artStyle = ProceduralArtStyle.ARCH_SILHOUETTE, colorTop = 0xFF3E224A.toInt(), colorBottom = 0xFFC76D3C.toInt(), accent = 0xFFFFD88F.toInt(), secondaryAccent = 0xFF1A0F21.toInt(), seed = 304),
        IslamicWallpaperSpec("arch_lantern_ramadan", "Ramadan Lanterns", "Glowing courtyard bokeh", WallpaperCategory.ARCHITECTURE, artStyle = ProceduralArtStyle.LANTERN_BOKEH, colorTop = 0xFF112236.toInt(), colorBottom = 0xFF070E18.toInt(), accent = 0xFFF6C464.toInt(), secondaryAccent = 0xFF244366.toInt(), seed = 305),
        IslamicWallpaperSpec("arch_lantern_emerald", "Medina Evening", "Emerald lanterns & stars", WallpaperCategory.ARCHITECTURE, artStyle = ProceduralArtStyle.LANTERN_BOKEH, colorTop = 0xFF0B3126.toInt(), colorBottom = 0xFF041410.toInt(), accent = 0xFFEAC776.toInt(), secondaryAccent = 0xFF1C5C48.toInt(), seed = 306),
        IslamicWallpaperSpec("arch_pearl_mihrab", "Marble Mihrab", "Clean white sanctuary arch", WallpaperCategory.ARCHITECTURE, artStyle = ProceduralArtStyle.ARCH_SILHOUETTE, colorTop = 0xFFF1F0EB.toInt(), colorBottom = 0xFFD9D5C9.toInt(), accent = 0xFFA5854D.toInt(), secondaryAccent = 0xFF535D5B.toInt(), seed = 307),
        IslamicWallpaperSpec("arch_rose_dome", "Rose Gold Dome", "Warm dusk architectural calm", WallpaperCategory.ARCHITECTURE, artStyle = ProceduralArtStyle.LANTERN_BOKEH, colorTop = 0xFF472536.toInt(), colorBottom = 0xFF1E0E17.toInt(), accent = 0xFFF0C3A4.toInt(), secondaryAccent = 0xFF7A4158.toInt(), seed = 308),

        // 7 Night Sky & Crescent Series
        IslamicWallpaperSpec("sky_tahajjud_indigo", "Tahajjud Night", "Deep indigo crescent & stars", WallpaperCategory.NIGHT_SKY, artStyle = ProceduralArtStyle.CRESCENT_NIGHT, colorTop = 0xFF08142B.toInt(), colorBottom = 0xFF112C54.toInt(), accent = 0xFFF7E4B5.toInt(), secondaryAccent = 0xFF254D85.toInt(), seed = 401),
        IslamicWallpaperSpec("sky_hilal_obsidian", "New Hilal", "Minimal crescent on charcoal", WallpaperCategory.NIGHT_SKY, artStyle = ProceduralArtStyle.CRESCENT_NIGHT, colorTop = 0xFF0D0F14.toInt(), colorBottom = 0xFF1C212C.toInt(), accent = 0xFFE8CA83.toInt(), secondaryAccent = 0xFF394257.toInt(), seed = 402),
        IslamicWallpaperSpec("sky_eid_emerald", "Eid Moon", "Festive emerald night sky", WallpaperCategory.NIGHT_SKY, artStyle = ProceduralArtStyle.CRESCENT_NIGHT, colorTop = 0xFF061E19.toInt(), colorBottom = 0xFF0E4036.toInt(), accent = 0xFFF5D88E.toInt(), secondaryAccent = 0xFF1C6B5C.toInt(), seed = 403),
        IslamicWallpaperSpec("sky_qadr_aurora", "Laylatul Qadr", "Peaceful starlit sanctuary", WallpaperCategory.NIGHT_SKY, artStyle = ProceduralArtStyle.CRESCENT_NIGHT, colorTop = 0xFF090F24.toInt(), colorBottom = 0xFF1F3864.toInt(), accent = 0xFFE8F1FF.toInt(), secondaryAccent = 0xFF4267A8.toInt(), seed = 404),
        IslamicWallpaperSpec("sky_sahara_plum", "Twilight Sahara", "Velvet plum crescent dusk", WallpaperCategory.NIGHT_SKY, artStyle = ProceduralArtStyle.CRESCENT_NIGHT, colorTop = 0xFF1D112B.toInt(), colorBottom = 0xFF43234D.toInt(), accent = 0xFFF3C69D.toInt(), secondaryAccent = 0xFF703B75.toInt(), seed = 405),
        IslamicWallpaperSpec("sky_ocean_moon", "Silent Ocean", "Teal moonlit serenity", WallpaperCategory.NIGHT_SKY, artStyle = ProceduralArtStyle.CRESCENT_NIGHT, colorTop = 0xFF061D26.toInt(), colorBottom = 0xFF0E3E4F.toInt(), accent = 0xFFBCE6E6.toInt(), secondaryAccent = 0xFF1C687E.toInt(), seed = 406),
        IslamicWallpaperSpec("sky_golden_crescent", "Bronze Horizon", "Warm nocturnal crescent", WallpaperCategory.NIGHT_SKY, artStyle = ProceduralArtStyle.CRESCENT_NIGHT, colorTop = 0xFF1E1710.toInt(), colorBottom = 0xFF3E2E1C.toInt(), accent = 0xFFF0C674.toInt(), secondaryAccent = 0xFF75552E.toInt(), seed = 407)
    )
}

object IslamicWallpaperRenderer {

    fun loadBitmap(
        context: Context,
        spec: IslamicWallpaperSpec,
        width: Int = 1080,
        height: Int = 1920
    ): Bitmap {
        if (spec.drawableRes != null) {
            val opts = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeResource(context.resources, spec.drawableRes, opts)
            var sample = 1
            while (opts.outWidth / sample > width * 2 && opts.outHeight / sample > height * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeResource(context.resources, spec.drawableRes, decodeOpts)
                ?: Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        }

        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val w = width.toFloat()
        val h = height.toFloat()
        val rng = Random(spec.seed)

        // Base atmospheric gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w * 0.25f, h, spec.colorTop, spec.colorBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // Soft ambient top-center glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.26f, w * 0.85f,
                intArrayOf(adjustAlpha(spec.accent, 0.22f), adjustAlpha(spec.secondaryAccent, 0.12f), Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, glowPaint)

        when (spec.artStyle) {
            ProceduralArtStyle.STAR_LATTICE -> drawStarLattice(canvas, w, h, spec.accent, spec.secondaryAccent)
            ProceduralArtStyle.ZELLIJ_MOSAIC -> drawZellijMosaic(canvas, w, h, spec.accent, spec.secondaryAccent)
            ProceduralArtStyle.MASHRABIYA_GLOW -> drawMashrabiya(canvas, w, h, spec.accent, spec.secondaryAccent)
            ProceduralArtStyle.CALLIGRAPHY_MEDALLION -> drawCalligraphyMedallion(context, canvas, w, h, spec)
            ProceduralArtStyle.KISWAH_BAND -> drawKiswahBand(context, canvas, w, h, spec)
            ProceduralArtStyle.ARCH_SILHOUETTE -> drawArchSilhouette(canvas, w, h, spec)
            ProceduralArtStyle.CRESCENT_NIGHT -> drawCrescentNight(canvas, w, h, spec, rng)
            ProceduralArtStyle.LANTERN_BOKEH -> drawLanternBokeh(canvas, w, h, spec, rng)
            null -> Unit
        }
        return bmp
    }

    private fun drawStarLattice(c: Canvas, w: Float, h: Float, accent: Int, secondary: Int) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(accent, 0.34f)
            strokeWidth = w * 0.0045f
        }
        val fineStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(secondary, 0.55f)
            strokeWidth = w * 0.0025f
        }
        val cell = w / 3.8f
        val cols = (w / cell).toInt() + 2
        val rows = (h / cell).toInt() + 2
        for (r in -1..rows) {
            for (col in -1..cols) {
                val cx = col * cell + if (r % 2 == 0) 0f else cell * 0.5f
                val cy = r * cell
                c.drawPath(buildStarPath(cx, cy, cell * 0.44f, cell * 0.21f, 8), stroke)
                c.drawPath(buildStarPath(cx, cy, cell * 0.28f, cell * 0.14f, 8), fineStroke)
            }
        }
        // Focal centerpiece rosette
        val centerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w / 2f, h * 0.42f, w * 0.36f, adjustAlpha(accent, 0.16f), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        c.drawCircle(w / 2f, h * 0.42f, w * 0.36f, centerFill)
        val heroStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(accent, 0.78f)
            strokeWidth = w * 0.007f
        }
        c.drawPath(buildStarPath(w / 2f, h * 0.42f, w * 0.30f, w * 0.18f, 12), heroStroke)
        c.drawCircle(w / 2f, h * 0.42f, w * 0.11f, heroStroke)
    }

    private fun drawZellijMosaic(c: Canvas, w: Float, h: Float, accent: Int, secondary: Int) {
        val fillA = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(accent, 0.20f) }
        val fillB = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(secondary, 0.24f) }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(secondary, 0.55f)
            strokeWidth = w * 0.003f
        }
        val step = w / 5f
        var row = 0
        var y = 0f
        while (y < h + step) {
            var col = 0
            var x = if (row % 2 == 0) 0f else step * 0.5f
            while (x < w + step) {
                val p = buildStarPath(x, y, step * 0.45f, step * 0.25f, 8)
                c.drawPath(p, if ((row + col) % 2 == 0) fillA else fillB)
                c.drawPath(p, line)
                x += step
                col++
            }
            y += step * 0.86f
            row++
        }
    }

    private fun drawMashrabiya(c: Canvas, w: Float, h: Float, accent: Int, secondary: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(accent, 0.32f)
            strokeWidth = w * 0.005f
        }
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(accent, 0.40f) }
        val cell = w / 4.5f
        var y = -cell
        while (y < h + cell) {
            var x = -cell
            while (x < w + cell) {
                val diamond = Path().apply {
                    moveTo(x, y - cell * 0.5f)
                    lineTo(x + cell * 0.5f, y)
                    lineTo(x, y + cell * 0.5f)
                    lineTo(x - cell * 0.5f, y)
                    close()
                }
                c.drawPath(diamond, p)
                c.drawCircle(x, y, cell * 0.14f, p)
                c.drawCircle(x, y, cell * 0.045f, dot)
                x += cell
            }
            y += cell
        }
        // Subtle radial light behind screen
        val light = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w * 0.5f, h * 0.38f, w * 0.6f, adjustAlpha(secondary, 0.32f), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        c.drawCircle(w * 0.5f, h * 0.38f, w * 0.6f, light)
    }

    private fun drawCalligraphyMedallion(context: Context, c: Canvas, w: Float, h: Float, spec: IslamicWallpaperSpec) {
        val cx = w / 2f
        val cy = h * 0.43f
        val outerR = w * 0.36f
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(spec.accent, 0.78f)
            strokeWidth = w * 0.006f
        }
        val softStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(spec.accent, 0.25f)
            strokeWidth = w * 0.003f
        }
        // Concentric ornate frames
        c.drawPath(buildStarPath(cx, cy, outerR * 1.15f, outerR * 0.96f, 16), softStroke)
        c.drawCircle(cx, cy, outerR, stroke)
        c.drawCircle(cx, cy, outerR * 0.92f, softStroke)

        // Subtle arch outline enclosing the medallion
        val arch = Path().apply {
            moveTo(w * 0.10f, h * 0.88f)
            lineTo(w * 0.10f, h * 0.34f)
            quadTo(w * 0.10f, h * 0.16f, cx, h * 0.11f)
            quadTo(w * 0.90f, h * 0.16f, w * 0.90f, h * 0.34f)
            lineTo(w * 0.90f, h * 0.88f)
        }
        c.drawPath(arch, softStroke)

        // Arabic Calligraphy
        val tf = runCatching { ResourcesCompat.getFont(context, R.font.amiri_quran) }.getOrNull()
            ?: runCatching { ResourcesCompat.getFont(context, R.font.amiri_bold) }.getOrNull()
            ?: Typeface.SERIF
        val text = spec.calligraphyText ?: "بِسْمِ ٱللَّهِ"
        val textSize = when {
            text.length > 22 -> w * 0.072f
            text.length > 14 -> w * 0.095f
            else -> w * 0.118f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.accent
            typeface = tf
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            setShadowLayer(w * 0.015f, 0f, w * 0.006f, Color.argb(110, 0, 0, 0))
        }
        c.drawText(text, cx, cy + textSize * 0.25f, textPaint)
    }

    private fun drawKiswahBand(context: Context, c: Canvas, w: Float, h: Float, spec: IslamicWallpaperSpec) {
        val bandTop = h * 0.34f
        val bandBottom = h * 0.54f
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(spec.accent, 0.85f)
            strokeWidth = w * 0.009f
        }
        val subtle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(spec.accent, 0.16f)
            strokeWidth = w * 0.0025f
        }
        // Woven vertical chevron texture
        var y = 0f
        while (y < h) {
            c.drawLine(0f, y, w, y, subtle)
            y += h * 0.022f
        }
        // Gold Hizam belt borders
        c.drawLine(0f, bandTop, w, bandTop, linePaint)
        c.drawLine(0f, bandTop + h * 0.018f, w, bandTop + h * 0.018f, subtle.apply { color = adjustAlpha(spec.accent, 0.65f) })
        c.drawLine(0f, bandBottom, w, bandBottom, linePaint)
        c.drawLine(0f, bandBottom - h * 0.018f, w, bandBottom - h * 0.018f, subtle)

        // Centered emblem + calligraphy
        val tf = runCatching { ResourcesCompat.getFont(context, R.font.amiri_quran) }.getOrNull() ?: Typeface.SERIF
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.accent
            typeface = tf
            textSize = w * 0.105f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(spec.calligraphyText ?: "لَا إِلَٰهَ إِلَّا ٱللَّهُ", w / 2f, (bandTop + bandBottom) / 2f + w * 0.032f, textPaint)
    }

    private fun drawArchSilhouette(c: Canvas, w: Float, h: Float, spec: IslamicWallpaperSpec) {
        val cx = w / 2f
        // Glowing moon/sun disc behind dome
        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, h * 0.42f, w * 0.34f, adjustAlpha(spec.accent, 0.65f), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        c.drawCircle(cx, h * 0.42f, w * 0.34f, sunPaint)

        // Dome & twin minarets silhouette
        val sil = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(spec.secondaryAccent, 0.96f)
        }
        val baseTop = h * 0.68f
        c.drawRect(0f, baseTop, w, h, sil)
        val domePath = Path().apply {
            moveTo(cx - w * 0.28f, baseTop)
            cubicTo(cx - w * 0.28f, h * 0.50f, cx - w * 0.06f, h * 0.44f, cx, h * 0.40f)
            cubicTo(cx + w * 0.06f, h * 0.44f, cx + w * 0.28f, h * 0.50f, cx + w * 0.28f, baseTop)
            close()
        }
        c.drawPath(domePath, sil)
        // Twin minarets
        listOf(w * 0.16f, w * 0.84f).forEach { mx ->
            c.drawRect(mx - w * 0.032f, h * 0.44f, mx + w * 0.032f, baseTop, sil)
            val spire = Path().apply {
                moveTo(mx - w * 0.042f, h * 0.44f)
                lineTo(mx, h * 0.34f)
                lineTo(mx + w * 0.042f, h * 0.44f)
                close()
            }
            c.drawPath(spire, sil)
        }
        // Subtle crescent finial
        val finial = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.accent }
        c.drawCircle(cx, h * 0.37f, w * 0.022f, finial)

        // Framing arch foreground
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = adjustAlpha(spec.accent, 0.38f)
            strokeWidth = w * 0.008f
        }
        val arch = Path().apply {
            moveTo(w * 0.08f, h)
            lineTo(w * 0.08f, h * 0.28f)
            quadTo(w * 0.08f, h * 0.12f, cx, h * 0.07f)
            quadTo(w * 0.92f, h * 0.12f, w * 0.92f, h * 0.28f)
            lineTo(w * 0.92f, h)
        }
        c.drawPath(arch, frame)
    }

    private fun drawCrescentNight(c: Canvas, w: Float, h: Float, spec: IslamicWallpaperSpec, rng: Random) {
        // Twinkling starfield
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        repeat(85) {
            val sx = rng.nextFloat() * w
            val sy = rng.nextFloat() * h * 0.78f
            val r = w * (0.002f + rng.nextFloat() * 0.005f)
            starPaint.color = adjustAlpha(spec.accent, 0.25f + rng.nextFloat() * 0.65f)
            c.drawCircle(sx, sy, r, starPaint)
        }
        // Crisp luminous crescent moon
        val mx = w * 0.50f
        val my = h * 0.32f
        val mr = w * 0.18f
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(mx, my, mr * 2.4f, adjustAlpha(spec.accent, 0.24f), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        c.drawCircle(mx, my, mr * 2.4f, halo)

        val saveLayer = c.saveLayer(0f, 0f, w, h, null)
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.accent }
        c.drawCircle(mx, my, mr, moonPaint)
        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        }
        c.drawCircle(mx + mr * 0.38f, my - mr * 0.18f, mr * 0.84f, cutPaint)
        c.restoreToCount(saveLayer)

        // Subtle dunes horizon
        val dunePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(spec.secondaryAccent, 0.85f) }
        val dune = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.30f, h * 0.70f, w * 0.65f, h * 0.86f, w, h * 0.74f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        c.drawPath(dune, dunePaint)
    }

    private fun drawLanternBokeh(c: Canvas, w: Float, h: Float, spec: IslamicWallpaperSpec, rng: Random) {
        // Warm soft bokeh orbs
        repeat(24) {
            val bx = rng.nextFloat() * w
            val by = rng.nextFloat() * h
            val br = w * (0.04f + rng.nextFloat() * 0.13f)
            val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(bx, by, br, adjustAlpha(spec.accent, 0.16f), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            c.drawCircle(bx, by, br, bPaint)
        }
        // Hanging geometric Ramadan lanterns
        val cord = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(spec.accent, 0.75f)
            strokeWidth = w * 0.004f
        }
        val positions = listOf(Triple(0.24f, 0.24f, 0.075f), Triple(0.50f, 0.38f, 0.105f), Triple(0.76f, 0.20f, 0.070f))
        positions.forEach { (fx, fy, fr) ->
            val lx = w * fx
            val ly = h * fy
            val lr = w * fr
            c.drawLine(lx, 0f, lx, ly - lr * 0.9f, cord)
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(lx, ly, lr * 2.2f, adjustAlpha(spec.accent, 0.45f), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            c.drawCircle(lx, ly, lr * 2.2f, glow)
            val body = Path().apply {
                moveTo(lx, ly - lr * 1.1f)
                lineTo(lx + lr * 0.7f, ly - lr * 0.3f)
                lineTo(lx + lr * 0.52f, ly + lr * 0.85f)
                lineTo(lx, ly + lr * 1.25f)
                lineTo(lx - lr * 0.52f, ly + lr * 0.85f)
                lineTo(lx - lr * 0.7f, ly - lr * 0.3f)
                close()
            }
            c.drawPath(body, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(spec.secondaryAccent, 0.9f) })
            c.drawPath(body, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = spec.accent
                strokeWidth = w * 0.005f
            })
            c.drawOval(RectF(lx - lr * 0.28f, ly - lr * 0.28f, lx + lr * 0.28f, ly + lr * 0.45f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = adjustAlpha(spec.accent, 0.85f) })
        }
    }

    private fun buildStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float, points: Int): Path {
        val p = Path()
        val total = points * 2
        for (i in 0 until total) {
            val angle = (i * PI / points) - PI / 2.0
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        return p
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val a = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}

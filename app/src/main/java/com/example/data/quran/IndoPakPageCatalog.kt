package com.example.data.quran

import com.example.data.prefs.ArabicScript
import kotlin.math.roundToInt

/**
 * Exact 13-line Indo-Pak Mushaf catalog sourced from:
 * https://islamicstudies.info/quran/juz/{1..30}.pdf
 *
 * PDF inspection metrics:
 * - Total authentic Qur'an pages across Juz 1..30 = 847 (printed pp. 2..848; Juz 30 ends on index 29 / printed p. 848,
 *   excluding the 13 non-Qur'an appendix pages at indices 30..42 of 30.pdf).
 * - Uniform PDF MediaBox = [0, 0, 540, 756] (aspect ratio 540 / 756 = 5:7).
 */
object IndoPakPageCatalog {

    const val MIN_PAGE = 1
    const val TOTAL_PAGES = 847
    const val UTHMANI_TOTAL_PAGES = 604
    const val PDF_PAGE_ASPECT = 540f / 756f

    data class PageLocation(
        val globalPage: Int,
        val juz: Int,
        val pageIndexInJuz: Int,
        val juzPageCount: Int
    )

    /**
     * Exact Qur'an page count per Juz PDF (indices 0..29 correspond to Juz 1..30).
     * Juz 30 PDF has 43 total pages, of which only pages 0..29 (30 pages) are Qur'an + Dua Khatam.
     */
    val JUZ_PAGE_COUNTS = intArrayOf(
        27, 28, 28, 28, 28, 28, 28, 28, 28, 28,
        28, 28, 28, 28, 28, 28, 28, 28, 28, 26,
        28, 26, 28, 26, 30, 30, 30, 30, 32, 30
    )

    /**
     * Global 1-based start page for each Juz (1..30) in the 847-page 13-line Indo-Pak Mushaf.
     */
    val JUZ_START_PAGES = intArrayOf(
        1, 28, 56, 84, 112, 140, 168, 196, 224, 252,
        280, 308, 336, 364, 392, 420, 448, 476, 504, 532,
        558, 586, 612, 640, 666, 696, 726, 756, 786, 818
    )

    /**
     * Exact 114 Surah start pages in the 847-page 13-line Indo-Pak Mushaf,
     * verified directly against the 30 PDFs from https://islamicstudies.info/quran/juz/{1..30}.pdf
     * (1-based global index == printed PDF page number - 1).
     */
    val SURAH_START_PAGES = intArrayOf(
        1, 2, 67, 105, 146, 176, 208, 245, 259, 287,
        307, 327, 345, 354, 363, 371, 392, 407, 424, 434,
        448, 461, 476, 486, 500, 510, 524, 536, 551, 561,
        570, 576, 580, 594, 602, 610, 617, 627, 634, 646,
        658, 667, 676, 685, 690, 696, 703, 709, 715, 720,
        724, 728, 731, 735, 739, 744, 749, 756, 761, 765,
        769, 772, 774, 776, 779, 782, 786, 789, 793, 796,
        799, 802, 805, 807, 810, 812, 815, 818, 819, 821,
        823, 824, 825, 827, 828, 830, 831, 832, 833, 834,
        835, 836, 837, 837, 838, 838, 839, 839, 840, 841,
        842, 842, 843, 843, 843, 844, 844, 845, 845, 845,
        846, 846, 846, 847
    )

    /**
     * Exact 114 Surah start pages in the 604-page Madani/Uthmani Mushaf (sourced from quran.db).
     */
    private val UTHMANI_SURAH_START_PAGES = intArrayOf(
        1, 2, 50, 77, 106, 128, 151, 177, 187, 208,
        221, 235, 249, 255, 262, 267, 282, 293, 305, 312,
        322, 332, 342, 350, 359, 367, 377, 385, 396, 404,
        411, 415, 418, 428, 434, 440, 446, 453, 458, 467,
        477, 483, 489, 496, 499, 502, 507, 511, 515, 518,
        520, 523, 526, 528, 531, 534, 537, 542, 545, 549,
        551, 553, 554, 556, 558, 560, 562, 564, 566, 568,
        570, 572, 574, 575, 577, 578, 580, 582, 583, 585,
        586, 587, 587, 589, 590, 591, 591, 592, 593, 594,
        595, 595, 596, 596, 597, 597, 598, 598, 599, 599,
        600, 600, 601, 601, 601, 602, 602, 602, 603, 603,
        603, 604, 604, 604
    )

    private val UTHMANI_JUZ_START_PAGES = intArrayOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    fun totalPagesFor(script: ArabicScript): Int =
        if (script == ArabicScript.INDOPAK) TOTAL_PAGES else UTHMANI_TOTAL_PAGES

    /**
     * Indo-Pak 13-line Mushaf printed page numbers run 2..848 across the 847 authentic Qur'an pages
     * (internal PDF index 1..847 + offset 1 = exact printed number at top of every page).
     */
    const val INDOPAK_DISPLAY_OFFSET = 1

    fun displayOffsetFor(script: ArabicScript): Int =
        if (script == ArabicScript.INDOPAK) INDOPAK_DISPLAY_OFFSET else 0

    fun minDisplayPageFor(script: ArabicScript): Int =
        1 + displayOffsetFor(script)

    fun maxDisplayPageFor(script: ArabicScript): Int =
        totalPagesFor(script) + displayOffsetFor(script)

    fun displayPageNumber(internalPage: Int, script: ArabicScript): Int =
        internalPage.coerceIn(1, totalPagesFor(script)) + displayOffsetFor(script)

    fun internalPageFromDisplay(displayPage: Int, script: ArabicScript): Int =
        (displayPage - displayOffsetFor(script)).coerceIn(1, totalPagesFor(script))

    fun juzPdfUrl(juz: Int): String =
        "https://islamicstudies.info/quran/juz/${juz.coerceIn(1, 30)}.pdf"

    fun juzStartPage(juz: Int): Int =
        JUZ_START_PAGES[(juz.coerceIn(1, 30) - 1)]

    fun juzPageCount(juz: Int): Int =
        JUZ_PAGE_COUNTS[(juz.coerceIn(1, 30) - 1)]

    fun surahStartPage(surahId: Int): Int =
        SURAH_START_PAGES[(surahId.coerceIn(1, 114) - 1)]

    fun uthmaniSurahStartPage(surahId: Int): Int =
        UTHMANI_SURAH_START_PAGES[(surahId.coerceIn(1, 114) - 1)]

    fun juzForPage(globalPage: Int): Int {
        val clamped = globalPage.coerceIn(MIN_PAGE, TOTAL_PAGES)
        for (i in 29 downTo 0) {
            if (clamped >= JUZ_START_PAGES[i]) return i + 1
        }
        return 1
    }

    fun surahForPage(globalPage: Int): Int {
        val clamped = globalPage.coerceIn(MIN_PAGE, TOTAL_PAGES)
        for (i in 113 downTo 0) {
            if (clamped >= SURAH_START_PAGES[i]) return i + 1
        }
        return 1
    }

    fun locationForGlobalPage(globalPage: Int): PageLocation {
        val clamped = globalPage.coerceIn(MIN_PAGE, TOTAL_PAGES)
        val juz = juzForPage(clamped)
        val start = JUZ_START_PAGES[juz - 1]
        val count = JUZ_PAGE_COUNTS[juz - 1]
        val indexInJuz = (clamped - start).coerceIn(0, count - 1)
        return PageLocation(
            globalPage = clamped,
            juz = juz,
            pageIndexInJuz = indexInJuz,
            juzPageCount = count
        )
    }

    /**
     * Maps a 1..604 Madani/Uthmani page number to the corresponding page in the 1..847 Indo-Pak 13-line Mushaf.
     * Uses exact verified Surah and Juz anchor points so Surah openings never drift forward or backward.
     */
    fun uthmaniToIndoPakPage(
        uthmaniPage: Int,
        surahIdHint: Int? = null,
        juzHint: Int? = null
    ): Int {
        val safeUthmani = uthmaniPage.coerceIn(1, UTHMANI_TOTAL_PAGES)
        if (safeUthmani <= 1) return 1

        // Exact Surah start match takes precedence so entering any Surah (including Surah 15 at Juz 13/14 border)
        // lands on the exact page containing its ornamental Surah banner and opening ayah.
        if (surahIdHint in 1..114) {
            val idx = surahIdHint!! - 1
            if (safeUthmani == UTHMANI_SURAH_START_PAGES[idx]) {
                return SURAH_START_PAGES[idx]
            }
        }

        val juz = juzHint?.takeIf { it in 1..30 } ?: run {
            var found = 1
            for (i in 29 downTo 0) {
                if (safeUthmani >= UTHMANI_JUZ_START_PAGES[i]) {
                    found = i + 1
                    break
                }
            }
            found
        }
        val uStart = UTHMANI_JUZ_START_PAGES[juz - 1]
        val uEnd = if (juz < 30) UTHMANI_JUZ_START_PAGES[juz] - 1 else UTHMANI_TOTAL_PAGES
        val iStart = JUZ_START_PAGES[juz - 1]
        val iEnd = iStart + JUZ_PAGE_COUNTS[juz - 1] - 1

        if (safeUthmani == uStart && juz > 1) return iStart

        // Piecewise interpolation bounded by the nearest verified Surah anchors inside this Juz.
        var lowU = uStart
        var lowI = iStart
        var highU = uEnd
        var highI = iEnd
        for (i in 0 until 114) {
            val su = UTHMANI_SURAH_START_PAGES[i]
            val si = SURAH_START_PAGES[i]
            if (si !in iStart..iEnd) continue
            if (su == safeUthmani && (surahIdHint == null || surahIdHint == i + 1)) {
                return si
            }
            if (su < safeUthmani && su >= lowU) {
                lowU = su
                lowI = si
            } else if (su > safeUthmani && su <= highU) {
                highU = su
                highI = si
            }
        }

        val uSpan = (highU - lowU).coerceAtLeast(1)
        val fraction = ((safeUthmani - lowU).toDouble() / uSpan.toDouble()).coerceIn(0.0, 1.0)
        val mapped = lowI + (fraction * (highI - lowI)).roundToInt()
        return mapped.coerceIn(MIN_PAGE, TOTAL_PAGES)
    }

    /**
     * Maps a 1..847 Indo-Pak 13-line page number back to the nearest equivalent 1..604 Madani/Uthmani page.
     * Uses exact verified Surah and Juz anchors in reverse for tight round-trip alignment.
     */
    fun indoPakToUthmaniPage(indoPakPage: Int): Int {
        val clamped = indoPakPage.coerceIn(MIN_PAGE, TOTAL_PAGES)
        val loc = locationForGlobalPage(clamped)
        val uStart = UTHMANI_JUZ_START_PAGES[loc.juz - 1]
        val uEnd = if (loc.juz < 30) UTHMANI_JUZ_START_PAGES[loc.juz] - 1 else UTHMANI_TOTAL_PAGES
        val iStart = JUZ_START_PAGES[loc.juz - 1]
        val iEnd = iStart + loc.juzPageCount - 1

        var lowI = iStart
        var lowU = uStart
        var highI = iEnd
        var highU = uEnd
        for (i in 0 until 114) {
            val si = SURAH_START_PAGES[i]
            val su = UTHMANI_SURAH_START_PAGES[i]
            if (si !in iStart..iEnd) continue
            if (si == clamped) return su
            if (si < clamped && si >= lowI) {
                lowI = si
                lowU = su
            } else if (si > clamped && si <= highI) {
                highI = si
                highU = su
            }
        }

        val iSpan = (highI - lowI).coerceAtLeast(1)
        val fraction = ((clamped - lowI).toDouble() / iSpan.toDouble()).coerceIn(0.0, 1.0)
        val mapped = lowU + (fraction * (highU - lowU)).roundToInt()
        return mapped.coerceIn(1, UTHMANI_TOTAL_PAGES)
    }
}

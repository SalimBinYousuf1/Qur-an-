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
     * Exact 114 Surah start pages in the 847-page 13-line Indo-Pak Mushaf.
     */
    val SURAH_START_PAGES = intArrayOf(
        1, 2, 67, 105, 146, 177, 208, 245, 259, 288,
        307, 327, 346, 354, 364, 372, 393, 407, 424, 434,
        448, 461, 476, 487, 500, 510, 524, 537, 553, 562,
        570, 576, 580, 594, 602, 609, 617, 627, 634, 646,
        658, 668, 676, 686, 690, 696, 703, 709, 715, 719,
        723, 728, 732, 736, 740, 744, 749, 756, 761, 766,
        770, 772, 774, 777, 779, 782, 786, 790, 793, 796,
        799, 802, 805, 807, 810, 812, 815, 818, 820, 822,
        824, 825, 826, 828, 829, 830, 831, 832, 833, 835,
        836, 836, 837, 838, 838, 839, 840, 840, 841, 842,
        842, 843, 843, 844, 844, 845, 845, 845, 846, 846,
        846, 847, 847, 847
    )

    private val UTHMANI_JUZ_START_PAGES = intArrayOf(
        1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
        201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
        402, 422, 442, 462, 482, 502, 522, 542, 562, 582
    )

    fun totalPagesFor(script: ArabicScript): Int =
        if (script == ArabicScript.INDOPAK) TOTAL_PAGES else UTHMANI_TOTAL_PAGES

    /** Printed Indo-Pak Mushaf omits preface page 1, so authentic pages are numbered 2..848. */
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
     */
    fun uthmaniToIndoPakPage(
        uthmaniPage: Int,
        surahIdHint: Int? = null,
        juzHint: Int? = null
    ): Int {
        val safeUthmani = uthmaniPage.coerceIn(1, UTHMANI_TOTAL_PAGES)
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
        if (surahIdHint in 1..114) {
            val sStart = surahStartPage(surahIdHint!!)
            if (safeUthmani <= 1) return 1
            if (sStart in iStart..iEnd && safeUthmani == UTHMANI_JUZ_START_PAGES.getOrNull(juz - 1)) {
                return maxOf(iStart, sStart)
            }
        }

        val uSpan = (uEnd - uStart).coerceAtLeast(1)
        val fraction = ((safeUthmani - uStart).toDouble() / uSpan.toDouble()).coerceIn(0.0, 1.0)
        val mapped = iStart + (fraction * (iEnd - iStart)).roundToInt()
        return mapped.coerceIn(MIN_PAGE, TOTAL_PAGES)
    }

    /**
     * Maps a 1..847 Indo-Pak 13-line page number back to the nearest equivalent 1..604 Madani/Uthmani page.
     */
    fun indoPakToUthmaniPage(indoPakPage: Int): Int {
        val loc = locationForGlobalPage(indoPakPage)
        val uStart = UTHMANI_JUZ_START_PAGES[loc.juz - 1]
        val uEnd = if (loc.juz < 30) UTHMANI_JUZ_START_PAGES[loc.juz] - 1 else UTHMANI_TOTAL_PAGES
        val iSpan = (loc.juzPageCount - 1).coerceAtLeast(1)
        val fraction = (loc.pageIndexInJuz.toDouble() / iSpan.toDouble()).coerceIn(0.0, 1.0)
        val mapped = uStart + (fraction * (uEnd - uStart)).roundToInt()
        return mapped.coerceIn(1, UTHMANI_TOTAL_PAGES)
    }
}

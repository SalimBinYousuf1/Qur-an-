package com.example.domain.usecase

import java.time.LocalDate

object VerseOfTheDay {
    private const val TOTAL_AYAHS = 6236
    const val TWELVE_HOURS_MILLIS: Long = 12L * 60L * 60L * 1000L

    fun globalIndexForDate(date: LocalDate = LocalDate.now()): Int {
        val mod = date.dayOfYear % TOTAL_AYAHS
        return if (mod == 0) TOTAL_AYAHS else mod
    }

    /**
     * Discrete 12-hour bucket index derived from epoch milliseconds so every
     * 12 hours produces a fresh automatic Ayah & Hadith reflection.
     */
    fun bucketFor12Hours(nowMillis: Long = System.currentTimeMillis()): Long {
        if (nowMillis <= 0L) return 0L
        return nowMillis / TWELVE_HOURS_MILLIS
    }

    fun millisUntilNext12HourRotation(nowMillis: Long = System.currentTimeMillis()): Long {
        val safe = nowMillis.coerceAtLeast(0L)
        val remainder = safe % TWELVE_HOURS_MILLIS
        return (TWELVE_HOURS_MILLIS - remainder).coerceAtLeast(1_000L)
    }

    /**
     * Deterministic pseudo-random Ayah index in 1..6236 for a given 12-hour bucket.
     * Uses prime modular permutation (gcd(2909, 6236) = 1) so each 12h period
     * jumps across varied Surahs rather than stepping sequentially.
     */
    fun ayahIndexFor12HourBucket(bucket: Long): Int {
        val nonNeg = ((bucket % TOTAL_AYAHS) + TOTAL_AYAHS) % TOTAL_AYAHS
        val mixed = ((nonNeg * 2909L) + 173L) % TOTAL_AYAHS
        return mixed.toInt() + 1
    }

    fun hadithIndexFor12HourBucket(bucket: Long, poolSize: Int): Int {
        if (poolSize <= 1) return 0
        val nonNeg = ((bucket % poolSize) + poolSize) % poolSize
        val mixed = ((nonNeg * 7L) + 3L) % poolSize
        return mixed.toInt()
    }
}

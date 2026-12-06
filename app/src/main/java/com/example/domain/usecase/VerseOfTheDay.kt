package com.example.domain.usecase

import java.time.LocalDate

object VerseOfTheDay {
    private const val TOTAL_AYAHS = 6236

    fun globalIndexForDate(date: LocalDate = LocalDate.now()): Int {
        val mod = date.dayOfYear % TOTAL_AYAHS
        return if (mod == 0) TOTAL_AYAHS else mod
    }
}

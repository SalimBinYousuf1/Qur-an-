package com.example.domain.usecase

import java.time.LocalDate
import kotlin.math.ceil

data class KhatamProgressUpdate(
    val pagesReadToday: Int,
    val lastReadDateKey: String,
    val readingStreakDays: Int
)

object KhatamPlanner {
    val PRESET_TARGET_DAYS = listOf(15, 30, 60, 90)

    fun pagesPerDayForTarget(targetDays: Int, totalPages: Int = 604): Int {
        val safeDays = targetDays.coerceIn(1, 365)
        val safeTotal = totalPages.coerceAtLeast(1)
        return ceil(safeTotal.toDouble() / safeDays.toDouble()).toInt().coerceAtLeast(1)
    }

    fun estimatedDaysRemaining(
        remainingPages: Int,
        dailyGoal: Int
    ): Int {
        if (remainingPages <= 0) return 0
        val safeGoal = dailyGoal.coerceAtLeast(1)
        return ceil(remainingPages.toDouble() / safeGoal.toDouble()).toInt().coerceAtLeast(1)
    }

    fun dailyProgressFraction(pagesReadToday: Int, dailyGoal: Int): Float {
        if (dailyGoal <= 0) return 0f
        return (pagesReadToday.coerceAtLeast(0).toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
    }

    fun effectivePagesReadToday(
        storedPagesToday: Int,
        lastReadDateKey: String,
        todayKey: String = LocalDate.now().toString()
    ): Int = if (lastReadDateKey == todayKey) storedPagesToday.coerceAtLeast(0) else 0

    fun effectiveStreakDays(
        storedStreak: Int,
        lastReadDateKey: String,
        todayKey: String = LocalDate.now().toString(),
        yesterdayKey: String = LocalDate.now().minusDays(1).toString()
    ): Int = when (lastReadDateKey) {
        todayKey, yesterdayKey -> storedStreak.coerceAtLeast(0)
        else -> 0
    }

    fun recordPageRead(
        storedPagesToday: Int,
        lastReadDateKey: String,
        storedStreak: Int,
        todayKey: String = LocalDate.now().toString(),
        yesterdayKey: String = LocalDate.now().minusDays(1).toString()
    ): KhatamProgressUpdate {
        return when (lastReadDateKey) {
            todayKey -> KhatamProgressUpdate(
                pagesReadToday = storedPagesToday.coerceAtLeast(0) + 1,
                lastReadDateKey = todayKey,
                readingStreakDays = storedStreak.coerceAtLeast(1)
            )
            yesterdayKey -> KhatamProgressUpdate(
                pagesReadToday = 1,
                lastReadDateKey = todayKey,
                readingStreakDays = storedStreak.coerceAtLeast(0) + 1
            )
            else -> KhatamProgressUpdate(
                pagesReadToday = 1,
                lastReadDateKey = todayKey,
                readingStreakDays = 1
            )
        }
    }
}

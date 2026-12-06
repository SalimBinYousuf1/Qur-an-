package com.example.data.quran

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        AyahBoxEntity::class,
        PageEntity::class,
        JuzEntity::class,
        TranslationAyahEntity::class,
        CityEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun surahDao(): SurahDao
    abstract fun ayahDao(): AyahDao
    abstract fun pageDao(): PageDao
    abstract fun cityDao(): CityDao
    abstract fun searchDao(): SearchDao

    companion object {
        fun create(context: Context): QuranDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                QuranDatabase::class.java,
                "quran.db"
            )
                .createFromAsset("quran.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}

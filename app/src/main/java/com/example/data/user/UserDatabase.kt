package com.example.data.user

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "bookmark",
    indices = [
        Index(value = ["ayahGlobalIndex"], unique = true)
    ]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ayahGlobalIndex: Int?, // null for page-level bookmark
    val page: Int,
    val surahId: Int,
    val ayahNumber: Int?,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "note",
    indices = [Index(value = ["ayahGlobalIndex"], unique = true)]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ayahGlobalIndex: Int,
    val surahId: Int,
    val ayahNumber: Int,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val id: Int = 1,
    val lastAyahGlobalIndex: Int,
    val lastPage: Int,
    val lastSurahId: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class DownloadKind {
    AUDIO, TRANSLATION, TAFSIR, HD_PAGES
}

enum class DownloadStatus {
    PENDING, DOWNLOADING, PAUSED, COMPLETED, FAILED
}

@Entity(
    tableName = "download",
    indices = [Index(value = ["kind", "packId"], unique = true)]
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val packId: String,
    val title: String,
    val path: String,
    val sizeBytes: Long,
    val sha256: String,
    val status: String,
    val progressPercent: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloaded_translation_ayah",
    primaryKeys = ["translationId", "ayahGlobalIndex"]
)
data class DownloadedTranslationAyahEntity(
    val translationId: String,
    val ayahGlobalIndex: Int,
    val text: String
)

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmark ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmark ORDER BY createdAt DESC")
    suspend fun getAll(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmark WHERE page = :page AND ayahGlobalIndex IS NULL LIMIT 1")
    suspend fun getPageBookmark(page: Int): BookmarkEntity?

    @Query("SELECT * FROM bookmark WHERE ayahGlobalIndex = :ayahGlobalIndex LIMIT 1")
    suspend fun getAyahBookmark(ayahGlobalIndex: Int): BookmarkEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM bookmark WHERE page = :page AND ayahGlobalIndex IS NULL)")
    fun observePageBookmarked(page: Int): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmark WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmark WHERE page = :page AND ayahGlobalIndex IS NULL")
    suspend fun deletePageBookmark(page: Int)

    @Query("DELETE FROM bookmark WHERE ayahGlobalIndex = :ayahGlobalIndex")
    suspend fun deleteAyahBookmark(ayahGlobalIndex: Int)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM note ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM note ORDER BY updatedAt DESC")
    suspend fun getAll(): List<NoteEntity>

    @Query("SELECT * FROM note WHERE ayahGlobalIndex = :ayahGlobalIndex LIMIT 1")
    suspend fun getByAyah(ayahGlobalIndex: Int): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity): Long

    @Query("DELETE FROM note WHERE ayahGlobalIndex = :ayahGlobalIndex")
    suspend fun deleteByAyah(ayahGlobalIndex: Int)

    @Query("DELETE FROM note WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM progress WHERE id = 1")
    fun observe(): Flow<ProgressEntity?>

    @Query("SELECT * FROM progress WHERE id = 1")
    suspend fun get(): ProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(progress: ProgressEntity)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM download ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM download ORDER BY updatedAt DESC")
    suspend fun getAll(): List<DownloadEntity>

    @Query("SELECT * FROM download WHERE kind = :kind ORDER BY updatedAt DESC")
    fun observeByKind(kind: String): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM download WHERE kind = :kind AND packId = :packId LIMIT 1")
    suspend fun get(kind: String, packId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(download: DownloadEntity)

    @Query("DELETE FROM download WHERE kind = :kind AND packId = :packId")
    suspend fun delete(kind: String, packId: String)

    @Query("DELETE FROM download WHERE kind = :kind")
    suspend fun deleteAllOfKind(kind: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslationAyahs(rows: List<DownloadedTranslationAyahEntity>)

    @Query("SELECT text FROM downloaded_translation_ayah WHERE translationId = :translationId AND ayahGlobalIndex = :globalIndex LIMIT 1")
    suspend fun getDownloadedTranslationForAyah(translationId: String, globalIndex: Int): String?

    @Query("SELECT ayahGlobalIndex, text FROM downloaded_translation_ayah WHERE translationId = :translationId")
    suspend fun getAllDownloadedTranslationForPack(translationId: String): List<TranslationPair>

    @Query("SELECT ayahGlobalIndex, text FROM downloaded_translation_ayah WHERE translationId = :translationId AND ayahGlobalIndex IN (:globalIndices)")
    suspend fun getDownloadedForIndices(translationId: String, globalIndices: List<Int>): List<TranslationPair>

    @Query("SELECT * FROM downloaded_translation_ayah WHERE translationId = :translationId AND text LIKE '%' || :query || '%' ORDER BY ayahGlobalIndex ASC LIMIT :limit OFFSET :offset")
    suspend fun searchDownloadedTranslation(translationId: String, query: String, limit: Int, offset: Int): List<DownloadedTranslationAyahEntity>

    @Query(
        """
        SELECT dta.* FROM downloaded_translation_ayah dta
        INNER JOIN download d ON d.packId = dta.translationId AND d.kind = 'TAFSIR' AND d.status = 'COMPLETED'
        WHERE (:packId IS NULL OR dta.translationId = :packId)
          AND dta.text LIKE '%' || :query || '%'
        ORDER BY dta.ayahGlobalIndex ASC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun searchDownloadedTafsirs(packId: String?, query: String, limit: Int, offset: Int): List<DownloadedTranslationAyahEntity>

    @Query("DELETE FROM downloaded_translation_ayah WHERE translationId = :translationId")
    suspend fun deleteTranslationPack(translationId: String)

    @Query("DELETE FROM downloaded_translation_ayah")
    suspend fun clearAllDownloadedTranslationAyahs()
}

data class TranslationPair(
    val ayahGlobalIndex: Int,
    val text: String
)

@Database(
    entities = [
        BookmarkEntity::class,
        NoteEntity::class,
        ProgressEntity::class,
        DownloadEntity::class,
        DownloadedTranslationAyahEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun noteDao(): NoteDao
    abstract fun progressDao(): ProgressDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        fun create(context: Context): UserDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                UserDatabase::class.java,
                "user.db"
            ).build()
        }
    }
}

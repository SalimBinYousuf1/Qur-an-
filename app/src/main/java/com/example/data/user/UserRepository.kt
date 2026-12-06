package com.example.data.user

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class UserRepository(private val db: UserDatabase) {
    fun observeBookmarks(): Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    fun observeNotes(): Flow<List<NoteEntity>> = db.noteDao().observeAll()
    fun observeProgress(): Flow<ProgressEntity?> = db.progressDao().observe()
    fun observePageBookmarked(page: Int): Flow<Boolean> = db.bookmarkDao().observePageBookmarked(page)

    suspend fun getProgress(): ProgressEntity? = db.progressDao().get()

    suspend fun saveProgress(ayahGlobalIndex: Int, page: Int, surahId: Int) {
        db.progressDao().save(
            ProgressEntity(
                id = 1,
                lastAyahGlobalIndex = ayahGlobalIndex,
                lastPage = page,
                lastSurahId = surahId,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun isPageBookmarked(page: Int): Boolean = db.bookmarkDao().getPageBookmark(page) != null

    suspend fun isAyahBookmarked(ayahGlobalIndex: Int): Boolean =
        db.bookmarkDao().getAyahBookmark(ayahGlobalIndex) != null

    /** Returns true if bookmark was added, false if removed. */
    suspend fun togglePageBookmark(page: Int, surahId: Int): Boolean {
        val existing = db.bookmarkDao().getPageBookmark(page)
        return if (existing != null) {
            db.bookmarkDao().deleteById(existing.id)
            false
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(
                    ayahGlobalIndex = null,
                    page = page,
                    surahId = surahId,
                    ayahNumber = null
                )
            )
            true
        }
    }

    /** Returns true if bookmark was added, false if removed. */
    suspend fun toggleAyahBookmark(ayahGlobalIndex: Int, page: Int, surahId: Int, ayahNumber: Int): Boolean {
        val existing = db.bookmarkDao().getAyahBookmark(ayahGlobalIndex)
        return if (existing != null) {
            db.bookmarkDao().deleteById(existing.id)
            false
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(
                    ayahGlobalIndex = ayahGlobalIndex,
                    page = page,
                    surahId = surahId,
                    ayahNumber = ayahNumber
                )
            )
            true
        }
    }

    suspend fun deleteBookmark(bookmark: BookmarkEntity) {
        db.bookmarkDao().deleteById(bookmark.id)
    }

    suspend fun restoreBookmark(bookmark: BookmarkEntity) {
        db.bookmarkDao().insert(bookmark.copy(id = 0))
    }

    suspend fun getNoteForAyah(ayahGlobalIndex: Int): NoteEntity? = db.noteDao().getByAyah(ayahGlobalIndex)

    suspend fun saveNote(ayahGlobalIndex: Int, surahId: Int, ayahNumber: Int, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            db.noteDao().deleteByAyah(ayahGlobalIndex)
            return
        }
        val existing = db.noteDao().getByAyah(ayahGlobalIndex)
        val now = System.currentTimeMillis()
        db.noteDao().upsert(
            NoteEntity(
                id = existing?.id ?: 0,
                ayahGlobalIndex = ayahGlobalIndex,
                surahId = surahId,
                ayahNumber = ayahNumber,
                text = trimmed,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun deleteNoteByAyah(ayahGlobalIndex: Int) {
        db.noteDao().deleteByAyah(ayahGlobalIndex)
    }

    suspend fun exportBackupJson(): String {
        val bookmarks = db.bookmarkDao().getAll()
        val notes = db.noteDao().getAll()
        val progress = db.progressDao().get()

        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val bmArray = JSONArray()
        bookmarks.forEach { b ->
            bmArray.put(JSONObject().apply {
                if (b.ayahGlobalIndex != null) put("ayahGlobalIndex", b.ayahGlobalIndex)
                put("page", b.page)
                put("surahId", b.surahId)
                if (b.ayahNumber != null) put("ayahNumber", b.ayahNumber)
                put("createdAt", b.createdAt)
            })
        }
        root.put("bookmarks", bmArray)

        val noteArray = JSONArray()
        notes.forEach { n ->
            noteArray.put(JSONObject().apply {
                put("ayahGlobalIndex", n.ayahGlobalIndex)
                put("surahId", n.surahId)
                put("ayahNumber", n.ayahNumber)
                put("text", n.text)
                put("createdAt", n.createdAt)
                put("updatedAt", n.updatedAt)
            })
        }
        root.put("notes", noteArray)

        if (progress != null) {
            root.put("progress", JSONObject().apply {
                put("lastAyahGlobalIndex", progress.lastAyahGlobalIndex)
                put("lastPage", progress.lastPage)
                put("lastSurahId", progress.lastSurahId)
                put("updatedAt", progress.updatedAt)
            })
        }
        return root.toString(2)
    }

    suspend fun importBackupJson(jsonText: String): Int {
        val root = JSONObject(jsonText)
        var importedCount = 0

        val bmArray = root.optJSONArray("bookmarks")
        if (bmArray != null) {
            for (i in 0 until bmArray.length()) {
                val obj = bmArray.getJSONObject(i)
                val ayahGlobal = if (obj.has("ayahGlobalIndex")) obj.getInt("ayahGlobalIndex") else null
                val ayahNum = if (obj.has("ayahNumber")) obj.getInt("ayahNumber") else null
                val page = obj.getInt("page")
                val surahId = obj.getInt("surahId")
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                if (ayahGlobal != null) {
                    if (db.bookmarkDao().getAyahBookmark(ayahGlobal) == null) {
                        db.bookmarkDao().insert(
                            BookmarkEntity(
                                ayahGlobalIndex = ayahGlobal,
                                page = page,
                                surahId = surahId,
                                ayahNumber = ayahNum,
                                createdAt = createdAt
                            )
                        )
                        importedCount++
                    }
                } else if (db.bookmarkDao().getPageBookmark(page) == null) {
                    db.bookmarkDao().insert(
                        BookmarkEntity(
                            ayahGlobalIndex = null,
                            page = page,
                            surahId = surahId,
                            ayahNumber = null,
                            createdAt = createdAt
                        )
                    )
                    importedCount++
                }
            }
        }

        val noteArray = root.optJSONArray("notes")
        if (noteArray != null) {
            for (i in 0 until noteArray.length()) {
                val obj = noteArray.getJSONObject(i)
                val ayahGlobal = obj.getInt("ayahGlobalIndex")
                val text = obj.getString("text")
                if (text.isNotBlank()) {
                    saveNote(
                        ayahGlobalIndex = ayahGlobal,
                        surahId = obj.getInt("surahId"),
                        ayahNumber = obj.getInt("ayahNumber"),
                        text = text
                    )
                    importedCount++
                }
            }
        }

        val progressObj = root.optJSONObject("progress")
        if (progressObj != null) {
            saveProgress(
                ayahGlobalIndex = progressObj.getInt("lastAyahGlobalIndex"),
                page = progressObj.getInt("lastPage"),
                surahId = progressObj.getInt("lastSurahId")
            )
        }
        return importedCount
    }
}

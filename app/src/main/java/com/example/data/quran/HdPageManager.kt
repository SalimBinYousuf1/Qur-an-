package com.example.data.quran

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Manages 1920x3106 Ultra HD Madani Mushaf PNG pages cached locally under filesDir/hd_pages.
 * Bundled 1024x1656 assets always render immediately offline with zero wait, while HD pages
 * upgrade seamlessly on-demand and can also be downloaded in bulk for offline viewing.
 */
class HdPageManager(private val context: Context) {

    companion object {
        const val TOTAL_PAGES = 604
        const val HD_PACK_ID = "hd_mushaf_pages"
        private const val MIN_VALID_PNG_BYTES = 4096L

        fun hdPageUrl(page: Int): String =
            "https://files.quran.app/hafs/madani/width_1920/page${page.coerceIn(1, TOTAL_PAGES).toString().padStart(3, '0')}.png"

        fun hasPngMagicHeader(bytes: ByteArray): Boolean =
            bytes.size >= 8 &&
                bytes[0] == 0x89.toByte() &&
                bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() &&
                bytes[3] == 0x47.toByte() &&
                bytes[4] == 0x0D.toByte() &&
                bytes[5] == 0x0A.toByte() &&
                bytes[6] == 0x1A.toByte() &&
                bytes[7] == 0x0A.toByte()
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightPages = ConcurrentHashMap.newKeySet<Int>()

    private val _cachedVersion = MutableStateFlow(0)
    val cachedVersion: StateFlow<Int> = _cachedVersion.asStateFlow()

    val hdDir: File
        get() = File(context.filesDir, "hd_pages").apply { mkdirs() }

    fun hdPageFile(page: Int): File =
        File(hdDir, "page${page.coerceIn(1, TOTAL_PAGES).toString().padStart(3, '0')}.png")

    fun cachedFileOrNull(page: Int): File? {
        if (page !in 1..TOTAL_PAGES) return null
        val file = hdPageFile(page)
        return if (file.exists() && file.length() >= MIN_VALID_PNG_BYTES) file else null
    }

    fun cachedCount(): Int {
        val dir = hdDir
        return dir.listFiles { f ->
            f.isFile && f.name.endsWith(".png") && f.length() >= MIN_VALID_PNG_BYTES
        }?.size ?: 0
    }

    fun cachedSizeBytes(): Long {
        val dir = hdDir
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".png") }
            ?.sumOf { it.length() } ?: 0L
    }

    fun notifyCacheUpdated() {
        _cachedVersion.update { it + 1 }
    }

    fun ensurePageAndPrefetch(page: Int) {
        if (page !in 1..TOTAL_PAGES) return
        scope.launch {
            val targets = listOf(page, page + 1, page - 1, page + 2)
                .distinct()
                .filter { it in 1..TOTAL_PAGES }
            for (pg in targets) {
                if (cachedFileOrNull(pg) == null) {
                    downloadPageBlocking(pg)
                }
            }
        }
    }

    fun downloadPageBlocking(
        page: Int,
        registerCall: ((Call) -> Unit)? = null,
        unregisterCall: ((Call) -> Unit)? = null
    ): Boolean {
        if (page !in 1..TOTAL_PAGES) return false
        if (cachedFileOrNull(page) != null) return true
        if (!inFlightPages.add(page)) return cachedFileOrNull(page) != null

        val dest = hdPageFile(page)
        val tmp = File(hdDir, "${dest.name}.part")
        var call: Call? = null
        return try {
            hdDir.mkdirs()
            val req = Request.Builder()
                .url(hdPageUrl(page))
                .header("Accept", "image/png,*/*")
                .build()
            call = client.newCall(req)
            registerCall?.invoke(call)
            call.execute().use { resp ->
                if (!resp.isSuccessful) return false
                val body = resp.body ?: return false
                body.byteStream().use { input ->
                    val buffer = ByteArray(16 * 1024)
                    val firstRead = input.read(buffer)
                    if (firstRead < 8 || !hasPngMagicHeader(buffer)) {
                        return false
                    }
                    FileOutputStream(tmp).use { out ->
                        out.write(buffer, 0, firstRead)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            out.write(buffer, 0, read)
                        }
                        out.flush()
                    }
                }
                if (tmp.length() < MIN_VALID_PNG_BYTES) {
                    tmp.delete()
                    return false
                }
                if (dest.exists()) dest.delete()
                val renamed = tmp.renameTo(dest)
                if (renamed) {
                    notifyCacheUpdated()
                }
                renamed
            }
        } catch (_: Throwable) {
            tmp.delete()
            false
        } finally {
            call?.let { unregisterCall?.invoke(it) }
            inFlightPages.remove(page)
        }
    }

    fun clearAll() {
        runCatching {
            hdDir.deleteRecursively()
            hdDir.mkdirs()
        }
        notifyCacheUpdated()
    }
}

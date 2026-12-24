package com.svwb.cardlist.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class CardRepository(private val context: Context) {
    data class Table(val data: CardData, val version: CardVersion)
    data class RefreshResult(val table: Table, val source: String)

    private val prefs = context.getSharedPreferences("card_versions", Context.MODE_PRIVATE)
    private val bundledVersions by lazy {
        runCatching { parseVersions(context.assets.open(VERSION_FILE).use { it.readBytes() }) }
            .getOrDefault(emptyMap())
    }

    /** 旧版缓存没有版本信息，时间按 0 处理；同等数量优先使用已修复的新版内置表。 */
    suspend fun loadLocal(lang: Lang): Table? = withContext(Dispatchers.IO) {
        val bundled = bundledVersions[lang]
        val cached = runCatching {
            val bytes = cacheFile(lang).readFully()
            val digest = sha256(bytes)
            // 只有摘要一致才能沿用缓存时间，不能使用设备下载时间或 APK 构建时间。
            val updatedAt = if (prefs.getString("${lang.code}.sha256", null) == digest) {
                prefs.getLong("${lang.code}.updated_at", 0L)
            } else 0L
            val data = parseTable(lang, bytes)
            Table(data, CardVersion(data.count, updatedAt, digest))
        }.getOrNull()
        if (cached != null) {
            if (bundled != null && bundled.sha256 == cached.version.sha256 &&
                bundled.updatedAt > cached.version.updatedAt
            ) {
                // 旧缓存内容恰好与内置版一致时，沿用内置时间，而不是把版本退回 0。
                return@withContext Table(cached.data, bundled)
            }
            if (bundled == null || !bundled.shouldDownload(cached.version)) return@withContext cached
        }
        runCatching {
            val bytes = context.assets.open(fileName(lang)).use { it.readBytes() }
            val data = parseTable(lang, bytes)
            val digest = sha256(bytes)
            val version = bundled?.takeIf { it.sha256 == digest && it.count == data.count }
                ?: CardVersion(data.count, 0L, digest)
            Table(data, version)
        }.getOrNull() ?: cached
    }

    /** 一次请求取得两种语言的版本。没有可用版本时不下载卡表。 */
    suspend fun fetchVersions(): Map<Lang, CardVersion>? = withContext(Dispatchers.IO) {
        for (source in SOURCES) {
            val versions = runCatching {
                parseVersions(download(source.template.format(VERSION_FILE)))
            }.getOrNull() ?: continue
            return@withContext versions
        }
        null
    }

    suspend fun refresh(lang: Lang, remote: CardVersion): RefreshResult? =
        withContext(Dispatchers.IO) {
            for (source in SOURCES) {
                val url = source.template.format(fileName(lang))
                val bytes = runCatching { download(url) }.getOrNull() ?: continue
                // 镜像的卡表和版本文件可能还未同步，不能把旧内容标记为新版本。
                if (sha256(bytes) != remote.sha256) continue
                val data = runCatching { parseTable(lang, bytes) }.getOrNull() ?: continue
                if (data.count != remote.count) continue
                runCatching { writeCache(lang, bytes, remote) }
                return@withContext RefreshResult(Table(data, remote), source.name)
            }
            null
        }

    private fun parseVersions(bytes: ByteArray): Map<Lang, CardVersion> {
        val root = JSONObject(bytes.toString(Charsets.UTF_8))
        return Lang.entries.associateWith { lang ->
            val v = root.getJSONObject(lang.code)
            val version = CardVersion(v.getInt("count"), v.getLong("updated_at"), v.getString("sha256"))
            require(version.count > 0 && version.updatedAt > 0 && version.sha256.matches(Regex("[0-9a-f]{64}")))
            version
        }
    }

    private fun parseTable(lang: Lang, bytes: ByteArray): CardData =
        CardData.parse(lang, bytes.toString(Charsets.UTF_8)).also { require(it.cards.isNotEmpty()) }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    private fun download(url: String): ByteArray {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 30_000
            conn.useCaches = false
            conn.setRequestProperty("Accept-Encoding", "gzip")
            check(conn.responseCode == 200) { "HTTP ${conn.responseCode}" }
            val stream = if (conn.contentEncoding.equals("gzip", true)) {
                java.util.zip.GZIPInputStream(conn.inputStream)
            } else conn.inputStream
            return stream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    private fun writeCache(lang: Lang, bytes: ByteArray, version: CardVersion) {
        val cache = cacheFile(lang)
        val stream = cache.startWrite()
        try {
            stream.write(bytes)
            cache.finishWrite(stream)
        } catch (e: Exception) {
            cache.failWrite(stream)
            throw e
        }
        prefs.edit().putString("${lang.code}.sha256", version.sha256)
            .putLong("${lang.code}.updated_at", version.updatedAt).apply()
    }

    private fun cacheFile(lang: Lang) = AtomicFile(File(context.filesDir, fileName(lang)))
    private fun fileName(lang: Lang) = "cards_${lang.code}.json"

    private class Source(val name: String, val template: String)

    private companion object {
        const val VERSION_FILE = "version.json"
        const val REPO = "ice-b-114/shawdowvers-wb-cardlist"
        val SOURCES = listOf(
            Source("GitHub", "https://raw.githubusercontent.com/$REPO/main/data/%s"),
            Source("jsDelivr 镜像", "https://cdn.jsdelivr.net/gh/$REPO@main/data/%s"),
            Source("jsDelivr Fastly 镜像", "https://fastly.jsdelivr.net/gh/$REPO@main/data/%s"),
            Source("jsDelivr Gcore 镜像", "https://gcore.jsdelivr.net/gh/$REPO@main/data/%s"),
        )
    }
}

package com.github.damontecres.stashapp.util

import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.net.URI
import java.util.concurrent.TimeUnit

data class ResolvedScenePreview(
    val videoUrl: String,
    val isLocalStash: Boolean,
    val refererUrl: String? = null,
    val mimeType: String? = null,
)

/**
 * Resolves a playable video preview for StashDB/Discover scenes.
 * Local library scenes use the Stash server's built-in `/scene/<id>/preview` stream.
 * Remote scenes check their public studio page URLs for lightweight trailer/preview MP4/WebM/HLS streams.
 */
@OptIn(UnstableApi::class)
object DiscoverPreviewResolver {
    const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private const val MAX_CACHE_ENTRIES = 120
    private const val MAX_HTML_BYTES = 512 * 1024
    private const val MAX_URLS_TO_PROBE = 2

    private val AGGREGATOR_HOSTS =
        setOf(
            "theporndb.net",
            "iafd.com",
            "www.iafd.com",
            "imdb.com",
            "www.imdb.com",
            "indexxx.com",
            "www.indexxx.com",
            "stashdb.org",
            "www.stashdb.org",
            "fansdb.cc",
            "pmvstash.org",
        )

    private val META_TAG_REGEX =
        Regex(
            """<meta\s+[^>]*?(?:property|name)=["'](?:og:video(?::secure_url|:url)?|twitter:player:stream)["'][^>]*?content=["']([^"']+)["'][^>]*>|<meta\s+[^>]*?content=["']([^"']+)["'][^>]*?(?:property|name)=["'](?:og:video(?::secure_url|:url)?|twitter:player:stream)["'][^>]*>""",
            RegexOption.IGNORE_CASE,
        )

    private val JSON_LD_CONTENT_URL_REGEX =
        Regex(""""contentUrl"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)

    private val VIDEO_TAG_ATTR_REGEX =
        Regex(
            """<(?:video|source)\b[^>]*?\b(?:src|data-src|data-preview|data-video|data-trailer)=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        )

    private val DIRECT_MEDIA_URL_REGEX =
        Regex(
            """(?:https?:)?//[^\s"'<>\\]+\.(?:mp4|webm|m3u8)(?:\?[^\s"'<>\\]*)?""",
            RegexOption.IGNORE_CASE,
        )

    private val RELATIVE_MEDIA_URL_REGEX =
        Regex(
            """["'](/[^"'\s<>\\]+\.(?:mp4|webm|m3u8)(?:\?[^"'\s<>\\]*)?)["']""",
            RegexOption.IGNORE_CASE,
        )

    private data class CacheEntry(
        val preview: ResolvedScenePreview?,
    )

    private val cacheLock = Any()

    /** host -> normalized video URL -> scene keys that resolved to it (guarded by [cacheLock]). */
    private val genericByHost = HashMap<String, HashMap<String, HashSet<String>>>()

    private val SLUG_STOP_WORDS =
        setOf("scene", "scenes", "video", "videos", "watch", "movie", "movies", "update", "updates", "trailer", "trailers")
    private val cache =
        object : LinkedHashMap<String, CacheEntry>(MAX_CACHE_ENTRIES + 1, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CacheEntry>): Boolean =
                size > MAX_CACHE_ENTRIES
        }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient
            .Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    suspend fun resolvePreview(
        server: StashServer,
        scene: DiscoverScene,
    ): ResolvedScenePreview? {
        if (!scene.localSceneId.isNullOrBlank()) {
            val base = server.url.trimEnd('/')
            return ResolvedScenePreview(
                videoUrl = "$base/scene/${scene.localSceneId}/preview",
                isLocalStash = true,
                mimeType = MimeTypes.VIDEO_MP4,
            )
        }

        val cacheKey = "${scene.endpoint}:${scene.id}"
        synchronized(cacheLock) {
            cache[cacheKey]?.let { entry ->
                val cachedPreview = entry.preview
                if (cachedPreview == null || !isGenericLocked(cachedPreview)) return cachedPreview
                // Another scene from this site later resolved to the same video, so it's a site-wide promo; re-check
                cache.remove(cacheKey)
            }
        }

        val prioritized = prioritizeSceneUrls(scene.urls)
        if (prioritized.isEmpty()) {
            synchronized(cacheLock) { cache[cacheKey] = CacheEntry(null) }
            return null
        }

        val resolved =
            withContext(Dispatchers.IO) {
                var found: ResolvedScenePreview? = null
                for (candidatePageUrl in prioritized.take(MAX_URLS_TO_PROBE)) {
                    if (isDirectMediaUrl(candidatePageUrl)) {
                        found =
                            ResolvedScenePreview(
                                videoUrl = candidatePageUrl,
                                isLocalStash = false,
                                refererUrl = candidatePageUrl,
                                mimeType = guessMimeType(candidatePageUrl),
                            )
                        break
                    }
                    val fetched = fetchAndExtract(candidatePageUrl, cacheKey)
                    if (fetched != null) {
                        found = fetched
                        break
                    }
                }
                found
            }

        synchronized(cacheLock) {
            cache[cacheKey] = CacheEntry(resolved)
        }
        return resolved
    }

    private fun fetchAndExtract(
        pageUrl: String,
        sceneKey: String,
    ): ResolvedScenePreview? {
        return runCatching {
            val request =
                Request
                    .Builder()
                    .url(pageUrl)
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
                    .get()
                    .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body ?: return null
                val contentType = body.contentType()?.toString()?.lowercase().orEmpty()
                val finalUrl = response.request.url.toString()
                if (contentType.startsWith("video/") || contentType.contains("mpegurl")) {
                    return ResolvedScenePreview(
                        videoUrl = finalUrl,
                        isLocalStash = false,
                        refererUrl = finalUrl,
                        mimeType = guessMimeType(finalUrl) ?: MimeTypes.VIDEO_MP4,
                    )
                }
                if (contentType.isNotEmpty() && !contentType.contains("html") && !contentType.contains("text")) {
                    return null
                }
                // Landed on the homepage / an age gate instead of the scene page: any video there is site-wide
                if (isHomepageOrGateRedirect(pageUrl, finalUrl)) return null
                val html = readLimitedUtf8(body.byteStream())
                val candidates = extractPreviewCandidates(html, pageUrl)
                val host = hostOf(finalUrl) ?: hostOf(pageUrl) ?: return null
                val videoUrl =
                    synchronized(cacheLock) {
                        var chosen: String? = null
                        for (candidate in candidates) {
                            if (usedByOtherSceneLocked(host, candidate, sceneKey)) {
                                // Same video as another scene from this site = site-wide promo. Mark it so the
                                // other scene drops it too, then keep looking for a scene-specific one.
                                recordSelectionLocked(host, candidate, sceneKey)
                                continue
                            }
                            chosen = candidate
                            recordSelectionLocked(host, candidate, sceneKey)
                            break
                        }
                        chosen
                    } ?: return null
                ResolvedScenePreview(
                    videoUrl = videoUrl,
                    isLocalStash = false,
                    refererUrl = finalUrl,
                    mimeType = guessMimeType(videoUrl),
                )
            }
        }.getOrNull()
    }

    // ---- Site-wide ("generic") preview detection ----

    private fun hostOf(url: String): String? =
        runCatching { URI(url).host?.lowercase()?.removePrefix("www.") }.getOrNull()

    private fun normalizeVideoUrl(url: String): String = url.substringBefore('#').substringBefore('?').lowercase()

    /** A video is generic when two or more different scenes from the same site resolved to it. */
    private fun isGenericLocked(
        host: String,
        videoUrl: String,
    ): Boolean = (genericByHost[host]?.get(normalizeVideoUrl(videoUrl))?.size ?: 0) >= 2

    private fun isGenericLocked(preview: ResolvedScenePreview): Boolean {
        val host = preview.refererUrl?.let { hostOf(it) } ?: return false
        return isGenericLocked(host, preview.videoUrl)
    }

    private fun usedByOtherSceneLocked(
        host: String,
        videoUrl: String,
        sceneKey: String,
    ): Boolean = genericByHost[host]?.get(normalizeVideoUrl(videoUrl))?.any { it != sceneKey } == true

    private fun recordSelectionLocked(
        host: String,
        videoUrl: String,
        sceneKey: String,
    ) {
        genericByHost
            .getOrPut(host) { HashMap() }
            .getOrPut(normalizeVideoUrl(videoUrl)) { HashSet() }
            .add(sceneKey)
    }

    internal fun isHomepageOrGateRedirect(
        originalUrl: String,
        finalUrl: String,
    ): Boolean {
        val origPath = runCatching { URI(originalUrl).path }.getOrNull().orEmpty().trimEnd('/')
        val finalPath = runCatching { URI(finalUrl).path }.getOrNull().orEmpty().trimEnd('/')
        if (origPath.isEmpty()) return false
        if (finalPath.isEmpty()) return true
        if (finalPath.equals(origPath, ignoreCase = true)) return false
        val lower = finalPath.lowercase()
        return listOf("age", "verify", "enter", "disclaimer", "warning").any { it in lower } && finalPath.length < origPath.length
    }

    /** Tokens identifying a specific scene from its page URL: long numeric ids and distinctive slug words. */
    internal fun sceneTokens(pageUrl: String): Pair<List<String>, List<String>> {
        val path = runCatching { URI(pageUrl).path }.getOrNull().orEmpty().lowercase()
        val parts = path.split('/', '-', '_', '.').filter { it.isNotBlank() }
        val ids = parts.filter { p -> p.length >= 4 && p.all { it.isDigit() } }.distinct()
        val words =
            parts
                .filter { p -> p.length >= 5 && p.all { it.isLetter() } && p !in SLUG_STOP_WORDS }
                .distinct()
        return ids to words
    }

    private fun sceneSpecificBonus(
        candidateUrl: String,
        pageUrl: String,
    ): Int {
        val (ids, words) = sceneTokens(pageUrl)
        val lower = candidateUrl.lowercase()
        if (ids.any { it in lower }) return 150
        if (words.count { it in lower } >= 2) return 90
        return 0
    }

    private fun readLimitedUtf8(input: java.io.InputStream): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < MAX_HTML_BYTES) {
            val read = input.read(buf, 0, minOf(buf.size, MAX_HTML_BYTES - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toString(Charsets.UTF_8.name())
    }

    internal fun prioritizeSceneUrls(urls: List<String>): List<String> {
        val valid =
            urls
                .mapNotNull { raw ->
                    val trimmed = raw.trim()
                    if (trimmed.isEmpty()) return@mapNotNull null
                    val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return@mapNotNull null
                    val scheme = parsed.scheme?.lowercase()
                    if (scheme != "http" && scheme != "https") return@mapNotNull null
                    trimmed
                }.distinct()

        return valid.sortedBy { url ->
            val host = runCatching { URI(url).host?.lowercase().orEmpty() }.getOrDefault("")
            val isAggregator =
                AGGREGATOR_HOSTS.any { agg -> host == agg || host.endsWith(".$agg") }
            if (isAggregator) 1 else 0
        }
    }

    internal fun extractPreviewVideoUrl(
        html: String,
        pageUrl: String,
    ): String? = extractPreviewCandidates(html, pageUrl).firstOrNull()

    /** All plausible preview URLs on the page, best first. Scene-specific URLs outrank site-wide promos. */
    internal fun extractPreviewCandidates(
        html: String,
        pageUrl: String,
    ): List<String> {
        val unescaped =
            html
                .replace("\\/", "/")
                .replace("\\u002F", "/", ignoreCase = true)
                .replace("&amp;", "&")

        val baseUri = runCatching { URI(pageUrl) }.getOrNull() ?: return emptyList()
        val scoredCandidates = linkedMapOf<String, Int>()

        fun addCandidate(
            raw: String?,
            fromMetaOrTag: Boolean,
        ) {
            val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return
            val resolved =
                runCatching {
                    val uri =
                        if (trimmed.startsWith("//")) {
                            URI("${baseUri.scheme}:$trimmed")
                        } else {
                            baseUri.resolve(trimmed)
                        }
                    val scheme = uri.scheme?.lowercase()
                    if (scheme != "http" && scheme != "https") null else uri.toString()
                }.getOrNull() ?: return

            if (!fromMetaOrTag && !isDirectMediaUrl(resolved)) return
            val score = scorePreviewCandidate(resolved, fromMetaOrTag) + sceneSpecificBonus(resolved, pageUrl)
            val prev = scoredCandidates[resolved]
            if (prev == null || score > prev) {
                scoredCandidates[resolved] = score
            }
        }

        META_TAG_REGEX.findAll(unescaped).forEach { m ->
            val candidate = m.groupValues[1].ifBlank { m.groupValues[2] }
            addCandidate(candidate, fromMetaOrTag = true)
        }
        JSON_LD_CONTENT_URL_REGEX.findAll(unescaped).forEach { m ->
            addCandidate(m.groupValues[1], fromMetaOrTag = true)
        }
        VIDEO_TAG_ATTR_REGEX.findAll(unescaped).forEach { m ->
            addCandidate(m.groupValues[1], fromMetaOrTag = true)
        }
        DIRECT_MEDIA_URL_REGEX.findAll(unescaped).forEach { m ->
            addCandidate(m.value, fromMetaOrTag = false)
        }
        RELATIVE_MEDIA_URL_REGEX.findAll(unescaped).forEach { m ->
            addCandidate(m.groupValues[1], fromMetaOrTag = false)
        }

        return scoredCandidates.entries
            .filter { it.value > -50 }
            .sortedByDescending { it.value }
            .map { it.key }
    }

    internal fun scorePreviewCandidate(
        url: String,
        fromMetaOrTag: Boolean,
    ): Int {
        val lower = url.lowercase()
        var score = 0

        if (listOf("1min", "preview", "trailer", "teaser", "sample", "clip", "promo", "://pp.").any { it in lower }) {
            score += 120
        }
        if (fromMetaOrTag) {
            score += 60
        }

        val path = lower.substringBefore('?').substringBefore('#')
        score +=
            when {
                path.endsWith(".mp4") -> 50
                path.endsWith(".webm") -> 35
                path.endsWith(".m3u8") -> 10
                else -> 0
            }

        score +=
            when {
                "480p" in lower || "540p" in lower -> 45
                "720p" in lower -> 40
                "360p" in lower -> 25
                "1080p" in lower -> 10
                "240p" in lower || "144p" in lower -> 5
                "2160p" in lower || "4k" in lower -> -25
                else -> 0
            }

        if (listOf("full_mp4", "full-mp4", "full.mp4", "d=attachment", "/download").any { it in lower }) {
            score -= 80
        }
        if (listOf("logo", "banner", "advert", "upsell").any { it in lower }) {
            score -= 100
        }

        return score
    }

    internal fun guessMimeType(url: String): String? {
        val path = url.lowercase().substringBefore('?').substringBefore('#')
        return when {
            path.endsWith(".mp4") -> MimeTypes.VIDEO_MP4
            path.endsWith(".webm") -> MimeTypes.VIDEO_WEBM
            path.endsWith(".m3u8") -> MimeTypes.APPLICATION_M3U8
            else -> null
        }
    }

    private fun isDirectMediaUrl(url: String): Boolean {
        val path = url.lowercase().substringBefore('?').substringBefore('#')
        return path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".m3u8")
    }

    internal fun clearCacheForTest() {
        synchronized(cacheLock) {
            cache.clear()
            genericByHost.clear()
        }
    }
}

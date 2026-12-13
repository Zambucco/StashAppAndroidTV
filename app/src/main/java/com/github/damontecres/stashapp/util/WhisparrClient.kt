package com.github.damontecres.stashapp.util

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.DecodeSequenceMode
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeToSequence
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.io.InputStream
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class WhisparrConfig(
    val url: String,
    val apiKey: String,
    val defaultProfileId: Int? = null,
    val defaultRootFolder: String? = null,
    val fromStashUiPlugin: Boolean = false,
)

data class WhisparrProfile(
    val id: Int,
    val name: String,
)

data class WhisparrRootFolder(
    val id: Int,
    val path: String,
    val freeSpaceBytes: Long? = null,
)

enum class WhisparrSceneStatus {
    UNKNOWN,
    NOT_IN_WHISPARR,
    MONITORED,
    HAS_FILE,
    UNMONITORED,
    ;

    val isInWhisparr: Boolean
        get() = this == MONITORED || this == HAS_FILE || this == UNMONITORED
}

@Serializable
internal data class WhisparrMovieIndexEntry(
    val stashId: String? = null,
    val foreignId: String? = null,
    val hasFile: Boolean = false,
    val monitored: Boolean = false,
)

/** A scene parked in Whisparr's "download queue" (unmonitored, no file). */
data class WhisparrQueuedScene(
    val movieId: Int,
    val scene: DiscoverScene,
    val added: String? = null,
)

@Serializable
internal data class WhisparrQueueImageDto(
    val coverType: String? = null,
    val remoteUrl: String? = null,
    val url: String? = null,
)

@Serializable
internal data class WhisparrQueueMovieDto(
    val id: Int = 0,
    val title: String? = null,
    val stashId: String? = null,
    val foreignId: String? = null,
    val monitored: Boolean = false,
    val hasFile: Boolean = false,
    val releaseDate: String? = null,
    val year: Int? = null,
    val runtime: Int? = null,
    val studioTitle: String? = null,
    val overview: String? = null,
    val added: String? = null,
    val images: List<WhisparrQueueImageDto> = emptyList(),
)

object WhisparrIndexParser {
    @OptIn(ExperimentalSerializationApi::class)
    fun parseStatusMap(stream: InputStream): Map<String, WhisparrSceneStatus> {
        val result = HashMap<String, WhisparrSceneStatus>(4096)
        val seq = DiscoverUtils.json.decodeToSequence<WhisparrMovieIndexEntry>(stream, DecodeSequenceMode.ARRAY_WRAPPED)
        for (entry in seq) {
            val key =
                (entry.stashId?.trim()?.takeIf { it.isNotEmpty() }
                    ?: entry.foreignId?.trim()?.takeIf { it.isNotEmpty() })
                    ?.lowercase()
                    ?: continue
            val status =
                when {
                    entry.hasFile -> WhisparrSceneStatus.HAS_FILE
                    entry.monitored -> WhisparrSceneStatus.MONITORED
                    else -> WhisparrSceneStatus.UNMONITORED
                }
            val prev = result[key]
            if (prev == null || statusPriority(status) > statusPriority(prev)) {
                result[key] = status
            }
        }
        return result
    }

    private fun statusPriority(status: WhisparrSceneStatus): Int =
        when (status) {
            WhisparrSceneStatus.HAS_FILE -> 3
            WhisparrSceneStatus.MONITORED -> 2
            WhisparrSceneStatus.UNMONITORED -> 1
            WhisparrSceneStatus.NOT_IN_WHISPARR -> 0
            WhisparrSceneStatus.UNKNOWN -> -1
        }
}

object WhisparrStatusCache {
    private const val TTL_MS = 5 * 60 * 1000L
    private const val TAG = "WhisparrStatusCache"

    private data class CacheEntry(
        val fetchedAtMs: Long,
        val map: MutableMap<String, WhisparrSceneStatus>,
    )

    private val caches = ConcurrentHashMap<String, CacheEntry>()
    private val mutexes = ConcurrentHashMap<String, Mutex>()
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    private fun keyFor(config: WhisparrConfig?): String? =
        config?.url?.trim()?.trimEnd('/')?.lowercase()?.takeIf { it.isNotEmpty() }

    fun peek(config: WhisparrConfig?): Map<String, WhisparrSceneStatus> {
        val key = keyFor(config) ?: return emptyMap()
        val entry = caches[key] ?: return emptyMap()
        return entry.map
    }

    suspend fun getOrFetch(
        config: WhisparrConfig,
        client: WhisparrClient,
        forceRefresh: Boolean = false,
    ): Map<String, WhisparrSceneStatus> {
        val key = keyFor(config) ?: return emptyMap()
        val now = System.currentTimeMillis()
        val existing = caches[key]
        if (!forceRefresh && existing != null && now - existing.fetchedAtMs < TTL_MS) {
            return existing.map
        }
        val mutex = mutexes.getOrPut(key) { Mutex() }
        return mutex.withLock {
            val recheck = caches[key]
            val checkTime = System.currentTimeMillis()
            if (!forceRefresh && recheck != null && checkTime - recheck.fetchedAtMs < TTL_MS) {
                return@withLock recheck.map
            }
            val loaded =
                runCatching { client.fetchStatusIndex(config) }
                    .onFailure { err ->
                        Log.w(TAG, "Failed preloading Whisparr status index", err)
                    }.getOrNull()
            if (loaded != null) {
                caches[key] = CacheEntry(System.currentTimeMillis(), ConcurrentHashMap(loaded))
                _version.value += 1
                loaded
            } else {
                recheck?.map ?: emptyMap()
            }
        }
    }

    fun markStatus(
        config: WhisparrConfig?,
        stashId: String,
        status: WhisparrSceneStatus,
    ) {
        val key = keyFor(config) ?: return
        val cleanId = stashId.trim().lowercase().takeIf { it.isNotEmpty() } ?: return
        val entry =
            caches.getOrPut(key) {
                CacheEntry(System.currentTimeMillis(), ConcurrentHashMap())
            }
        val prev = entry.map[cleanId]
        if (prev != status) {
            entry.map[cleanId] = status
            _version.value += 1
        }
    }

    fun markStatuses(
        config: WhisparrConfig?,
        stashIds: Collection<String>,
        status: WhisparrSceneStatus,
    ) {
        val key = keyFor(config) ?: return
        if (stashIds.isEmpty()) return
        val entry =
            caches.getOrPut(key) {
                CacheEntry(System.currentTimeMillis(), ConcurrentHashMap())
            }
        var changed = false
        for (rawId in stashIds) {
            val cleanId = rawId.trim().lowercase().takeIf { it.isNotEmpty() } ?: continue
            val existing = entry.map[cleanId]
            if (existing == null || !existing.isInWhisparr) {
                entry.map[cleanId] = status
                changed = true
            }
        }
        if (changed) {
            _version.value += 1
        }
    }

    /** Like [markStatuses] but always overwrites (used for queue transitions, e.g. UNMONITORED -> MONITORED). */
    fun markStatusesForce(
        config: WhisparrConfig?,
        stashIds: Collection<String>,
        status: WhisparrSceneStatus,
    ) {
        val key = keyFor(config) ?: return
        if (stashIds.isEmpty()) return
        val entry =
            caches.getOrPut(key) {
                CacheEntry(System.currentTimeMillis(), ConcurrentHashMap())
            }
        var changed = false
        for (rawId in stashIds) {
            val cleanId = rawId.trim().lowercase().takeIf { it.isNotEmpty() } ?: continue
            if (entry.map.put(cleanId, status) != status) changed = true
        }
        if (changed) {
            _version.value += 1
        }
    }

    fun statusFor(
        map: Map<String, WhisparrSceneStatus>,
        stashId: String,
    ): WhisparrSceneStatus {
        val cleanId = stashId.trim().lowercase()
        if (cleanId.isEmpty()) return WhisparrSceneStatus.UNKNOWN
        return map[cleanId]
            ?: if (map.isNotEmpty()) WhisparrSceneStatus.NOT_IN_WHISPARR else WhisparrSceneStatus.UNKNOWN
    }
}

data class WhisparrSendResult(
    val sceneId: String,
    val title: String,
    val success: Boolean,
    val alreadyExists: Boolean = false,
    val message: String,
    /** Set when the send was skipped because the scene is already in the Stash library (local scene id). */
    val inStashSceneId: String? = null,
)

object WhisparrPreferences {
    private const val KEY_URL = "whisparr_url"
    private const val KEY_API_KEY = "whisparr_api_key"
    private const val KEY_PROFILE_ID = "whisparr_profile_id"
    private const val KEY_ROOT_FOLDER = "whisparr_root_folder"
    private const val TAG = "WhisparrPreferences"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    fun loadLocalConfig(context: Context): WhisparrConfig? {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val url = prefs.getString(KEY_URL, null)?.trim().orEmpty()
        val apiKey = prefs.getString(KEY_API_KEY, null)?.trim().orEmpty()
        if (url.isEmpty() || apiKey.isEmpty()) return null
        val profileRaw = prefs.getInt(KEY_PROFILE_ID, -1)
        val profileId = profileRaw.takeIf { it > 0 }
        val rootFolder = prefs.getString(KEY_ROOT_FOLDER, null)?.trim()?.takeIf { it.isNotEmpty() }
        return WhisparrConfig(
            url = url,
            apiKey = apiKey,
            defaultProfileId = profileId,
            defaultRootFolder = rootFolder,
            fromStashUiPlugin = false,
        )
    }

    fun saveLocalConfig(
        context: Context,
        url: String,
        apiKey: String,
        profileId: Int?,
        rootFolder: String?,
    ) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit(true) {
            putString(KEY_URL, url.trim().trimEnd('/'))
            putString(KEY_API_KEY, apiKey.trim())
            if (profileId != null && profileId > 0) {
                putInt(KEY_PROFILE_ID, profileId)
            } else {
                remove(KEY_PROFILE_ID)
            }
            if (!rootFolder.isNullOrBlank()) {
                putString(KEY_ROOT_FOLDER, rootFolder.trim())
            } else {
                remove(KEY_ROOT_FOLDER)
            }
        }
    }

    fun clearLocalConfig(context: Context) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.edit(true) {
            remove(KEY_URL)
            remove(KEY_API_KEY)
            remove(KEY_PROFILE_ID)
            remove(KEY_ROOT_FOLDER)
        }
    }

    suspend fun resolveConfig(
        context: Context,
        server: StashServer,
    ): WhisparrConfig? {
        loadLocalConfig(context)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val gqlUrl = StashClient.cleanServerUrl(server.url)
                val body =
                    """{"query":"{ configuration { plugins(include: [\"stashui\"]) } }"}"""
                        .toRequestBody(JSON_MEDIA_TYPE)
                val req =
                    Request
                        .Builder()
                        .url(gqlUrl)
                        .post(body)
                        .header("Content-Type", "application/json")
                        .build()
                server.okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val raw = resp.body?.string().orEmpty()
                    DiscoverUtils.extractStashUiWhisparrConfig(raw)
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed reading stashui Whisparr settings from Stash", err)
            }.getOrNull()
        }
    }
}

/**
 * @param stashOwnershipLookup checks the Stash library before sending, because Whisparr's own view can be out of
 * date. Given a stash-box endpoint and StashDB scenes, returns StashDB id -> local Stash scene id for owned scenes.
 */
class WhisparrClient(
    private val stashOwnershipLookup: (suspend (endpoint: String, scenes: List<DiscoverScene>) -> Map<String, String>)? = null,
) {
    private val httpClient =
        OkHttpClient
            .Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()

    fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else {
            "http://$trimmed"
        }
    }

    suspend fun testConnection(config: WhisparrConfig): String {
        val obj = executeGetJsonObject(config, "/api/v3/system/status")
        val version = obj["version"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "?"
        return "Whisparr $version"
    }

    suspend fun getQualityProfiles(config: WhisparrConfig): List<WhisparrProfile> {
        val arr = executeGetJsonArray(config, "/api/v3/qualityprofile")
        return arr
            .mapNotNull { elem ->
                val obj = elem as? JsonObject ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (name.isEmpty()) return@mapNotNull null
                WhisparrProfile(id = id, name = name)
            }.sortedBy { it.id }
    }

    suspend fun getRootFolders(config: WhisparrConfig): List<WhisparrRootFolder> {
        val arr = executeGetJsonArray(config, "/api/v3/rootfolder")
        return arr.mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val path = obj["path"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val id = obj["id"]?.jsonPrimitive?.intOrNull ?: 0
            val freeSpace = obj["freeSpace"]?.jsonPrimitive?.longOrNull
            WhisparrRootFolder(id = id, path = path, freeSpaceBytes = freeSpace)
        }
    }

    suspend fun getSceneStatus(
        config: WhisparrConfig,
        stashId: String,
    ): WhisparrSceneStatus =
        runCatching {
            val encoded = URLEncoder.encode(stashId, "UTF-8")
            val arr = executeGetJsonArray(config, "/api/v3/movie?stashId=$encoded")
            val first = arr.firstOrNull() as? JsonObject
            when {
                first == null -> WhisparrSceneStatus.NOT_IN_WHISPARR
                first["hasFile"]?.jsonPrimitive?.booleanOrNull == true -> WhisparrSceneStatus.HAS_FILE
                first["monitored"]?.jsonPrimitive?.booleanOrNull == false -> WhisparrSceneStatus.UNMONITORED
                else -> WhisparrSceneStatus.MONITORED
            }
        }.getOrDefault(WhisparrSceneStatus.UNKNOWN)

    suspend fun fetchStatusIndex(config: WhisparrConfig): Map<String, WhisparrSceneStatus> =
        withContext(Dispatchers.IO) {
            val base = normalizeBaseUrl(config.url)
            if (base.isEmpty()) throw IOException("Whisparr URL is blank")
            val req =
                Request
                    .Builder()
                    .url("$base/api/v3/movie")
                    .get()
                    .header("X-Api-Key", config.apiKey.trim())
                    .header("Accept", "application/json")
                    .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val raw = resp.body.string()
                    throw IOException(formatWhisparrError(resp.code, raw))
                }
                resp.body.byteStream().buffered().use { stream ->
                    WhisparrIndexParser.parseStatusMap(stream)
                }
            }
        }

    suspend fun sendScene(
        config: WhisparrConfig,
        scene: DiscoverScene,
        profileIdOverride: Int? = null,
        rootFolderOverride: String? = null,
        queueOnly: Boolean = false,
        knownStashOwnership: Map<String, String>? = null,
    ): WhisparrSendResult {
        val displayTitle = scene.title.ifBlank { scene.id }

        // Double-check the Stash library first: Whisparr isn't always up to date with what's already in Stash.
        val localSceneId =
            scene.localSceneId?.takeIf { it.isNotBlank() }
                ?: if (knownStashOwnership != null) {
                    knownStashOwnership[scene.id]
                } else {
                    lookupStashOwnership(scene.endpoint, listOf(scene))[scene.id]
                }
        if (localSceneId != null) {
            return WhisparrSendResult(
                sceneId = scene.id,
                title = displayTitle,
                success = false,
                message = "Already in Stash — not sent to Whisparr",
                inStashSceneId = localSceneId,
            )
        }

        val encodedId = withContext(Dispatchers.IO) { URLEncoder.encode(scene.id, "UTF-8") }

        val existing =
            runCatching {
                executeGetJsonArray(config, "/api/v3/movie?stashId=$encodedId")
            }.getOrElse { err ->
                return WhisparrSendResult(
                    sceneId = scene.id,
                    title = displayTitle,
                    success = false,
                    message = err.localizedMessage ?: "Failed reaching Whisparr",
                )
            }
        if (existing.isNotEmpty()) {
            val firstExisting = existing.firstOrNull() as? JsonObject
            val existingStatus =
                when {
                    firstExisting?.get("hasFile")?.jsonPrimitive?.booleanOrNull == true -> WhisparrSceneStatus.HAS_FILE
                    firstExisting?.get("monitored")?.jsonPrimitive?.booleanOrNull == false -> WhisparrSceneStatus.UNMONITORED
                    else -> WhisparrSceneStatus.MONITORED
                }
            WhisparrStatusCache.markStatus(config, scene.id, existingStatus)
            return WhisparrSendResult(
                sceneId = scene.id,
                title = displayTitle,
                success = true,
                alreadyExists = true,
                message = "Already in Whisparr",
            )
        }

        val rootFolders =
            runCatching { getRootFolders(config) }.getOrElse { err ->
                return WhisparrSendResult(
                    sceneId = scene.id,
                    title = displayTitle,
                    success = false,
                    message = err.localizedMessage ?: "Failed loading root folders",
                )
            }
        val chosenRoot =
            rootFolderOverride?.takeIf { it.isNotBlank() }
                ?: config.defaultRootFolder?.takeIf { it.isNotBlank() }
                ?: rootFolders.firstOrNull()?.path
                ?: return WhisparrSendResult(
                    sceneId = scene.id,
                    title = displayTitle,
                    success = false,
                    message = "No root folder configured in Whisparr",
                )

        val profiles =
            runCatching { getQualityProfiles(config) }.getOrElse { err ->
                return WhisparrSendResult(
                    sceneId = scene.id,
                    title = displayTitle,
                    success = false,
                    message = err.localizedMessage ?: "Failed loading quality profiles",
                )
            }
        if (profiles.isEmpty()) {
            return WhisparrSendResult(
                sceneId = scene.id,
                title = displayTitle,
                success = false,
                message = "No quality profile configured in Whisparr",
            )
        }
        val wantedProfileId = profileIdOverride ?: config.defaultProfileId
        val chosenProfile =
            profiles.firstOrNull { wantedProfileId != null && it.id == wantedProfileId }
                ?: profiles.firstOrNull { it.name.equals("Any", ignoreCase = true) }
                ?: profiles.first()

        var lookupMovie: JsonObject? = null
        val lookupArr =
            runCatching {
                executeGetJsonArray(config, "/api/v3/lookup/scene?term=stash:$encodedId")
            }.getOrNull()
        val firstLookup = lookupArr?.firstOrNull() as? JsonObject
        if (firstLookup != null) {
            if (firstLookup["isExisting"]?.jsonPrimitive?.booleanOrNull == true) {
                WhisparrStatusCache.markStatus(config, scene.id, WhisparrSceneStatus.MONITORED)
                return WhisparrSendResult(
                    sceneId = scene.id,
                    title = displayTitle,
                    success = true,
                    alreadyExists = true,
                    message = "Already in Whisparr",
                )
            }
            lookupMovie = firstLookup["movie"] as? JsonObject ?: firstLookup
        }

        val payload =
            DiscoverUtils.buildWhisparrAddPayload(lookupMovie, scene, chosenProfile.id, chosenRoot, monitored = !queueOnly)
        val result = postMovie(config, displayTitle, scene.id, chosenProfile.name, payload.toString())
        if (result.success) {
            WhisparrStatusCache.markStatus(
                config,
                scene.id,
                if (queueOnly) WhisparrSceneStatus.UNMONITORED else WhisparrSceneStatus.MONITORED,
            )
        }
        return if (queueOnly && result.success && !result.alreadyExists) {
            result.copy(message = "Added to download queue (not downloading)")
        } else {
            result
        }
    }

    suspend fun sendScenesBatch(
        config: WhisparrConfig,
        scenes: List<DiscoverScene>,
        profileIdOverride: Int? = null,
        rootFolderOverride: String? = null,
        queueOnly: Boolean = false,
        onProgress: (completed: Int, total: Int, currentTitle: String) -> Unit = { _, _, _ -> },
    ): List<WhisparrSendResult> {
        val results = mutableListOf<WhisparrSendResult>()
        val total = scenes.size
        // One Stash lookup per endpoint for the whole batch rather than one per scene
        val owned =
            scenes
                .groupBy { it.endpoint }
                .flatMap { (endpoint, group) -> lookupStashOwnership(endpoint, group).entries }
                .associate { it.key to it.value }
        scenes.forEachIndexed { index, scene ->
            onProgress(index, total, scene.title.ifBlank { scene.id })
            results += sendScene(config, scene, profileIdOverride, rootFolderOverride, queueOnly, knownStashOwnership = owned)
        }
        onProgress(total, total, "")
        return results
    }

    /** Returns StashDB id -> local Stash scene id; empty if no lookup is configured or the check fails. */
    private suspend fun lookupStashOwnership(
        endpoint: String,
        scenes: List<DiscoverScene>,
    ): Map<String, String> {
        val lookup = stashOwnershipLookup ?: return emptyMap()
        if (scenes.isEmpty()) return emptyMap()
        return runCatching { lookup(endpoint, scenes) }
            .onFailure { Log.w("WhisparrClient", "Stash ownership check failed; sending anyway", it) }
            .getOrDefault(emptyMap())
    }

    /**
     * The "download queue": scenes in Whisparr that are unmonitored and have no file. Cards are built from
     * Whisparr's own metadata (title, studio, date, runtime, StashDB image) in a single request.
     */
    @OptIn(ExperimentalSerializationApi::class)
    suspend fun fetchQueuedScenes(
        config: WhisparrConfig,
        endpoint: String,
    ): List<WhisparrQueuedScene> =
        withContext(Dispatchers.IO) {
            val base = normalizeBaseUrl(config.url)
            if (base.isEmpty()) throw IOException("Whisparr URL is blank")
            val req =
                Request
                    .Builder()
                    .url("$base/api/v3/movie")
                    .get()
                    .header("X-Api-Key", config.apiKey.trim())
                    .header("Accept", "application/json")
                    .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException(formatWhisparrError(resp.code, resp.body.string()))
                }
                resp.body.byteStream().buffered().use { stream ->
                    DiscoverUtils.json
                        .decodeToSequence<WhisparrQueueMovieDto>(stream, DecodeSequenceMode.ARRAY_WRAPPED)
                        .filter { !it.monitored && !it.hasFile }
                        .mapNotNull { dto ->
                            val stashId =
                                dto.stashId?.trim()?.takeIf { it.isNotEmpty() }
                                    ?: dto.foreignId?.trim()?.takeIf { it.isNotEmpty() }
                                    ?: return@mapNotNull null
                            val imageUrls = dto.images.mapNotNull { it.remoteUrl ?: it.url }.distinct()
                            val best =
                                dto.images.firstOrNull { it.coverType.equals("screenshot", true) }?.let { it.remoteUrl ?: it.url }
                                    ?: dto.images.firstOrNull { it.coverType.equals("poster", true) }?.let { it.remoteUrl ?: it.url }
                                    ?: imageUrls.firstOrNull()
                            WhisparrQueuedScene(
                                movieId = dto.id,
                                added = dto.added,
                                scene =
                                    DiscoverScene(
                                        id = stashId,
                                        title = dto.title?.takeIf { it.isNotBlank() } ?: stashId,
                                        date = dto.releaseDate?.take(10) ?: dto.year?.takeIf { it > 0 }?.toString(),
                                        duration = dto.runtime?.takeIf { it > 0 }?.times(60),
                                        studio = dto.studioTitle?.takeIf { it.isNotBlank() },
                                        details = dto.overview?.takeIf { it.isNotBlank() },
                                        imageUrl = best,
                                        imageUrls = imageUrls,
                                        endpoint = endpoint,
                                    ),
                            )
                        }.toList()
                        .sortedByDescending { it.added.orEmpty() }
                }
            }
        }

    /** Resolves Whisparr movie ids for stash ids (keys lower-cased); unknown ids are omitted. */
    suspend fun findMovieIds(
        config: WhisparrConfig,
        stashIds: Collection<String>,
    ): Map<String, Int> {
        val out = mutableMapOf<String, Int>()
        for (raw in stashIds) {
            val id = raw.trim().takeIf { it.isNotEmpty() } ?: continue
            runCatching {
                val encoded = URLEncoder.encode(id, "UTF-8")
                val first = executeGetJsonArray(config, "/api/v3/movie?stashId=$encoded").firstOrNull() as? JsonObject
                first?.get("id")?.jsonPrimitive?.intOrNull
            }.getOrNull()?.let { out[id.lowercase()] = it }
        }
        return out
    }

    /** Starts downloads for queued items: marks them monitored, then asks Whisparr to search for them. */
    suspend fun startDownloads(
        config: WhisparrConfig,
        movieIds: List<Int>,
    ): Result<Unit> =
        runCatching {
            require(movieIds.isNotEmpty()) { "Nothing to download" }
            val ids = JsonArray(movieIds.map { JsonPrimitive(it) })
            executeWrite(
                config,
                "PUT",
                "/api/v3/movie/editor",
                JsonObject(mapOf("movieIds" to ids, "monitored" to JsonPrimitive(true))).toString(),
            )
            executeWrite(
                config,
                "POST",
                "/api/v3/command",
                JsonObject(mapOf("name" to JsonPrimitive("MoviesSearch"), "movieIds" to ids)).toString(),
            )
        }

    /** Deletes items from Whisparr without deleting files. Returns the number removed; fails only if none were. */
    suspend fun removeMovies(
        config: WhisparrConfig,
        movieIds: List<Int>,
    ): Result<Int> {
        var removed = 0
        var lastError: Throwable? = null
        for (id in movieIds.distinct()) {
            runCatching {
                executeWrite(config, "DELETE", "/api/v3/movie/$id?deleteFiles=false&addImportExclusion=false", null)
            }.onSuccess { removed++ }
                .onFailure { lastError = it }
        }
        return if (removed > 0 || movieIds.isEmpty()) {
            Result.success(removed)
        } else {
            Result.failure(lastError ?: IOException("Failed removing from Whisparr"))
        }
    }

    /** Full movie JSON (`GET /api/v3/movie/{id}`), or null when Whisparr no longer has the movie. */
    suspend fun getMovie(
        config: WhisparrConfig,
        movieId: Int,
    ): JsonObject? =
        runCatching { executeGetJsonObject(config, "/api/v3/movie/$movieId") }
            .onFailure { Log.w("WhisparrClient", "Failed loading Whisparr movie $movieId", it) }
            .getOrNull()

    /**
     * Whisparr's metadata for a scene, looked up by its stash-box id
     * (`lookup/scene?term=stash:<id>`); null when Whisparr cannot find it.
     */
    suspend fun lookupScene(
        config: WhisparrConfig,
        stashId: String,
    ): JsonObject? =
        runCatching {
            val encoded = withContext(Dispatchers.IO) { URLEncoder.encode(stashId, "UTF-8") }
            val first =
                executeGetJsonArray(config, "/api/v3/lookup/scene?term=stash:$encoded")
                    .firstOrNull() as? JsonObject
            first?.let { it["movie"] as? JsonObject ?: it }
        }.onFailure { err ->
            Log.w("WhisparrClient", "Whisparr lookup failed for $stashId", err)
        }.getOrNull()

    /**
     * Deletes a movie from Whisparr. [deleteFiles] also removes its file from disk, which is what
     * makes Whisparr grab the scene again: a movie that still has a file is never re-downloaded.
     */
    suspend fun deleteMovie(
        config: WhisparrConfig,
        movieId: Int,
        deleteFiles: Boolean,
    ): Result<Unit> =
        runCatching {
            executeWrite(
                config,
                "DELETE",
                "/api/v3/movie/$movieId?deleteFiles=$deleteFiles&addImportExclusion=false",
                null,
            )
        }

    /**
     * Re-adds a scene that was just removed from Whisparr (e.g. to replace a bad file), reusing the
     * previous root folder/profile, and asks Whisparr to search for it immediately.
     */
    suspend fun reAddSceneAndSearch(
        config: WhisparrConfig,
        stashId: String,
        title: String,
        dateIso: String? = null,
        rootFolderPath: String? = null,
        qualityProfileId: Int? = null,
    ): WhisparrSendResult {
        val displayTitle = title.ifBlank { stashId }
        val encodedId = withContext(Dispatchers.IO) { URLEncoder.encode(stashId, "UTF-8") }
        val lookupMovie =
            runCatching {
                val first = executeGetJsonArray(config, "/api/v3/lookup/scene?term=stash:$encodedId").firstOrNull() as? JsonObject
                first?.let { it["movie"] as? JsonObject ?: it }
            }.getOrNull()
        val profiles = runCatching { getQualityProfiles(config) }.getOrDefault(emptyList())
        val chosenProfile =
            profiles.firstOrNull { qualityProfileId != null && it.id == qualityProfileId }
                ?: profiles.firstOrNull { it.name.equals("Any", ignoreCase = true) }
                ?: profiles.firstOrNull()
                ?: return WhisparrSendResult(
                    sceneId = stashId,
                    title = displayTitle,
                    success = false,
                    message = "No quality profile configured in Whisparr",
                )
        val chosenRoot =
            rootFolderPath?.takeIf { it.isNotBlank() }
                ?: config.defaultRootFolder?.takeIf { it.isNotBlank() }
                ?: runCatching { getRootFolders(config) }.getOrDefault(emptyList()).firstOrNull()?.path
                ?: return WhisparrSendResult(
                    sceneId = stashId,
                    title = displayTitle,
                    success = false,
                    message = "No root folder configured in Whisparr",
                )
        val scene =
            DiscoverScene(
                id = stashId,
                title = displayTitle,
                date = dateIso?.take(10),
                endpoint = "",
            )
        val payload =
            DiscoverUtils.buildWhisparrAddPayload(
                lookupMovie = lookupMovie,
                scene = scene,
                qualityProfileId = chosenProfile.id,
                rootFolderPath = chosenRoot,
                monitored = true,
            )
        val result = postMovie(config, displayTitle, stashId, chosenProfile.name, payload.toString())
        if (result.success) {
            WhisparrStatusCache.markStatusesForce(
                config,
                listOf(stashId),
                WhisparrSceneStatus.MONITORED,
            )
        }
        return result
    }

    private suspend fun executeWrite(
        config: WhisparrConfig,
        method: String,
        path: String,
        jsonBody: String?,
    ) {
        withContext(Dispatchers.IO) {
            val base = normalizeBaseUrl(config.url)
            if (base.isEmpty()) throw IOException("Whisparr URL is blank")
            val req =
                Request
                    .Builder()
                    .url("$base$path")
                    .method(method, jsonBody?.toRequestBody(JSON_MEDIA_TYPE))
                    .header("X-Api-Key", config.apiKey.trim())
                    .header("Accept", "application/json")
                    .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException(formatWhisparrError(resp.code, resp.body.string()))
                }
            }
        }
    }

    private suspend fun executeGetJsonArray(
        config: WhisparrConfig,
        path: String,
    ): JsonArray =
        when (val elem = executeGetJson(config, path)) {
            is JsonArray -> elem
            else -> throw IOException("Expected JSON array from Whisparr")
        }

    private suspend fun executeGetJsonObject(
        config: WhisparrConfig,
        path: String,
    ): JsonObject =
        when (val elem = executeGetJson(config, path)) {
            is JsonObject -> elem
            else -> throw IOException("Expected JSON object from Whisparr")
        }

    private suspend fun executeGetJson(
        config: WhisparrConfig,
        path: String,
    ): JsonElement =
        withContext(Dispatchers.IO) {
            val base = normalizeBaseUrl(config.url)
            if (base.isEmpty()) throw IOException("Whisparr URL is blank")
            val req =
                Request
                    .Builder()
                    .url("$base$path")
                    .get()
                    .header("X-Api-Key", config.apiKey.trim())
                    .header("Accept", "application/json")
                    .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IOException(formatWhisparrError(resp.code, raw))
                }
                DiscoverUtils.json.parseToJsonElement(raw)
            }
        }

    private suspend fun postMovie(
        config: WhisparrConfig,
        title: String,
        sceneId: String,
        profileName: String,
        jsonBody: String,
    ): WhisparrSendResult =
        withContext(Dispatchers.IO) {
            val base = normalizeBaseUrl(config.url)
            if (base.isEmpty()) {
                return@withContext WhisparrSendResult(
                    sceneId = sceneId,
                    title = title,
                    success = false,
                    message = "Whisparr URL is blank",
                )
            }
            val req =
                Request
                    .Builder()
                    .url("$base/api/v3/movie")
                    .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
                    .header("X-Api-Key", config.apiKey.trim())
                    .header("Accept", "application/json")
                    .build()
            runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    when {
                        resp.code in 200..202 ->
                            WhisparrSendResult(
                                sceneId = sceneId,
                                title = title,
                                success = true,
                                alreadyExists = false,
                                message = "Sent to Whisparr ($profileName)",
                            )

                        raw.contains("MovieExistsValidator", ignoreCase = true) ->
                            WhisparrSendResult(
                                sceneId = sceneId,
                                title = title,
                                success = true,
                                alreadyExists = true,
                                message = "Already in Whisparr",
                            )

                        else ->
                            WhisparrSendResult(
                                sceneId = sceneId,
                                title = title,
                                success = false,
                                message = formatWhisparrError(resp.code, raw),
                            )
                    }
                }
            }.getOrElse { err ->
                WhisparrSendResult(
                    sceneId = sceneId,
                    title = title,
                    success = false,
                    message = err.localizedMessage ?: "Failed sending to Whisparr",
                )
            }
        }

    private fun formatWhisparrError(
        status: Int,
        body: String,
    ): String {
        if (status == 401 || status == 403) {
            return "Whisparr rejected the API key (HTTP $status)"
        }
        val detail =
            runCatching {
                val el = DiscoverUtils.json.parseToJsonElement(body)
                when (el) {
                    is JsonArray ->
                        el
                            .take(3)
                            .mapNotNull { item ->
                                val o = item as? JsonObject ?: return@mapNotNull null
                                val msg = o["errorMessage"]?.jsonPrimitive?.contentOrNull?.trim()
                                val prop = o["propertyName"]?.jsonPrimitive?.contentOrNull?.trim()
                                when {
                                    !msg.isNullOrBlank() && !prop.isNullOrBlank() && !prop.equals("path", ignoreCase = true) ->
                                        "$prop: $msg"
                                    !msg.isNullOrBlank() -> msg
                                    else -> null
                                }
                            }.joinToString("; ")

                    is JsonObject -> el["message"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    else -> ""
                }
            }.getOrDefault("")
        val fallback = body.trim().take(160)
        return "Whisparr HTTP $status: ${detail.ifBlank { fallback }}"
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}

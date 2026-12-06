package com.github.damontecres.stashapp.util

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.github.damontecres.stashapp.StashApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A favourited remote (stash-box / StashDB) scene, stored as a full snapshot so it can be shown offline. */
data class DiscoverFavouriteScene(
    val scene: DiscoverScene,
    val addedAt: Long,
)

/**
 * Device-local favourites for Discover (StashDB / stash-box) scenes. These scenes generally are not in the
 * Stash library, so the usual "Favourite" tag cannot be used; instead snapshots are persisted to
 * SharedPreferences as JSON, keyed by normalized endpoint + scene id.
 */
object DiscoverFavouritesStore {
    private const val TAG = "DiscoverFavouritesStore"
    private const val PREF_NAME = "discover_favourite_scenes"
    private const val KEY_SCENES_JSON = "scenes_json"

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class PerformerRefDto(
        val stashId: String,
        val name: String,
        val imageUrl: String? = null,
    )

    @Serializable
    private data class SceneDto(
        val id: String,
        val title: String,
        val date: String? = null,
        val duration: Int? = null,
        val studio: String? = null,
        val studioId: String? = null,
        val performers: List<String> = emptyList(),
        val performerIds: List<String> = emptyList(),
        val performerRefs: List<PerformerRefDto> = emptyList(),
        val tags: List<String> = emptyList(),
        val details: String? = null,
        val imageUrl: String? = null,
        val imageUrls: List<String> = emptyList(),
        val urls: List<String> = emptyList(),
        val endpoint: String,
        val addedAt: Long = 0L,
    )

    private val _favourites = MutableStateFlow<Map<String, DiscoverFavouriteScene>>(emptyMap())

    @Volatile
    private var loaded = false

    /** All favourites keyed by [key]. Observing this triggers a lazy load from disk. */
    val favourites: StateFlow<Map<String, DiscoverFavouriteScene>>
        get() {
            ensureLoaded()
            return _favourites.asStateFlow()
        }

    fun key(
        endpoint: String,
        sceneId: String,
    ): String = "${endpoint.trimEnd('/').lowercase()}|$sceneId"

    fun isFavourite(scene: DiscoverScene): Boolean = isFavourite(scene.endpoint, scene.id)

    fun isFavourite(
        endpoint: String,
        sceneId: String,
    ): Boolean {
        ensureLoaded()
        return _favourites.value.containsKey(key(endpoint, sceneId))
    }

    /** Toggles the favourite state of [scene] and returns the new state (true = now a favourite). */
    fun toggle(scene: DiscoverScene): Boolean {
        ensureLoaded()
        val k = key(scene.endpoint, scene.id)
        var nowFavourite = false
        _favourites.update { map ->
            if (map.containsKey(k)) {
                nowFavourite = false
                map - k
            } else {
                nowFavourite = true
                map + (k to DiscoverFavouriteScene(scene.copy(localSceneId = null), System.currentTimeMillis()))
            }
        }
        persist()
        return nowFavourite
    }

    fun add(scene: DiscoverScene) {
        ensureLoaded()
        val k = key(scene.endpoint, scene.id)
        _favourites.update { map ->
            if (map.containsKey(k)) {
                map
            } else {
                map + (k to DiscoverFavouriteScene(scene.copy(localSceneId = null), System.currentTimeMillis()))
            }
        }
        persist()
    }

    fun remove(
        endpoint: String,
        sceneId: String,
    ) {
        ensureLoaded()
        _favourites.update { it - key(endpoint, sceneId) }
        persist()
    }

    /** Updates the stored snapshot for [scene] if it is already a favourite (e.g. fresher metadata). */
    fun refresh(scene: DiscoverScene) {
        ensureLoaded()
        val k = key(scene.endpoint, scene.id)
        val existing = _favourites.value[k] ?: return
        val updated = scene.copy(localSceneId = null)
        if (existing.scene == updated) return
        _favourites.update { map ->
            val cur = map[k] ?: return@update map
            map + (k to cur.copy(scene = updated))
        }
        persist()
    }

    /** Favourites for one endpoint, newest first. Returned snapshots have `localSceneId = null`. */
    fun forEndpoint(
        map: Map<String, DiscoverFavouriteScene>,
        endpoint: String,
    ): List<DiscoverScene> {
        val prefix = "${endpoint.trimEnd('/').lowercase()}|"
        return map
            .filterKeys { it.startsWith(prefix) }
            .values
            .sortedByDescending { it.addedAt }
            .map { it.scene }
    }

    private fun prefs() = StashApplication.getApplication().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (!loaded) {
                _favourites.value = loadFromPrefs()
                loaded = true
            }
        }
    }

    private fun loadFromPrefs(): Map<String, DiscoverFavouriteScene> {
        val raw = runCatching { prefs().getString(KEY_SCENES_JSON, null) }.getOrNull() ?: return emptyMap()
        return runCatching {
            json
                .decodeFromString<List<SceneDto>>(raw)
                .map { it.toDomain() }
                .associateBy { key(it.scene.endpoint, it.scene.id) }
        }.getOrElse { e ->
            Log.e(TAG, "Failed to load Discover favourites", e)
            emptyMap()
        }
    }

    private fun persist() {
        runCatching {
            val encoded = json.encodeToString(_favourites.value.values.map { it.scene.toDto(it.addedAt) })
            prefs().edit { putString(KEY_SCENES_JSON, encoded) }
        }.onFailure { e -> Log.e(TAG, "Failed to save Discover favourites", e) }
    }

    private fun DiscoverScene.toDto(addedAt: Long) =
        SceneDto(
            id = id,
            title = title,
            date = date,
            duration = duration,
            studio = studio,
            studioId = studioId,
            performers = performers,
            performerIds = performerIds,
            performerRefs = performerRefs.map { PerformerRefDto(it.stashId, it.name, it.imageUrl) },
            tags = tags,
            details = details,
            imageUrl = imageUrl,
            imageUrls = imageUrls,
            urls = urls,
            endpoint = endpoint,
            addedAt = addedAt,
        )

    private fun SceneDto.toDomain() =
        DiscoverFavouriteScene(
            scene =
                DiscoverScene(
                    id = id,
                    title = title,
                    date = date,
                    duration = duration,
                    studio = studio,
                    studioId = studioId,
                    performers = performers,
                    performerIds = performerIds,
                    performerRefs = performerRefs.map { DiscoverPerformerRef(it.stashId, it.name, it.imageUrl) },
                    tags = tags,
                    details = details,
                    imageUrl = imageUrl,
                    imageUrls = imageUrls,
                    urls = urls,
                    endpoint = endpoint,
                    localSceneId = null,
                ),
            addedAt = addedAt,
        )
}

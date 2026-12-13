package com.github.damontecres.stashapp.util

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.github.damontecres.stashapp.StashApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.util.UUID

object HomeLayoutIds {
    const val SERVER = "server"
    const val STASH_UI = "stash_ui"
}

object HomeBuiltInRowIds {
    const val CONTINUE_WATCHING = "continue_watching"
    const val RECENTLY_ADDED = "recently_added_objects"
    const val RECENTLY_RELEASED = "recently_released_objects"
    const val FOR_YOU = "for_you"
    const val FAVORITES = "favorites"
    const val RANDOM = "random_objects"
    const val RANDOM_FOR_YOU = "random_for_you"
}

data class SavedHomeLayout(
    val id: String,
    val name: String,
    val rows: List<Map<String, Any?>>,
    val updatedAt: Long,
)

data class HomeLayoutState(
    val activeLayoutId: String? = null,
    val serverSnapshotTaken: Boolean = false,
    val layouts: List<SavedHomeLayout> = emptyList(),
    val stateUpdatedAt: Long = 0L,
    val deletedLayoutIds: Map<String, Long> = emptyMap(),
)

data class HomeLayoutMergeResult(
    val merged: HomeLayoutState,
    val shouldPushToServer: Boolean,
)

/**
 * Pure JSON codec + state-transition helpers for [HomeLayoutStore] (testable without Android Context).
 */
object HomeLayoutCodec {
    const val SCHEMA_VERSION = 1

    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    @Serializable
    private data class SavedHomeLayoutDto(
        @SerialName("id")
        val id: String,
        @SerialName("name")
        val name: String,
        @SerialName("rows")
        val rows: List<JsonObject> = emptyList(),
        @SerialName("updatedAt")
        val updatedAt: Long = 0L,
    )

    @Serializable
    private data class HomeLayoutStateDto(
        @SerialName("schemaVersion")
        val schemaVersion: Int = SCHEMA_VERSION,
        @SerialName("activeLayoutId")
        val activeLayoutId: String? = null,
        @SerialName("serverSnapshotTaken")
        val serverSnapshotTaken: Boolean = false,
        @SerialName("layouts")
        val layouts: List<SavedHomeLayoutDto> = emptyList(),
        @SerialName("stateUpdatedAt")
        val stateUpdatedAt: Long = 0L,
        @SerialName("deletedLayoutIds")
        val deletedLayoutIds: Map<String, Long> = emptyMap(),
    )

    private fun isReservedLayoutId(id: String): Boolean =
        id.isBlank() || id == HomeLayoutIds.SERVER || id == HomeLayoutIds.STASH_UI

    fun mapToJsonObject(map: Map<String, Any?>): JsonObject {
        val content = LinkedHashMap<String, JsonElement>(map.size)
        map.forEach { (key, value) ->
            content[key] = anyToJsonElement(value)
        }
        return JsonObject(content)
    }

    fun jsonObjectToMap(obj: JsonObject): Map<String, Any?> {
        val result = LinkedHashMap<String, Any?>(obj.size)
        obj.forEach { (key, element) ->
            result[key] = jsonElementToAny(element)
        }
        return result
    }

    private fun anyToJsonElement(value: Any?): JsonElement =
        when (value) {
            null -> JsonNull
            is JsonElement -> value
            is Boolean -> JsonPrimitive(value)
            is Int -> JsonPrimitive(value)
            is Long -> JsonPrimitive(value)
            is Float -> JsonPrimitive(value.toDouble())
            is Double -> JsonPrimitive(value)
            is Number -> JsonPrimitive(value)
            is String -> JsonPrimitive(value)
            is Map<*, *> -> {
                val content = LinkedHashMap<String, JsonElement>(value.size)
                value.forEach { (k, v) ->
                    if (k != null) content[k.toString()] = anyToJsonElement(v)
                }
                JsonObject(content)
            }

            is Iterable<*> -> JsonArray(value.map { anyToJsonElement(it) })
            is Array<*> -> JsonArray(value.map { anyToJsonElement(it) })
            else -> JsonPrimitive(value.toString())
        }

    private fun jsonElementToAny(element: JsonElement): Any? =
        when (element) {
            is JsonNull -> null
            is JsonPrimitive -> {
                if (element.isString) {
                    element.content
                } else {
                    element.booleanOrNull
                        ?: element.longOrNull?.let { l ->
                            if (l in Int.MIN_VALUE..Int.MAX_VALUE) l.toInt() else l
                        }
                        ?: element.doubleOrNull
                        ?: element.content
                }
            }

            is JsonObject -> jsonObjectToMap(element)
            is JsonArray -> element.map { jsonElementToAny(it) }
        }

    fun encodeState(state: HomeLayoutState): String {
        val dto =
            HomeLayoutStateDto(
                schemaVersion = SCHEMA_VERSION,
                activeLayoutId = state.activeLayoutId,
                serverSnapshotTaken = state.serverSnapshotTaken,
                layouts =
                    state.layouts
                        .filterNot { isReservedLayoutId(it.id) }
                        .map { layout ->
                            SavedHomeLayoutDto(
                                id = layout.id,
                                name = layout.name,
                                rows = layout.rows.map(::mapToJsonObject),
                                updatedAt = layout.updatedAt,
                            )
                        },
                stateUpdatedAt = state.stateUpdatedAt,
                deletedLayoutIds = state.deletedLayoutIds.filterKeys { !isReservedLayoutId(it) },
            )
        return json.encodeToString(dto)
    }

    fun decodeStateOrNull(raw: String?): HomeLayoutState? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val dto = json.decodeFromString<HomeLayoutStateDto>(raw)
            HomeLayoutState(
                activeLayoutId = dto.activeLayoutId?.takeIf { it.isNotBlank() },
                serverSnapshotTaken = dto.serverSnapshotTaken,
                layouts =
                    dto.layouts
                        .filterNot { isReservedLayoutId(it.id) }
                        .map { item ->
                            SavedHomeLayout(
                                id = item.id,
                                name = item.name,
                                rows = item.rows.map(::jsonObjectToMap),
                                updatedAt = item.updatedAt,
                            )
                        },
                stateUpdatedAt = dto.stateUpdatedAt,
                deletedLayoutIds = dto.deletedLayoutIds.filterKeys { !isReservedLayoutId(it) },
            )
        }.getOrElse { ex ->
            Log.e("HomeLayoutCodec", "Failed to decode home layout state", ex)
            null
        }
    }

    fun decodeState(raw: String?): HomeLayoutState = decodeStateOrNull(raw) ?: HomeLayoutState()

    fun fromServerValue(raw: Any?): HomeLayoutState? =
        when (raw) {
            is String -> decodeStateOrNull(raw)
            is Map<*, *> -> decodeStateFromMap(raw)
            else -> null
        }

    private fun toLong(value: Any?): Long =
        (value as? Number)?.toLong() ?: value?.toString()?.toLongOrNull() ?: 0L

    private fun decodeStateFromMap(raw: Map<*, *>): HomeLayoutState? =
        runCatching {
            val activeLayoutId = raw["activeLayoutId"]?.toString()?.takeIf { it.isNotBlank() }
            val serverSnapshotTaken = raw["serverSnapshotTaken"] as? Boolean ?: false
            val stateUpdatedAt = toLong(raw["stateUpdatedAt"])
            val deletedRaw = raw["deletedLayoutIds"] as? Map<*, *>
            val deletedLayoutIds =
                buildMap {
                    deletedRaw?.forEach { (k, v) ->
                        val key = k?.toString().orEmpty()
                        if (!isReservedLayoutId(key)) {
                            put(key, toLong(v))
                        }
                    }
                }
            val layoutsRaw = raw["layouts"] as? List<*>
            val layouts =
                layoutsRaw
                    .orEmpty()
                    .mapNotNull { entry ->
                        val item = entry as? Map<*, *> ?: return@mapNotNull null
                        val id = item["id"]?.toString().orEmpty()
                        if (isReservedLayoutId(id)) return@mapNotNull null
                        val name = item["name"]?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: "Custom Layout"
                        val rows =
                            (item["rows"] as? List<*>)
                                .orEmpty()
                                .mapNotNull { rowAny ->
                                    val rowMap = rowAny as? Map<*, *> ?: return@mapNotNull null
                                    val stringMap =
                                        LinkedHashMap<String, Any?>(rowMap.size).apply {
                                            rowMap.forEach { (rk, rv) ->
                                                if (rk != null) put(rk.toString(), rv)
                                            }
                                        }
                                    jsonObjectToMap(mapToJsonObject(stringMap))
                                }
                        val updatedAt = toLong(item["updatedAt"])
                        SavedHomeLayout(
                            id = id,
                            name = name,
                            rows = rows,
                            updatedAt = updatedAt,
                        )
                    }
            HomeLayoutState(
                activeLayoutId = activeLayoutId,
                serverSnapshotTaken = serverSnapshotTaken,
                layouts = layouts,
                stateUpdatedAt = stateUpdatedAt,
                deletedLayoutIds = deletedLayoutIds,
            )
        }.getOrElse { ex ->
            Log.e("HomeLayoutCodec", "Failed to decode home layout map from server", ex)
            null
        }

    fun mergeStates(
        local: HomeLayoutState,
        remote: HomeLayoutState,
    ): HomeLayoutMergeResult {
        val mergedDeletes = LinkedHashMap<String, Long>()
        local.deletedLayoutIds.forEach { (id, ts) ->
            if (!isReservedLayoutId(id)) {
                mergedDeletes[id] = maxOf(mergedDeletes[id] ?: Long.MIN_VALUE, ts)
            }
        }
        remote.deletedLayoutIds.forEach { (id, ts) ->
            if (!isReservedLayoutId(id)) {
                mergedDeletes[id] = maxOf(mergedDeletes[id] ?: Long.MIN_VALUE, ts)
            }
        }

        val remoteById =
            remote.layouts
                .filterNot { isReservedLayoutId(it.id) }
                .associateBy { it.id }
        val localById =
            local.layouts
                .filterNot { isReservedLayoutId(it.id) }
                .associateBy { it.id }

        val orderedIds = LinkedHashSet<String>(remoteById.size + localById.size)
        remote.layouts.forEach { if (!isReservedLayoutId(it.id)) orderedIds.add(it.id) }
        local.layouts.forEach { if (!isReservedLayoutId(it.id)) orderedIds.add(it.id) }

        val mergedLayouts =
            orderedIds.mapNotNull { id ->
                val l = localById[id]
                val r = remoteById[id]
                val chosen =
                    when {
                        l == null -> r
                        r == null -> l
                        l.updatedAt > r.updatedAt -> l
                        else -> r
                    } ?: return@mapNotNull null
                val deletedAt = mergedDeletes[id]
                if (deletedAt != null && deletedAt >= chosen.updatedAt) {
                    null
                } else {
                    chosen
                }
            }

        val mergedSnapshotTaken = local.serverSnapshotTaken || remote.serverSnapshotTaken
        val mergedStateUpdatedAt = maxOf(local.stateUpdatedAt, remote.stateUpdatedAt)

        fun isValidActive(id: String?): Boolean =
            id != null &&
                (
                    id == HomeLayoutIds.SERVER ||
                        id == HomeLayoutIds.STASH_UI ||
                        mergedLayouts.any { it.id == id }
                )

        val (primaryActive, secondaryActive) =
            if (local.stateUpdatedAt > remote.stateUpdatedAt) {
                local.activeLayoutId to remote.activeLayoutId
            } else {
                remote.activeLayoutId to local.activeLayoutId
            }

        val mergedActive =
            when {
                isValidActive(primaryActive) -> primaryActive
                isValidActive(secondaryActive) -> secondaryActive
                primaryActive == null && secondaryActive == null && mergedStateUpdatedAt == 0L -> null
                else -> HomeLayoutIds.SERVER
            }

        val merged =
            HomeLayoutState(
                activeLayoutId = mergedActive,
                serverSnapshotTaken = mergedSnapshotTaken,
                layouts = mergedLayouts,
                stateUpdatedAt = mergedStateUpdatedAt,
                deletedLayoutIds = mergedDeletes,
            )
        return HomeLayoutMergeResult(
            merged = merged,
            shouldPushToServer = merged != remote,
        )
    }

    fun resolveActiveLayoutId(
        state: HomeLayoutState,
        legacyStashUiDefaultHome: Boolean,
    ): String {
        val configured = state.activeLayoutId
        if (configured != null) {
            if (configured == HomeLayoutIds.SERVER ||
                configured == HomeLayoutIds.STASH_UI ||
                state.layouts.any { it.id == configured }
            ) {
                return configured
            }
            return HomeLayoutIds.SERVER
        }
        return if (legacyStashUiDefaultHome) HomeLayoutIds.STASH_UI else HomeLayoutIds.SERVER
    }

    fun resolveLayoutRows(
        activeLayoutId: String,
        savedLayouts: List<SavedHomeLayout>,
        serverRows: List<Map<String, *>>?,
        defaultServerRows: List<Map<String, *>>,
    ): List<Map<String, *>> =
        when (activeLayoutId) {
            HomeLayoutIds.STASH_UI -> HomeLayoutPresets.stashUiFrontPageContent()
            HomeLayoutIds.SERVER -> serverRows?.takeIf { it.isNotEmpty() } ?: defaultServerRows
            else -> {
                val saved = savedLayouts.firstOrNull { it.id == activeLayoutId }
                if (saved != null) {
                    saved.rows.takeIf { it.isNotEmpty() } ?: HomeLayoutPresets.stashUiFrontPageContent()
                } else {
                    serverRows?.takeIf { it.isNotEmpty() } ?: defaultServerRows
                }
            }
        }

    fun snapshotServerIfNeeded(
        state: HomeLayoutState,
        targetLayoutId: String,
        currentServerRows: List<Map<String, Any?>>?,
        defaultSnapshotName: String,
        nowMs: Long,
        idGenerator: () -> String = { UUID.randomUUID().toString() },
    ): HomeLayoutState {
        if (targetLayoutId == HomeLayoutIds.SERVER || state.serverSnapshotTaken) {
            return state
        }
        val rowsToSave = currentServerRows?.takeIf { it.isNotEmpty() } ?: return state
        val normalizedNew = rowsToSave.map { jsonObjectToMap(mapToJsonObject(it)) }
        val alreadySaved =
            state.layouts.any { existing ->
                existing.rows.map { jsonObjectToMap(mapToJsonObject(it)) } == normalizedNew
            }
        if (alreadySaved) {
            return state.copy(serverSnapshotTaken = true)
        }
        val uniqueName = deduplicateName(defaultSnapshotName, state.layouts.map { it.name })
        val snapshot =
            SavedHomeLayout(
                id = idGenerator(),
                name = uniqueName,
                rows = normalizedNew,
                updatedAt = nowMs,
            )
        return state.copy(
            serverSnapshotTaken = true,
            layouts = listOf(snapshot) + state.layouts,
        )
    }

    fun deduplicateName(
        desired: String,
        existingNames: Collection<String>,
    ): String {
        val base = desired.trim().ifBlank { "Custom Layout" }
        val existingLower = existingNames.map { it.trim().lowercase() }.toSet()
        if (base.lowercase() !in existingLower) return base
        var suffix = 2
        while ("$base ($suffix)".lowercase() in existingLower) {
            suffix++
        }
        return "$base ($suffix)"
    }
}

object HomeLayoutPresets {
    fun customFilterRow(
        messageId: String,
        sortBy: String,
        direction: String,
        objects: String = "Scenes",
        mode: String = "SCENES",
    ): Map<String, Any> =
        mapOf(
            "__typename" to "CustomFilter",
            "message" to
                mapOf(
                    "id" to messageId,
                    "values" to mapOf("objects" to objects),
                ),
            "sortBy" to sortBy,
            "direction" to direction,
            "mode" to mode,
        )

    fun continueWatchingRow(): Map<String, Any> =
        customFilterRow(
            messageId = HomeBuiltInRowIds.CONTINUE_WATCHING,
            sortBy = "last_played_at",
            direction = "DESC",
        )

    fun recentlyAddedRow(): Map<String, Any> =
        customFilterRow(
            messageId = HomeBuiltInRowIds.RECENTLY_ADDED,
            sortBy = "created_at",
            direction = "DESC",
        )

    fun recentlyReleasedRow(): Map<String, Any> =
        customFilterRow(
            messageId = HomeBuiltInRowIds.RECENTLY_RELEASED,
            sortBy = "date",
            direction = "DESC",
        )

    fun forYouRow(): Map<String, Any> =
        customFilterRow(
            messageId = HomeBuiltInRowIds.FOR_YOU,
            sortBy = "random",
            direction = "ASC",
        )

    fun favoritesRow(): Map<String, Any> =
        customFilterRow(
            messageId = HomeBuiltInRowIds.FAVORITES,
            sortBy = "created_at",
            direction = "DESC",
        )

    fun randomRow(): Map<String, Any> =
        customFilterRow(
            messageId = HomeBuiltInRowIds.RANDOM,
            sortBy = "random",
            direction = "ASC",
        )

    /**
     * Stash UI start page rows in exact order:
     * Continue watching, Recently Added, For You, Favorites & Random.
     */
    fun stashUiFrontPageContent(): List<Map<String, Any>> =
        listOf(
            continueWatchingRow(),
            recentlyAddedRow(),
            forYouRow(),
            favoritesRow(),
            randomRow(),
        )

    fun builtInAddableRows(): List<Map<String, Any>> =
        listOf(
            continueWatchingRow(),
            recentlyAddedRow(),
            recentlyReleasedRow(),
            forYouRow(),
            favoritesRow(),
            randomRow(),
        )

    fun customFilterMessageId(raw: Map<String, *>): String? =
        (raw["message"] as? Map<*, *>)?.get("id")?.toString()

    fun containsContinueWatchingRow(rows: List<Map<String, *>>): Boolean =
        rows.any { row ->
            row["__typename"]?.toString().equals("CustomFilter", ignoreCase = true) &&
                customFilterMessageId(row) == HomeBuiltInRowIds.CONTINUE_WATCHING
        }
}

/**
 * Per-server store for Home screen layout presets and user-saved custom layouts, with automatic
 * synchronization via Stash server `configuration.ui["stashoidHomeLayouts"]`.
 */
object HomeLayoutStore {
    const val SERVER_UI_KEY = "stashoidHomeLayouts"
    private const val TAG = "HomeLayoutStore"
    private const val PREF_NAME = "home_layouts_store"
    private const val KEY_STATE_JSON = "state_json"
    private const val KEY_STATE_PREFIX = "state_json_"
    private const val KEY_LEGACY_MIGRATED = "legacy_migrated"

    private val _state = MutableStateFlow(HomeLayoutState())
    private val syncMutex = Mutex()
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var loaded = false

    @Volatile
    private var currentServerKey: String? = null

    val state: StateFlow<HomeLayoutState>
        get() {
            ensureLoaded()
            return _state.asStateFlow()
        }

    fun selectServer(server: StashServer) {
        val key = server.serverPreferences.serverKey
        if (loaded && currentServerKey == key) return
        synchronized(this) {
            if (loaded && currentServerKey == key) return
            val sp = prefs()
            val scopedKey = KEY_STATE_PREFIX + key
            val raw =
                sp.getString(scopedKey, null)
                    ?: run {
                        val migrated =
                            if (!sp.getBoolean(KEY_LEGACY_MIGRATED, false) && sp.contains(KEY_STATE_JSON)) {
                                sp.getString(KEY_STATE_JSON, null)
                            } else {
                                null
                            }
                        if (migrated != null) {
                            sp.edit {
                                putString(scopedKey, migrated)
                                putBoolean(KEY_LEGACY_MIGRATED, true)
                            }
                        }
                        migrated
                    }
            _state.value = HomeLayoutCodec.decodeState(raw)
            currentServerKey = key
            loaded = true
        }
    }

    fun resolveActiveLayoutId(legacyStashUiDefaultHome: Boolean): String {
        ensureLoaded()
        return HomeLayoutCodec.resolveActiveLayoutId(_state.value, legacyStashUiDefaultHome)
    }

    fun savedLayouts(): List<SavedHomeLayout> {
        ensureLoaded()
        return _state.value.layouts
    }

    fun findLayout(id: String): SavedHomeLayout? {
        ensureLoaded()
        return _state.value.layouts.firstOrNull { it.id == id }
    }

    fun setActiveLayout(
        layoutId: String,
        currentServerRows: List<Map<String, Any?>>? = null,
        defaultSnapshotName: String = "Saved Customisation",
    ) {
        ensureLoaded()
        synchronized(this) {
            val ts = nextTimestamp()
            val withSnapshot =
                HomeLayoutCodec.snapshotServerIfNeeded(
                    state = _state.value,
                    targetLayoutId = layoutId,
                    currentServerRows = currentServerRows,
                    defaultSnapshotName = defaultSnapshotName,
                    nowMs = ts,
                )
            val resolvedId =
                if (layoutId == HomeLayoutIds.SERVER ||
                    layoutId == HomeLayoutIds.STASH_UI ||
                    withSnapshot.layouts.any { it.id == layoutId }
                ) {
                    layoutId
                } else {
                    HomeLayoutIds.SERVER
                }
            _state.value =
                withSnapshot.copy(
                    activeLayoutId = resolvedId,
                    stateUpdatedAt = ts,
                )
            persist()
        }
    }

    fun saveNewLayout(
        name: String,
        rows: List<Map<String, Any?>>,
        activate: Boolean = true,
        currentServerRowsToPreserve: List<Map<String, Any?>>? = null,
        defaultSnapshotName: String = "Saved Customisation",
    ): SavedHomeLayout {
        ensureLoaded()
        return synchronized(this) {
            val ts = nextTimestamp()
            val base =
                if (activate) {
                    HomeLayoutCodec.snapshotServerIfNeeded(
                        state = _state.value,
                        targetLayoutId = "new_custom",
                        currentServerRows = currentServerRowsToPreserve,
                        defaultSnapshotName = defaultSnapshotName,
                        nowMs = ts,
                    )
                } else {
                    _state.value
                }
            val uniqueName = HomeLayoutCodec.deduplicateName(name, base.layouts.map { it.name })
            val normalizedRows = rows.map { HomeLayoutCodec.jsonObjectToMap(HomeLayoutCodec.mapToJsonObject(it)) }
            val created =
                SavedHomeLayout(
                    id = UUID.randomUUID().toString(),
                    name = uniqueName,
                    rows = normalizedRows,
                    updatedAt = ts,
                )
            _state.value =
                base.copy(
                    activeLayoutId = if (activate) created.id else base.activeLayoutId,
                    layouts = base.layouts + created,
                    stateUpdatedAt = if (activate) ts else base.stateUpdatedAt,
                )
            persist()
            created
        }
    }

    fun updateLayout(
        id: String,
        rows: List<Map<String, Any?>>,
        name: String? = null,
        activate: Boolean = true,
    ): SavedHomeLayout? {
        ensureLoaded()
        return synchronized(this) {
            val current = _state.value
            val idx = current.layouts.indexOfFirst { it.id == id }
            if (idx < 0) return null
            val existing = current.layouts[idx]
            val ts = nextTimestamp(existing.updatedAt)
            val normalizedRows = rows.map { HomeLayoutCodec.jsonObjectToMap(HomeLayoutCodec.mapToJsonObject(it)) }
            val updatedName =
                name?.trim()?.takeIf { it.isNotEmpty() } ?: existing.name
            val updated =
                existing.copy(
                    name = updatedName,
                    rows = normalizedRows,
                    updatedAt = ts,
                )
            val newList = current.layouts.toMutableList().apply { set(idx, updated) }
            _state.value =
                current.copy(
                    activeLayoutId = if (activate) id else current.activeLayoutId,
                    layouts = newList,
                    stateUpdatedAt = if (activate) ts else current.stateUpdatedAt,
                )
            persist()
            updated
        }
    }

    fun renameLayout(
        id: String,
        newName: String,
    ): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return false
        ensureLoaded()
        return synchronized(this) {
            val current = _state.value
            val idx = current.layouts.indexOfFirst { it.id == id }
            if (idx < 0) return false
            val otherNames = current.layouts.filterIndexed { i, _ -> i != idx }.map { it.name }
            val unique = HomeLayoutCodec.deduplicateName(trimmed, otherNames)
            val existing = current.layouts[idx]
            val ts = nextTimestamp(existing.updatedAt)
            val updated = existing.copy(name = unique, updatedAt = ts)
            val newList = current.layouts.toMutableList().apply { set(idx, updated) }
            _state.value = current.copy(layouts = newList)
            persist()
            true
        }
    }

    fun deleteLayout(id: String): Boolean {
        ensureLoaded()
        return synchronized(this) {
            val current = _state.value
            val existing = current.layouts.firstOrNull { it.id == id } ?: return false
            val ts = nextTimestamp(existing.updatedAt)
            val newList = current.layouts.filterNot { it.id == id }
            val wasActive = current.activeLayoutId == id
            val nextActive = if (wasActive) HomeLayoutIds.SERVER else current.activeLayoutId
            val nextDeleted = current.deletedLayoutIds.toMutableMap().apply { put(id, ts) }
            _state.value =
                current.copy(
                    activeLayoutId = nextActive,
                    layouts = newList,
                    stateUpdatedAt = if (wasActive) ts else current.stateUpdatedAt,
                    deletedLayoutIds = nextDeleted,
                )
            persist()
            true
        }
    }

    /**
     * Merges cached server `stashoidHomeLayouts` into the local store for [server].
     * When [canWriteServer] is true and local has newer changes (or the server had nothing yet),
     * pushes the merged state back to [server].
     */
    suspend fun syncFromServer(
        server: StashServer,
        canWriteServer: Boolean,
    ): Boolean =
        syncMutex.withLock {
            selectServer(server)
            val rawRemote = server.serverPreferences.uiConfiguration?.getCaseInsensitive(SERVER_UI_KEY)
            val remote = HomeLayoutCodec.fromServerValue(rawRemote)
            val local = _state.value
            if (remote != null) {
                val mergeResult = HomeLayoutCodec.mergeStates(local = local, remote = remote)
                val changedLocal = mergeResult.merged != local
                if (changedLocal) {
                    synchronized(this) {
                        _state.value = mergeResult.merged
                        currentServerKey = server.serverPreferences.serverKey
                        loaded = true
                        persist()
                    }
                }
                if (mergeResult.shouldPushToServer && canWriteServer) {
                    pushStateLocked(server, mergeResult.merged)
                }
                changedLocal
            } else {
                if (
                    canWriteServer &&
                    (local.layouts.isNotEmpty() || local.activeLayoutId != null || local.deletedLayoutIds.isNotEmpty())
                ) {
                    pushStateLocked(server, local)
                }
                false
            }
        }

    suspend fun pushToServer(server: StashServer): Boolean =
        syncMutex.withLock {
            selectServer(server)
            pushStateLocked(server, _state.value)
        }

    fun pushToServerAsync(server: StashServer) {
        syncScope.launch {
            pushToServer(server)
        }
    }

    private suspend fun pushStateLocked(
        server: StashServer,
        state: HomeLayoutState,
    ): Boolean =
        try {
            withContext(Dispatchers.IO) {
                val encoded = HomeLayoutCodec.encodeState(state)
                MutationEngine(server).setHomeLayouts(encoded)
                runCatching { server.updateServerPrefs() }
                    .onFailure { ex ->
                        if (ex is CancellationException) throw ex
                        Log.w(TAG, "Pushed home layouts but failed refreshing serverPrefs", ex)
                    }
            }
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            Log.w(TAG, "Failed pushing home layouts to server; will retry on next sync", ex)
            false
        }

    fun layoutDisplayName(
        layoutId: String,
        serverLabel: String,
        stashUiLabel: String,
    ): String =
        when (layoutId) {
            HomeLayoutIds.SERVER -> serverLabel
            HomeLayoutIds.STASH_UI -> stashUiLabel
            else -> findLayout(layoutId)?.name ?: serverLabel
        }

    private fun nextTimestamp(minExclusive: Long = 0L): Long {
        val current = _state.value
        val currentMax =
            maxOf(
                current.stateUpdatedAt,
                current.layouts.maxOfOrNull { it.updatedAt } ?: 0L,
                current.deletedLayoutIds.values.maxOrNull() ?: 0L,
                minExclusive,
            )
        return maxOf(System.currentTimeMillis(), currentMax + 1L)
    }

    private fun prefs() =
        StashApplication.getApplication().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun ensureLoaded() {
        val server = runCatching { StashServer.getCurrentStashServer() }.getOrNull()
        if (server != null) {
            selectServer(server)
            return
        }
        if (loaded) return
        synchronized(this) {
            if (!loaded) {
                val raw = runCatching { prefs().getString(KEY_STATE_JSON, null) }.getOrNull()
                _state.value = HomeLayoutCodec.decodeState(raw)
                loaded = true
            }
        }
    }

    private fun persist() {
        runCatching {
            val encoded = HomeLayoutCodec.encodeState(_state.value)
            val key = currentServerKey?.let { KEY_STATE_PREFIX + it } ?: KEY_STATE_JSON
            prefs().edit { putString(key, encoded) }
        }.onFailure { ex ->
            Log.e(TAG, "Failed to persist home layout state", ex)
        }
    }
}

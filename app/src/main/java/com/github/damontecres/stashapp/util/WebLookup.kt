// Online lookups for GigVault: festival details (Wikipedia, MusicBrainz) and addresses (OpenStreetMap Nominatim).
package com.github.damontecres.stashapp.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object WebLookup {
    data class FestivalInfo(
        val source: String, // "Wikipedia" or "MusicBrainz"
        val title: String,
        val description: String?,
        val details: String?,
        val url: String?,
        val imageUrl: String?,
        val date: String?, // yyyy-MM-dd or yyyy
        val location: String?
    )

    data class Place(
        val displayName: String,
        val lat: Double,
        val lon: Double
    )

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header(
                        "User-Agent",
                        "GigVault/1.0 (Android TV; https://github.com/damontecres/StashAppAndroidTV)"
                    )
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    private fun JSONObject.str(key: String): String? {
        val value = optString(key, null)
        return if (value.isNullOrBlank()) null else value
    }

    suspend fun searchFestival(query: String): List<FestivalInfo> = withContext(Dispatchers.IO) {
        val results = mutableListOf<FestivalInfo>()

        runCatching {
            results.addAll(wikiSearch(query))
        }

        runCatching {
            results.addAll(mbSearch(query))
        }

        results
    }

    private suspend fun wikiSearch(query: String): List<FestivalInfo> {
        val list = mutableListOf<FestivalInfo>()
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchUrl = "https://en.wikipedia.org/w/rest.php/v1/search/page?q=$encodedQuery&limit=5"

        val searchResponse = executeGet(searchUrl)
        val searchJson = JSONObject(searchResponse)
        val pages = searchJson.optJSONArray("pages") ?: return emptyList()

        for (i in 0 until pages.length()) {
            val page = pages.getJSONObject(i)
            val key = page.getString("key")
            val title = page.getString("title")
            val encodedKey = URLEncoder.encode(key, "UTF-8").replace("+", "%20")
            val summaryUrl =
                "https://en.wikipedia.org/api/rest_v1/page/summary/$encodedKey"

            val summaryJson = runCatching { JSONObject(executeGet(summaryUrl)) }.getOrNull() ?: continue

            if ("disambiguation" == summaryJson.str("type")) continue

            val desc = summaryJson.str("description")
            val extract = summaryJson.str("extract")
            val url = summaryJson.optJSONObject("content_urls")
                ?.optJSONObject("desktop")
                ?.str("page")

            val imgSource = summaryJson.optJSONObject("originalimage")?.str("source")
                ?: summaryJson.optJSONObject("thumbnail")?.str("source")

            val coordinates = summaryJson.optJSONObject("coordinates")
            val location = if (coordinates != null) {
                val lat = coordinates.optDouble("lat", Double.NaN)
                val lon = coordinates.optDouble("lon", Double.NaN)
                if (!lat.isNaN() && !lon.isNaN()) {
                    runCatching { reverseGeocode(lat, lon) }.getOrNull()
                } else null
            } else null

            list.add(
                FestivalInfo(
                    source = "Wikipedia",
                    title = summaryJson.str("title") ?: title,
                    description = desc,
                    details = extract,
                    url = url,
                    imageUrl = imgSource,
                    date = null,
                    location = location
                )
            )
        }
        return list
    }

    private suspend fun mbSearch(query: String): List<FestivalInfo> {
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchUrl =
            "https://musicbrainz.org/ws/2/event?query=$encodedQuery&fmt=json&limit=5"

        musicBrainzDelay() // respect rate limit
        val searchResponse = executeGet(searchUrl)
        val searchJson = JSONObject(searchResponse)
        val events = searchJson.optJSONArray("events") ?: return emptyList()

        val results = mutableListOf<FestivalInfo>()

        for (i in 0 until events.length()) {
            val event = events.getJSONObject(i)
            val id = event.getString("id")
            val name = event.getString("name")
            val type = event.str("type")
            val disambiguation = event.str("disambiguation")
            val description = when {
                type != null && disambiguation != null -> "$type ($disambiguation)"
                type != null -> type
                else -> null
            }
            val date = event.optJSONObject("life-span")?.str("begin")
            val url = "https://musicbrainz.org/event/$id"

            results.add(
                FestivalInfo(
                    source = "MusicBrainz",
                    title = name,
                    description = description,
                    details = null,
                    url = url,
                    imageUrl = null,
                    date = date,
                    location = null // will be set later for first 3
                )
            )
        }

        // Enhance first 3 events with location
        for (i in 0 until minOf(results.size, 3)) {
            val eventId = events.getJSONObject(i).getString("id")
            val location = runCatching { fetchMbEventLocation(eventId) }.getOrNull()
            results[i] = results[i].copy(location = location)
        }

        return results
    }

    private suspend fun fetchMbEventLocation(id: String): String? {
        val url = "https://musicbrainz.org/ws/2/event/$id?inc=place-rels+area-rels&fmt=json"
        musicBrainzDelay()
        val response = executeGet(url)
        val json = JSONObject(response)
        val relations = json.optJSONArray("relations") ?: return null

        for (i in 0 until relations.length()) {
            val relation = relations.getJSONObject(i)
            val place = relation.optJSONObject("place") ?: continue
            val placeName = place.str("name") ?: continue
            val area = place.optJSONObject("area")
            val areaName = area?.str("name")
            return if (areaName != null) "$placeName, $areaName" else placeName
        }
        return null
    }

    private suspend fun musicBrainzDelay() {
        delay(1100L)
    }

    private val UK_POSTCODE_REGEX = Regex("""\b[A-Z]{1,2}\d[A-Z\d]?\s*\d[A-Z]{2}\b""", RegexOption.IGNORE_CASE)

    private fun buildPlaceFallbackQueries(query: String): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val candidates = linkedSetOf(trimmed)
        val parts = trimmed.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val postcode = UK_POSTCODE_REGEX.find(trimmed)?.value?.trim()
        if (parts.size >= 2) {
            val nonPostcodes = parts.filterNot { UK_POSTCODE_REGEX.matches(it) }
            if (nonPostcodes.size >= 2) {
                // e.g. "Cwmbran RFC, Cwmbran"
                candidates += "${nonPostcodes.first()}, ${nonPostcodes.last()}"
            }
            if (parts.size >= 3) {
                // Drop street/prefix noise like "Off Station Road"
                candidates += parts.drop(1).joinToString(", ")
            }
        }
        if (!postcode.isNullOrBlank()) {
            candidates += postcode
        }
        return candidates.toList()
    }

    suspend fun searchPlaces(query: String): List<Place> = withContext(Dispatchers.IO) {
        val candidates = buildPlaceFallbackQueries(query)
        for ((index, candidate) in candidates.withIndex()) {
            if (index > 0) delay(1100L)
            val encodedQuery = URLEncoder.encode(candidate, "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?q=$encodedQuery&format=jsonv2&limit=8&addressdetails=0"
            val response = executeGet(url)
            val jsonArray = JSONArray(response)
            if (jsonArray.length() > 0) {
                val places = mutableListOf<Place>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val displayName = obj.getString("display_name")
                    val lat = obj.getString("lat").toDouble()
                    val lon = obj.getString("lon").toDouble()
                    places.add(Place(displayName, lat, lon))
                }
                return@withContext places
            }
        }
        emptyList()
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        val url = "https://nominatim.openstreetmap.org/reverse?lat=$lat&lon=$lon&format=jsonv2&zoom=10"
        val response = executeGet(url)
        JSONObject(response).str("display_name")
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Unexpected code ${response.code}")
            return response.body?.string() ?: throw IOException("Empty response body")
        }
    }
}

package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.util.DiscoverPerformerRef
import com.github.damontecres.stashapp.util.DiscoverScene
import com.github.damontecres.stashapp.util.DiscoverSort
import com.github.damontecres.stashapp.util.DiscoverStudioOption
import com.github.damontecres.stashapp.util.DiscoverUtils
import com.github.damontecres.stashapp.util.StashBoxConfig
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert
import org.junit.Test

class DiscoverEngineTest {
    @Test
    fun `sortStashBoxes prioritizes StashDB then PornDB then JavStash`() {
        val input =
            listOf(
                StashBoxConfig(name = "FansDB", endpoint = "https://fansdb.cc/graphql"),
                StashBoxConfig(name = "JavStash", endpoint = "https://javstash.org/graphql"),
                StashBoxConfig(name = "ThePornDB", endpoint = "https://theporndb.net/graphql"),
                StashBoxConfig(name = "StashDB.org", endpoint = "https://stashdb.org/graphql"),
            )
        val sorted = DiscoverUtils.sortStashBoxes(input).map { it.name }
        Assert.assertEquals(
            listOf("StashDB.org", "ThePornDB", "JavStash", "FansDB"),
            sorted,
        )
    }

    @Test
    fun `buildPerformerWebUrl and buildSceneWebUrl strip graphql suffix`() {
        Assert.assertEquals(
            "https://stashdb.org/performers/abc-123",
            DiscoverUtils.buildPerformerWebUrl("https://stashdb.org/graphql/", "abc-123"),
        )
        Assert.assertEquals(
            "https://stashdb.org/scenes/xyz-789",
            DiscoverUtils.buildSceneWebUrl("https://stashdb.org/GRAPHQL", "xyz-789"),
        )
    }

    @Test
    fun `pickBestCoverUrl prefers widest landscape image over portrait or invalid URLs`() {
        val images =
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("url", "not-a-url")
                        put("width", 1920)
                        put("height", 1080)
                    },
                )
                add(
                    buildJsonObject {
                        put("url", "https://stashdb.org/images/portrait.jpg")
                        put("width", 800)
                        put("height", 1200)
                    },
                )
                add(
                    buildJsonObject {
                        put("url", "https://stashdb.org/images/wide-sd.jpg")
                        put("width", 640)
                        put("height", 360)
                    },
                )
                add(
                    buildJsonObject {
                        put("url", "https://stashdb.org/images/wide-hd.jpg")
                        put("width", 1280)
                        put("height", 720)
                    },
                )
            }
        Assert.assertEquals("https://stashdb.org/images/wide-hd.jpg", DiscoverUtils.pickBestCoverUrl(images))
    }

    @Test
    fun `extractStashUiWhisparrConfig parses JSON string and object variants`() {
        val asString =
            """
            {
              "data": {
                "configuration": {
                  "plugins": {
                    "stashui": {
                      "ssd": "{\"whisparrUrl\":\"http://192.168.1.172:6970\",\"whisparrApiKey\":\"secret123\",\"whisparrProfile\":\"4\"}"
                    }
                  }
                }
              }
            }
            """.trimIndent()
        val parsedString = DiscoverUtils.extractStashUiWhisparrConfig(asString)
        Assert.assertNotNull(parsedString)
        Assert.assertEquals("http://192.168.1.172:6970", parsedString!!.url)
        Assert.assertEquals("secret123", parsedString.apiKey)
        Assert.assertEquals(4, parsedString.defaultProfileId)
        Assert.assertTrue(parsedString.fromStashUiPlugin)

        val asObject =
            """
            {
              "data": {
                "configuration": {
                  "plugins": {
                    "stashui": {
                      "ssd": {
                        "whisparrUrl": "http://localhost:6970",
                        "whisparrApiKey": "abc",
                        "whisparrProfile": 2
                      }
                    }
                  }
                }
              }
            }
            """.trimIndent()
        val parsedObj = DiscoverUtils.extractStashUiWhisparrConfig(asObject)
        Assert.assertNotNull(parsedObj)
        Assert.assertEquals("http://localhost:6970", parsedObj!!.url)
        Assert.assertEquals(2, parsedObj.defaultProfileId)

        val missingKey =
            """
            {"data":{"configuration":{"plugins":{"stashui":{"ssd":"{\"jackettApiKey\":\"only\"}"}}}}}
            """.trimIndent()
        Assert.assertNull(DiscoverUtils.extractStashUiWhisparrConfig(missingKey))
    }

    @Test
    fun `buildWhisparrAddPayload merges lookup movie and builds fallback payload`() {
        val scene =
            DiscoverScene(
                id = "01a219a8-8838-7a76-994f-49c2991c279d",
                title = "Epiphany",
                date = "2026-11-26",
                endpoint = "https://stashdb.org/graphql",
            )
        val lookup =
            buildJsonObject {
                put("title", "Epiphany")
                put("foreignId", scene.id)
                put("stashId", scene.id)
                put("studioTitle", "Deeper")
                put("itemType", "scene")
            }
        val merged = DiscoverUtils.buildWhisparrAddPayload(lookup, scene, 1, "/data/media/stash1/videos")
        Assert.assertEquals("Deeper", merged["studioTitle"]?.jsonPrimitive?.content)
        Assert.assertEquals(1, merged["qualityProfileId"]?.jsonPrimitive?.int)
        Assert.assertEquals("/data/media/stash1/videos", merged["rootFolderPath"]?.jsonPrimitive?.content)
        Assert.assertTrue(merged["monitored"]!!.jsonPrimitive.boolean)
        Assert.assertTrue(merged["addOptions"]!!.jsonObject["searchForMovie"]!!.jsonPrimitive.boolean)

        val fallback = DiscoverUtils.buildWhisparrAddPayload(null, scene, 3, "/videos")
        Assert.assertEquals(scene.id, fallback["stashId"]?.jsonPrimitive?.content)
        Assert.assertEquals(scene.id, fallback["foreignId"]?.jsonPrimitive?.content)
        Assert.assertEquals(2026, fallback["year"]?.jsonPrimitive?.int)
        Assert.assertEquals(3, fallback["qualityProfileId"]?.jsonPrimitive?.int)
        Assert.assertEquals("/videos", fallback["rootFolderPath"]?.jsonPrimitive?.content)
    }

    @Test
    fun `formatDuration formats seconds into mm_ss and h_mm_ss`() {
        Assert.assertNull(DiscoverUtils.formatDuration(null))
        Assert.assertNull(DiscoverUtils.formatDuration(0))
        Assert.assertEquals("43:12", DiscoverUtils.formatDuration(43 * 60 + 12))
        Assert.assertEquals("1:05:09", DiscoverUtils.formatDuration(3600 + 5 * 60 + 9))
    }

    @Test
    fun `buildStudioWebUrl strips graphql suffix`() {
        Assert.assertEquals(
            "https://stashdb.org/studios/stu-123",
            DiscoverUtils.buildStudioWebUrl("https://stashdb.org/graphql/", "stu-123"),
        )
        Assert.assertEquals(
            "https://theporndb.net/studios/stu-999",
            DiscoverUtils.buildStudioWebUrl("https://theporndb.net/GRAPHQL", " stu-999 "),
        )
    }

    @Test
    fun `buildSceneQueryInputJson encodes single or multiple studio filters and performers`() {
        val singleStudio =
            DiscoverUtils.buildSceneQueryInputJson(
                page = 1,
                perPage = 24,
                sort = DiscoverSort.TRENDING,
                performerStashIds = listOf("perf-1"),
                studioStashId = "stu-single",
                studioStashIds = listOf("stu-a", "stu-b"),
            )
        val studiosVal =
            singleStudio["studios"]!!.jsonObject["value"]!!.jsonArray.map {
                it.jsonPrimitive.content
            }
        Assert.assertEquals(listOf("stu-single"), studiosVal)
        Assert.assertEquals("INCLUDES", singleStudio["studios"]!!.jsonObject["modifier"]!!.jsonPrimitive.content)

        val perfVal =
            singleStudio["performers"]!!.jsonObject["value"]!!.jsonArray.map {
                it.jsonPrimitive.content
            }
        Assert.assertEquals(listOf("perf-1"), perfVal)

        val multiStudios =
            DiscoverUtils.buildSceneQueryInputJson(
                page = 2,
                perPage = 24,
                sort = DiscoverSort.DATE,
                studioStashIds = listOf("stu-a", "stu-b"),
            )
        val multiVal =
            multiStudios["studios"]!!.jsonObject["value"]!!.jsonArray.map {
                it.jsonPrimitive.content
            }
        Assert.assertEquals(listOf("stu-a", "stu-b"), multiVal)
        Assert.assertNull(multiStudios["performers"])
    }

    @Test
    fun `buildSceneQueryInputJson date sorts set direction and performer text search`() {
        val newToOld = DiscoverUtils.buildSceneQueryInputJson(page = 1, perPage = 24, sort = DiscoverSort.DATE)
        Assert.assertEquals("DATE", newToOld["sort"]!!.jsonPrimitive.content)
        Assert.assertEquals("DESC", newToOld["direction"]!!.jsonPrimitive.content)

        val oldToNew =
            DiscoverUtils.buildSceneQueryInputJson(
                page = 1,
                perPage = 24,
                sort = DiscoverSort.DATE_ASC,
                searchText = " doggy ",
                performerStashId = "perf-1",
            )
        Assert.assertEquals("DATE", oldToNew["sort"]!!.jsonPrimitive.content)
        Assert.assertEquals("ASC", oldToNew["direction"]!!.jsonPrimitive.content)
        Assert.assertEquals("doggy", oldToNew["text"]!!.jsonPrimitive.content)
        Assert.assertEquals(
            listOf("perf-1"),
            oldToNew["performers"]!!.jsonObject["value"]!!.jsonArray.map { it.jsonPrimitive.content },
        )
    }

    @Test
    fun `parseStudiosResponse parses studios and optional parent studio`() {
        val json =
            """
            {
              "data": {
                "queryStudios": {
                  "count": 2,
                  "studios": [
                    {
                      "id": "s-1",
                      "name": "Deeper",
                      "parent": { "id": "p-1", "name": "Vixen Media Group" }
                    },
                    {
                      "id": "s-2",
                      "name": "Brazzers",
                      "parent": null
                    }
                  ]
                }
              }
            }
            """.trimIndent()
        val parsed = DiscoverUtils.parseStudiosResponse(json)
        Assert.assertEquals(2, parsed.size)
        Assert.assertEquals("s-1", parsed[0].stashId)
        Assert.assertEquals("Deeper", parsed[0].name)
        Assert.assertEquals("Vixen Media Group", parsed[0].parentName)
        Assert.assertEquals("s-2", parsed[1].stashId)
        Assert.assertEquals("Brazzers", parsed[1].name)
        Assert.assertNull(parsed[1].parentName)

        Assert.assertTrue(DiscoverUtils.parseStudiosResponse("not json").isEmpty())
    }

    @Test
    fun `parseScenePerformers extracts names, ids, and deduplicated refs`() {
        val perfArr =
            buildJsonArray {
                add(
                    buildJsonObject {
                        put(
                            "performer",
                            buildJsonObject {
                                put("id", "perf-1")
                                put("name", "Jane Doe")
                            },
                        )
                    },
                )
                add(
                    buildJsonObject {
                        put(
                            "performer",
                            buildJsonObject {
                                put("id", "perf-1")
                                put("name", "Jane Doe")
                            },
                        )
                    },
                )
                add(
                    buildJsonObject {
                        put(
                            "performer",
                            buildJsonObject {
                                put("name", "Unlinked Name")
                            },
                        )
                    },
                )
                add(
                    buildJsonObject {
                        put(
                            "performer",
                            buildJsonObject {
                                put("id", "perf-2")
                                put("name", "John Smith")
                            },
                        )
                    },
                )
            }

        val (names, ids, refs) = DiscoverUtils.parseScenePerformers(perfArr)
        Assert.assertEquals(listOf("Jane Doe", "Jane Doe", "Unlinked Name", "John Smith"), names)
        Assert.assertEquals(listOf("perf-1", "perf-1", "perf-2"), ids)
        Assert.assertEquals(
            listOf(
                DiscoverPerformerRef(stashId = "perf-1", name = "Jane Doe"),
                DiscoverPerformerRef(stashId = "perf-2", name = "John Smith"),
            ),
            refs,
        )

        val (eNames, eIds, eRefs) = DiscoverUtils.parseScenePerformers(null)
        Assert.assertTrue(eNames.isEmpty() && eIds.isEmpty() && eRefs.isEmpty())
    }

    @Test
    fun `resolvedPerformerRefs prefers explicit refs and otherwise zips names and ids`() {
        val explicitScene =
            DiscoverScene(
                id = "scene-1",
                title = "Explicit",
                performers = listOf("Ignored"),
                performerIds = listOf("ignored-id"),
                performerRefs = listOf(DiscoverPerformerRef(stashId = "p-99", name = "Preferred")),
                endpoint = "https://stashdb.org/graphql",
            )
        Assert.assertEquals(
            listOf(DiscoverPerformerRef(stashId = "p-99", name = "Preferred")),
            explicitScene.resolvedPerformerRefs(),
        )

        val zippedScene =
            DiscoverScene(
                id = "scene-2",
                title = "Zipped",
                performers = listOf("Alpha", "Alpha Dup", "Beta"),
                performerIds = listOf("p-1", "p-1", "p-2"),
                endpoint = "https://stashdb.org/graphql",
            )
        Assert.assertEquals(
            listOf(
                DiscoverPerformerRef(stashId = "p-1", name = "Alpha"),
                DiscoverPerformerRef(stashId = "p-2", name = "Beta"),
            ),
            zippedScene.resolvedPerformerRefs(),
        )
    }

    @Test
    fun `buildPerformerStashLink resolves box metadata and fallback host`() {
        val perf = DiscoverPerformerRef(stashId = "abc-123", name = "Jane Doe")
        val withBox =
            DiscoverUtils.buildPerformerStashLink(
                box = StashBoxConfig(name = "StashDB.org", endpoint = "https://stashdb.org/graphql"),
                endpoint = "https://stashdb.org/graphql",
                performer = perf,
            )
        Assert.assertEquals("StashDB.org", withBox.boxName)
        Assert.assertEquals("https://stashdb.org/graphql", withBox.endpoint)
        Assert.assertEquals("abc-123", withBox.stashId)
        Assert.assertEquals("https://stashdb.org/performers/abc-123", withBox.webUrl)

        val withoutBox =
            DiscoverUtils.buildPerformerStashLink(
                box = null,
                endpoint = "https://theporndb.net/graphql/",
                performer = perf,
            )
        Assert.assertEquals("theporndb.net", withoutBox.boxName)
        Assert.assertEquals("https://theporndb.net/graphql/", withoutBox.endpoint)
        Assert.assertEquals("https://theporndb.net/performers/abc-123", withoutBox.webUrl)
    }

    @Test
    fun `resolvedStudioOption returns trimmed option only when studio and studioId exist`() {
        val valid =
            DiscoverScene(
                id = "scene-10",
                title = "Studio Test",
                studio = "  Deeper ",
                studioId = " stu-42 ",
                endpoint = "https://stashdb.org/graphql",
            )
        Assert.assertEquals(
            DiscoverStudioOption(stashId = "stu-42", name = "Deeper"),
            valid.resolvedStudioOption(),
        )

        val missingId = valid.copy(studioId = "   ")
        val missingName = valid.copy(studio = null)
        Assert.assertNull(missingId.resolvedStudioOption())
        Assert.assertNull(missingName.resolvedStudioOption())
    }

    @Test
    fun `buildStudioStashLink resolves box metadata and fallback host`() {
        val studio = DiscoverStudioOption(stashId = "stu-42", name = "Deeper")
        val withBox =
            DiscoverUtils.buildStudioStashLink(
                box = StashBoxConfig(name = "StashDB.org", endpoint = "https://stashdb.org/graphql"),
                endpoint = "https://stashdb.org/graphql",
                studio = studio,
            )
        Assert.assertEquals("StashDB.org", withBox.boxName)
        Assert.assertEquals("https://stashdb.org/graphql", withBox.endpoint)
        Assert.assertEquals("stu-42", withBox.stashId)
        Assert.assertEquals("https://stashdb.org/studios/stu-42", withBox.webUrl)

        val withoutBox =
            DiscoverUtils.buildStudioStashLink(
                box = null,
                endpoint = "https://theporndb.net/graphql/",
                studio = studio,
            )
        Assert.assertEquals("theporndb.net", withoutBox.boxName)
        Assert.assertEquals("https://theporndb.net/graphql/", withoutBox.endpoint)
        Assert.assertEquals("https://theporndb.net/studios/stu-42", withoutBox.webUrl)
    }
}

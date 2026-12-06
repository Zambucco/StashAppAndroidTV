package com.github.damontecres.stashapp.util

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverOverviewPipelineTest {
    private val ep = "https://stashdb.org/graphql"

    private fun scene(
        id: String,
        title: String = "Scene $id",
        date: String? = "2026-11-20",
        studioId: String? = "st1",
        studioName: String? = "Studio 1",
        perfRefs: List<DiscoverPerformerRef> = emptyList(),
        localId: String? = null,
    ) = DiscoverScene(
        id = id,
        title = title,
        date = date,
        studio = studioName,
        studioId = studioId,
        performers = perfRefs.map { it.name },
        performerIds = perfRefs.map { it.stashId },
        performerRefs = perfRefs,
        endpoint = ep,
        localSceneId = localId,
    )

    @Test
    fun `processPerformerReleases excludes owned, splits latest and upcoming, and soft caps per actor`() {
        val alice = DiscoverLinkedPerformer("loc-a", "p-alice", "Alice", "https://img/a.jpg", favorite = true)
        val bob = DiscoverLinkedPerformer("loc-b", "p-bob", "Bob", null, favorite = false)
        val today = "2026-12-03"

        val s1 = scene("s1", date = "2026-12-02", perfRefs = listOf(DiscoverPerformerRef("p-alice", "Alice")))
        val s2 = scene("s2", date = "2026-12-01", perfRefs = listOf(DiscoverPerformerRef("p-alice", "Alice")))
        // Multi-performer scene: Alice already has 2, but Bob has 0 -> soft cap keeps it!
        val s3 =
            scene(
                "s3",
                date = "2026-11-30",
                perfRefs = listOf(DiscoverPerformerRef("p-alice", "Alice"), DiscoverPerformerRef("p-bob", "Bob")),
            )
        // Only Alice, and Alice already has >= 2 -> capped out
        val s4 = scene("s4", date = "2026-11-29", perfRefs = listOf(DiscoverPerformerRef("p-alice", "Alice")))
        val owned = scene("s-owned", date = "2026-12-03", perfRefs = listOf(DiscoverPerformerRef("p-alice", "Alice")))
        val upFar = scene("up2", date = "2026-12-10", perfRefs = listOf(DiscoverPerformerRef("p-bob", "Bob")))
        val upNear = scene("up1", date = "2026-12-05", perfRefs = listOf(DiscoverPerformerRef("p-alice", "Alice")))

        val res =
            DiscoverOverviewPipeline.processPerformerReleases(
                rawScenes = listOf(s2, s1, s1, s3, s4, owned, upFar, upNear),
                linkedPerformers = listOf(alice, bob),
                ownedSceneIds = setOf("s-owned"),
                todayIso = today,
                capPerActor = 2,
            )

        assertEquals(listOf("s1", "s2", "s3", "s4"), res.allLatest.map { it.id })
        assertEquals(listOf("s1", "s2", "s3"), res.cappedLatest.map { it.id })
        assertEquals(listOf("up1", "up2"), res.allUpcoming.map { it.id })
        assertEquals("p-alice", res.actorsWithNew.first().performer.stashId)
        assertEquals(5, res.actorsWithNew.first().scenes.size)
        assertEquals(2, res.linkedCount)
    }

    @Test
    fun `buildCoStars excludes library performers, deduplicates scenes, and filters before cap`() {
        val alice = DiscoverLinkedPerformer("loc-a", "p-alice", "Alice", favorite = true)
        val bob = DiscoverLinkedPerformer("loc-b", "p-bob", "Bob", favorite = false)
        val claraRef = DiscoverPerformerRef("p-clara", "Clara", "https://img/clara.jpg")
        val dianaRef = DiscoverPerformerRef("p-diana", "Diana")

        // Same co-star + same scene appears in BOTH Alice and Bob groups -> must count once!
        val sharedScene =
            scene(
                "shared-1",
                date = "2026-12-01",
                perfRefs = listOf(DiscoverPerformerRef("p-alice", "Alice"), DiscoverPerformerRef("p-bob", "Bob"), claraRef),
            )
        val aliceSoloWithClara =
            scene(
                "alice-2",
                date = "2026-11-28",
                perfRefs = listOf(DiscoverPerformerRef("p-alice", "Alice"), claraRef),
            )
        val aliceWithDiana =
            scene(
                "alice-3",
                date = "2026-11-27",
                perfRefs = listOf(DiscoverPerformerRef("p-alice", "Alice"), dianaRef),
            )

        val groups =
            listOf(
                ActorReleaseGroup(alice, listOf(sharedScene, aliceSoloWithClara, aliceWithDiana), "2026-12-01"),
                ActorReleaseGroup(bob, listOf(sharedScene), "2026-12-01"),
            )
        val linkedIds = setOf("p-alice", "p-bob")

        val allCoStars = DiscoverOverviewPipeline.buildCoStars(groups, linkedIds)
        assertEquals(listOf("p-clara", "p-diana"), allCoStars.map { it.stashId })
        assertEquals(2, allCoStars[0].sceneCount)
        assertEquals("https://img/clara.jpg", allCoStars[0].imageUrl)
        assertEquals("with Alice +1", allCoStars[0].subtitle)
        assertEquals("with Alice", allCoStars[1].subtitle)

        // With perSourceCap = 1, only Clara passes initially, EXCEPT query = "Diana" filters BEFORE cap!
        val cappedNoQuery = DiscoverOverviewPipeline.buildCoStars(groups, linkedIds, perSourceCap = 1)
        assertEquals(listOf("p-clara"), cappedNoQuery.map { it.stashId })

        val searchedDiana = DiscoverOverviewPipeline.buildCoStars(groups, linkedIds, perSourceCap = 1, query = "dia")
        assertEquals(listOf("p-diana"), searchedDiana.map { it.stashId })
    }

    @Test
    fun `processStudioReleases excludes owned, groups by studio, and caps per studio`() {
        val st1 = DiscoverStudioOption("st1", "Studio One", favorite = true)
        val st2 = DiscoverStudioOption("st2", "Studio Two", favorite = true)

        val res =
            DiscoverOverviewPipeline.processStudioReleases(
                rawScenes =
                    listOf(
                        scene("a1", date = "2026-12-02", studioId = "st1", studioName = "Studio One"),
                        scene("a2", date = "2026-12-01", studioId = "st1", studioName = "Studio One"),
                        scene("a3", date = "2026-11-29", studioId = "st1", studioName = "Studio One"),
                        scene("b1", date = "2026-11-30", studioId = "st2", studioName = "Studio Two"),
                        scene("own", date = "2026-12-03", studioId = "st2", studioName = "Studio Two"),
                    ),
                favoriteStudios = listOf(st1, st2),
                ownedSceneIds = setOf("own"),
                capPerStudio = 2,
            )

        assertEquals(listOf("a1", "a2", "b1", "a3"), res.allScenes.map { it.id })
        assertEquals(listOf("a1", "a2", "b1"), res.cappedScenes.map { it.id })
        assertEquals(2, res.studioGroups.size)
        assertEquals("st1", res.studioGroups[0].first.stashId)
        assertEquals(3, res.studioGroups[0].second.size)
        assertEquals(2, res.favoriteStudioCount)
    }

    @Test
    fun `upcomingBadgeLabel formats future countdowns and returns null for past or today`() {
        val today = "2026-12-03"
        assertNull(DiscoverOverviewPipeline.upcomingBadgeLabel("2026-12-02", today))
        assertNull(DiscoverOverviewPipeline.upcomingBadgeLabel("2026-12-03", today))
        assertEquals("Tomorrow", DiscoverOverviewPipeline.upcomingBadgeLabel("2026-12-04", today))
        assertEquals("In 5d", DiscoverOverviewPipeline.upcomingBadgeLabel("2026-12-08", today))
        assertEquals("Upcoming", DiscoverOverviewPipeline.upcomingBadgeLabel("2027-06-01", today))
    }

    @Test
    fun `DiscoverUtils builds sinceDate filter and parses performer images`() {
        val input =
            DiscoverUtils.buildSceneQueryInputJson(
                page = 1,
                perPage = 100,
                sort = DiscoverSort.DATE,
                sinceDate = "2026-11-03",
            )
        val dateObj = input["date"]!!.jsonObject
        assertEquals("2026-11-03", dateObj["value"]!!.jsonPrimitive.content)
        assertEquals("GREATER_THAN", dateObj["modifier"]!!.jsonPrimitive.content)

        val perfJson =
            """
            [
              {
                "performer": {
                  "id": "p1",
                  "name": "Alice",
                  "images": [{"url": "https://cdn.stashdb.org/alice.jpg"}]
                }
              }
            ]
            """.trimIndent()
        val arr = DiscoverUtils.json.parseToJsonElement(perfJson) as JsonArray
        val (_, _, refs) = DiscoverUtils.parseScenePerformers(arr)
        assertEquals(1, refs.size)
        assertEquals("https://cdn.stashdb.org/alice.jpg", refs[0].imageUrl)
    }

    @Test
    fun `DiscoverUtils parsePerformersResponse parses queryPerformers payload`() {
        val body =
            """
            {
              "data": {
                "queryPerformers": {
                  "count": 2,
                  "performers": [
                    {
                      "id": "tp-1",
                      "name": "Jane Roe",
                      "gender": "FEMALE",
                      "birth_date": "1998-04-12",
                      "scene_count": 48,
                      "images": [{"url": "https://cdn.stashdb.org/jane.jpg"}]
                    }
                  ]
                }
              }
            }
            """.trimIndent()

        val rows = DiscoverUtils.parsePerformersResponse(body)
        assertEquals(1, rows.size)
        assertTrue(rows[0].stashId == "tp-1")
        assertEquals("Jane Roe", rows[0].name)
        assertEquals("FEMALE", rows[0].gender)
        assertEquals(48, rows[0].sceneCount)
        assertEquals("https://cdn.stashdb.org/jane.jpg", rows[0].imageUrl)
    }
}

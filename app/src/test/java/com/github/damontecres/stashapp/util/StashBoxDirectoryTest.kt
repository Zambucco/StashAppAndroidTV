package com.github.damontecres.stashapp.util

import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StashBoxDirectoryTest {
    @Test
    fun `buildPerformerQueryInputJson sets studio_id, performed_with, search, gender, and sort direction`() {
        val byStudio =
            DiscoverUtils.buildPerformerQueryInputJson(
                page = 2,
                perPage = 30,
                sort = StashBoxPerformerSort.SCENE_COUNT,
                searchName = "Jane",
                studioId = "st-42",
                performedWithId = "p-99",
                gender = "female",
            )
        assertEquals("2", byStudio["page"]!!.jsonPrimitive.content)
        assertEquals("30", byStudio["per_page"]!!.jsonPrimitive.content)
        assertEquals("SCENE_COUNT", byStudio["sort"]!!.jsonPrimitive.content)
        assertEquals("DESC", byStudio["direction"]!!.jsonPrimitive.content)
        assertEquals("Jane", byStudio["names"]!!.jsonPrimitive.content)
        assertEquals("st-42", byStudio["studio_id"]!!.jsonPrimitive.content)
        assertEquals("p-99", byStudio["performed_with"]!!.jsonPrimitive.content)
        assertEquals("FEMALE", byStudio["gender"]!!.jsonPrimitive.content)

        val byName =
            DiscoverUtils.buildPerformerQueryInputJson(
                page = 1,
                perPage = 24,
                sort = StashBoxPerformerSort.NAME,
                useSingleNameField = true,
                searchName = "Alex",
            )
        assertEquals("ASC", byName["direction"]!!.jsonPrimitive.content)
        assertEquals("Alex", byName["name"]!!.jsonPrimitive.content)
        assertTrue("names" !in byName)
    }

    @Test
    fun `buildStudioQueryInputJson handles hasParent, search, and sort direction`() {
        val networks =
            DiscoverUtils.buildStudioQueryInputJson(
                page = 1,
                perPage = 30,
                sort = StashBoxStudioSort.NAME,
                searchName = "MetArt",
                hasParent = false,
            )
        assertEquals("NAME", networks["sort"]!!.jsonPrimitive.content)
        assertEquals("ASC", networks["direction"]!!.jsonPrimitive.content)
        assertEquals("MetArt", networks["names"]!!.jsonPrimitive.content)
        assertEquals("false", networks["has_parent"]!!.jsonPrimitive.content)

        val newest =
            DiscoverUtils.buildStudioQueryInputJson(
                page = 3,
                perPage = 20,
                sort = StashBoxStudioSort.CREATED_AT,
            )
        assertEquals("CREATED_AT", newest["sort"]!!.jsonPrimitive.content)
        assertEquals("DESC", newest["direction"]!!.jsonPrimitive.content)
    }

    @Test
    fun `parsePerformerProfileResponse extracts bio, measurements, images, and sorted studios`() {
        val body =
            """
            {
              "data": {
                "findPerformer": {
                  "id": "p-123",
                  "name": "Alice Star",
                  "disambiguation": "US",
                  "aliases": ["Ally", "Alice S."],
                  "gender": "FEMALE",
                  "birth_date": "1996-05-10",
                  "age": 29,
                  "country": "USA",
                  "ethnicity": "CAUCASIAN",
                  "height": 168,
                  "band_size": 34,
                  "cup_size": "C",
                  "waist_size": 24,
                  "hip_size": 35,
                  "career_start_year": 2018,
                  "career_end_year": null,
                  "scene_count": 140,
                  "images": [
                    {"url": "https://cdn.stashdb.org/img1.jpg"},
                    {"url": "https://cdn.stashdb.org/img2.jpg"}
                  ],
                  "studios": [
                    {"scene_count": 12, "studio": {"id": "s-low", "name": "Indie Studio", "images": []}},
                    {"scene_count": 45, "studio": {"id": "s-top", "name": "Big Studio", "images": [{"url": "https://cdn.stashdb.org/bs.png", "width": 400, "height": 200}]}}
                  ]
                }
              }
            }
            """.trimIndent()

        val profile = DiscoverUtils.parsePerformerProfileResponse(body)
        assertNotNull(profile)
        profile!!
        assertEquals("p-123", profile.stashId)
        assertEquals("Alice Star", profile.name)
        assertEquals("US", profile.disambiguation)
        assertEquals(listOf("Ally", "Alice S."), profile.aliases)
        assertEquals("34C-24-35", profile.measurements)
        assertEquals(168, profile.heightCm)
        assertEquals(140, profile.sceneCount)
        assertEquals(listOf("https://cdn.stashdb.org/img1.jpg", "https://cdn.stashdb.org/img2.jpg"), profile.imageUrls)
        assertEquals(listOf("s-top", "s-low"), profile.studios.map { it.studioId })
        assertEquals(45, profile.studios[0].sceneCount)
        assertEquals("https://cdn.stashdb.org/bs.png", profile.studios[0].imageUrl)
    }

    @Test
    fun `parseStudioProfileResponse extracts logo, parent network, and subStudios`() {
        val body =
            """
            {
              "data": {
                "findStudio": {
                  "id": "st-sub",
                  "name": "Tushy Raw",
                  "aliases": ["TushyRaw"],
                  "urls": [{"url": "https://tushyraw.com"}],
                  "parent": {"id": "st-parent", "name": "Vixen Media Group"},
                  "images": [{"url": "https://cdn.stashdb.org/tr.png", "width": 800, "height": 300}],
                  "sub_studios": {
                    "studios": [
                      {"id": "sub-b", "name": "Beta Sub", "images": []},
                      {"id": "sub-a", "name": "Alpha Sub", "images": [{"url": "https://cdn.stashdb.org/sa.png", "width": 400, "height": 200}]}
                    ]
                  }
                }
              }
            }
            """.trimIndent()

        val profile = DiscoverUtils.parseStudioProfileResponse(body)
        assertNotNull(profile)
        profile!!
        assertEquals("st-sub", profile.stashId)
        assertEquals("Tushy Raw", profile.name)
        assertEquals(listOf("TushyRaw"), profile.aliases)
        assertEquals("st-parent", profile.parentId)
        assertEquals("Vixen Media Group", profile.parentName)
        assertEquals("https://cdn.stashdb.org/tr.png", profile.imageUrl)
        assertEquals(listOf("https://tushyraw.com"), profile.urls)
        assertEquals(listOf("Alpha Sub", "Beta Sub"), profile.subStudios.map { it.name })
        assertEquals("https://cdn.stashdb.org/sa.png", profile.subStudios[0].imageUrl)
    }

    @Test
    fun `parseStudiosPageResponse and parsePerformersPageResponse read counts and images`() {
        val studiosBody =
            """
            {
              "data": {
                "queryStudios": {
                  "count": 250,
                  "studios": [
                    {
                      "id": "st-1",
                      "name": "MetArt",
                      "parent": {"id": "net-1", "name": "MetArt Network"},
                      "images": [{"url": "https://cdn.stashdb.org/metart.png", "width": 500, "height": 200}]
                    }
                  ]
                }
              }
            }
            """.trimIndent()
        val sPage = DiscoverUtils.parseStudiosPageResponse(studiosBody, page = 2)
        assertEquals(250, sPage.count)
        assertEquals(2, sPage.page)
        assertEquals("MetArt Network", sPage.studios[0].parentName)
        assertEquals("https://cdn.stashdb.org/metart.png", sPage.studios[0].imageUrl)

        val perfBody =
            """
            {
              "data": {
                "queryPerformers": {
                  "count": 90,
                  "performers": [
                    {
                      "id": "p-1",
                      "name": "Jane Doe",
                      "gender": "FEMALE",
                      "birth_date": "1999-01-02",
                      "scene_count": 33,
                      "images": [{"url": "https://cdn.stashdb.org/jane.jpg"}]
                    }
                  ]
                }
              }
            }
            """.trimIndent()
        val pPage = DiscoverUtils.parsePerformersPageResponse(perfBody, page = 1)
        assertEquals(90, pPage.count)
        assertEquals("Jane Doe", pPage.performers[0].name)
        assertEquals(33, pPage.performers[0].sceneCount)
        assertEquals("https://cdn.stashdb.org/jane.jpg", pPage.performers[0].imageUrl)
    }

    @Test
    fun `shouldAutoLoadMore triggers near bottom only when idle with remaining pages`() {
        assertTrue(
            DiscoverUtils.shouldAutoLoadMore(
                lastVisibleIndex = 18,
                loadedCount = 24,
                totalCount = 100,
                loadingInitial = false,
                loadingMore = false,
            ),
        )
        assertFalse(
            DiscoverUtils.shouldAutoLoadMore(
                lastVisibleIndex = 10,
                loadedCount = 24,
                totalCount = 100,
                loadingInitial = false,
                loadingMore = false,
            ),
        )
        assertFalse(
            DiscoverUtils.shouldAutoLoadMore(
                lastVisibleIndex = 23,
                loadedCount = 24,
                totalCount = 100,
                loadingInitial = false,
                loadingMore = true,
            ),
        )
        assertFalse(
            DiscoverUtils.shouldAutoLoadMore(
                lastVisibleIndex = 23,
                loadedCount = 24,
                totalCount = 24,
                loadingInitial = false,
                loadingMore = false,
            ),
        )
        assertFalse(
            DiscoverUtils.shouldAutoLoadMore(
                lastVisibleIndex = 0,
                loadedCount = 0,
                totalCount = 100,
                loadingInitial = false,
                loadingMore = false,
            ),
        )
    }

    @Test
    fun `resolvePostLoadFocusKey hands off focus only when Load More was focused`() {
        assertNull(DiscoverUtils.resolvePostLoadFocusKey(false, "new-1", "old-24"))
        assertEquals("new-1", DiscoverUtils.resolvePostLoadFocusKey(true, "new-1", "old-24"))
        assertEquals("old-24", DiscoverUtils.resolvePostLoadFocusKey(true, null, "old-24"))
        assertEquals("old-24", DiscoverUtils.resolvePostLoadFocusKey(true, "  ", "old-24"))
    }

    @Test
    fun `shouldAutoLoadMore offsets visible index by headerItemCount`() {
        // Still inside header items (index 5 < headerItemCount 6)
        assertFalse(
            DiscoverUtils.shouldAutoLoadMore(
                lastVisibleIndex = 5,
                loadedCount = 24,
                totalCount = 100,
                loadingInitial = false,
                loadingMore = false,
                headerItemCount = 6,
            ),
        )
        // Content index 10 - 6 = 4 < (24 - 6 = 18)
        assertFalse(
            DiscoverUtils.shouldAutoLoadMore(
                lastVisibleIndex = 10,
                loadedCount = 24,
                totalCount = 100,
                loadingInitial = false,
                loadingMore = false,
                headerItemCount = 6,
            ),
        )
        // Content index 24 - 6 = 18 >= (24 - 6 = 18)
        assertTrue(
            DiscoverUtils.shouldAutoLoadMore(
                lastVisibleIndex = 24,
                loadedCount = 24,
                totalCount = 100,
                loadingInitial = false,
                loadingMore = false,
                headerItemCount = 6,
            ),
        )
    }

    @Test
    fun `performer directory sort defaults and available sorts depend on scope`() {
        assertEquals(
            StashBoxPerformerSort.POPULARITY,
            DiscoverUtils.defaultPerformerDirectorySort(studioId = null, performedWithId = null),
        )
        assertEquals(
            StashBoxPerformerSort.SCENE_COUNT,
            DiscoverUtils.defaultPerformerDirectorySort(studioId = "st-1", performedWithId = null),
        )
        assertEquals(
            StashBoxPerformerSort.SHARED_SCENE_COUNT,
            DiscoverUtils.defaultPerformerDirectorySort(studioId = null, performedWithId = "perf-1"),
        )

        val globalSorts = DiscoverUtils.availablePerformerSorts(performedWithId = null)
        assertFalse(StashBoxPerformerSort.SHARED_SCENE_COUNT in globalSorts)
        assertEquals(StashBoxPerformerSort.POPULARITY, globalSorts.first())

        val coStarSorts = DiscoverUtils.availablePerformerSorts(performedWithId = "perf-1")
        assertTrue(StashBoxPerformerSort.SHARED_SCENE_COUNT in coStarSorts)
        assertEquals(StashBoxPerformerSort.SHARED_SCENE_COUNT, coStarSorts.first())
    }

    @Test
    fun `parsePerformersPageResponse extracts studio and shared scoped scene counts`() {
        val studioScopedBody =
            """
            {
              "data": {
                "queryPerformers": {
                  "count": 20,
                  "performers": [
                    {
                      "id": "p-studio",
                      "name": "Alice Studio",
                      "scene_count": 672,
                      "studios": [{"scene_count": 12}],
                      "images": []
                    }
                  ]
                }
              }
            }
            """.trimIndent()
        val studioPage = DiscoverUtils.parsePerformersPageResponse(studioScopedBody)
        assertEquals(672, studioPage.performers[0].sceneCount)
        assertEquals(12, studioPage.performers[0].scopedSceneCount)
        assertEquals(
            "12 in studio",
            DiscoverUtils.formatPerformerCardBadge(
                sceneCount = studioPage.performers[0].sceneCount,
                scopedSceneCount = studioPage.performers[0].scopedSceneCount,
                isStudioScope = true,
                isCoStarScope = false,
            ),
        )

        val coStarScopedBody =
            """
            {
              "data": {
                "queryPerformers": {
                  "count": 5,
                  "performers": [
                    {
                      "id": "p-costar",
                      "name": "Bob CoStar",
                      "scene_count": 672,
                      "shared": {"count": 8},
                      "images": []
                    }
                  ]
                }
              }
            }
            """.trimIndent()
        val coStarPage = DiscoverUtils.parsePerformersPageResponse(coStarScopedBody)
        assertEquals(672, coStarPage.performers[0].sceneCount)
        assertEquals(8, coStarPage.performers[0].scopedSceneCount)
        assertEquals(
            "8 shared",
            DiscoverUtils.formatPerformerCardBadge(
                sceneCount = coStarPage.performers[0].sceneCount,
                scopedSceneCount = coStarPage.performers[0].scopedSceneCount,
                isStudioScope = false,
                isCoStarScope = true,
            ),
        )

        // Global directory & null scopedSceneCount fallback
        assertEquals(
            "672 scenes",
            DiscoverUtils.formatPerformerCardBadge(
                sceneCount = 672,
                scopedSceneCount = null,
                isStudioScope = false,
                isCoStarScope = false,
            ),
        )
        assertEquals(
            "672 scenes",
            DiscoverUtils.formatPerformerCardBadge(
                sceneCount = 672,
                scopedSceneCount = null,
                isStudioScope = true,
                isCoStarScope = false,
            ),
        )
    }
}

package com.github.damontecres.stashapp.ui.pages

import com.apollographql.apollo.api.Optional
import com.github.damontecres.stashapp.api.CountGroupRelationshipsQuery
import com.github.damontecres.stashapp.api.fragment.GroupRelationshipType
import com.github.damontecres.stashapp.suppliers.DataSupplierOverride
import com.github.damontecres.stashapp.suppliers.GroupRelationshipDataSupplier
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IncludeSubTogglesTest {
    private val tree =
        mapOf(
            "a" to listOf("a1", "a2"),
            "b" to listOf("b1"),
            "a1" to listOf("a11"),
            "a11" to listOf("a111"),
        )

    private fun children(parents: List<String>): List<String> = parents.flatMap { tree[it].orEmpty() }

    @Test
    fun collectsAllLevelsInBfsOrder() {
        val calls = mutableListOf<List<String>>()
        val result =
            runBlocking {
                collectDescendantIds(listOf("a", "b")) {
                    calls.add(it)
                    children(it)
                }
            }
        assertEquals(listOf("a", "b", "a1", "a2", "b1", "a11", "a111"), result)
        // One query per level
        assertEquals(listOf("a", "b"), calls.first())
    }

    @Test
    fun emptyRootDoesNotQuery() {
        var called = false
        val result =
            runBlocking {
                collectDescendantIds(emptyList()) {
                    called = true
                    emptyList()
                }
            }
        assertTrue(result.isEmpty())
        assertFalse(called)
    }

    @Test
    fun cyclesTerminate() {
        val result =
            runBlocking {
                collectDescendantIds(listOf("x")) { parents ->
                    parents.map { if (it == "x") "y" else "x" }
                }
            }
        assertEquals(listOf("x", "y"), result)
    }

    @Test
    fun depthAndIdCapsApply() {
        val depthCapped =
            runBlocking { collectDescendantIds(listOf("a"), maxDepth = 2) { children(it) } }
        assertEquals(listOf("a", "a1", "a2"), depthCapped)

        val idCapped =
            runBlocking {
                collectDescendantIds(listOf("root"), maxIds = 5) { parents ->
                    parents.flatMap { p -> (1..3).map { "$p-$it" } }
                }
            }
        assertEquals(5, idCapped.size)
        assertEquals("root", idCapped.first())
    }

    @Test
    fun groupCoverPathSelection() {
        assertNull(groupCoverPath(null, null, false))
        assertNull(groupCoverPath("", " ", true))
        assertEquals("front", groupCoverPath("front", null, true))
        assertEquals("back", groupCoverPath(null, "back", false))
        assertEquals("front", groupCoverPath("front", "back", false))
        assertEquals("back", groupCoverPath("front", "back", true))
        assertTrue(groupCoverCanFlip("front", "back"))
        assertFalse(groupCoverCanFlip(null, "back"))
        assertFalse(groupCoverCanFlip("front", ""))
    }

    @Test
    fun subGroupsToggleSetsDepth() {
        assertEquals(1, subGroupsDepth(false))
        assertEquals(-1, subGroupsDepth(true))

        val direct = GroupRelationshipDataSupplier("1", GroupRelationshipType.SUB)
        assertEquals(1, direct.createGroupFilter().containing_groups.getOrNull()!!.depth.getOrNull())
        val deep = GroupRelationshipDataSupplier("1", GroupRelationshipType.SUB, depth = -1)
        assertEquals(-1, deep.createGroupFilter().containing_groups.getOrNull()!!.depth.getOrNull())
        val containing = GroupRelationshipDataSupplier("1", GroupRelationshipType.CONTAINING, depth = -1)
        assertEquals(-1, containing.createGroupFilter().sub_groups.getOrNull()!!.depth.getOrNull())
    }

    @Test
    fun deepCountQueriesAllRelatedGroups() {
        val direct =
            GroupRelationshipDataSupplier("1", GroupRelationshipType.SUB)
                .createCountQuery(null) as CountGroupRelationshipsQuery
        assertEquals(listOf("1"), direct.ids)
        assertNull(direct.group_filter)

        val deep =
            GroupRelationshipDataSupplier("1", GroupRelationshipType.SUB, depth = -1)
                .createCountQuery(null) as CountGroupRelationshipsQuery
        assertNull(deep.ids)
        assertEquals(Optional.present(-1), deep.filter!!.per_page)
        assertEquals(
            -1,
            deep.group_filter!!
                .containing_groups
                .getOrNull()!!
                .depth
                .getOrNull(),
        )
    }

    @Test
    fun groupRelationshipOverrideRoundTrips() {
        // The app uses StashParcelable (needs an Android Parcel), so verify the generated serializer with Json.
        // GroupRelationship has a `type` property, so use a non-default class discriminator.
        val json = Json { classDiscriminator = "#class" }
        val deep: DataSupplierOverride = DataSupplierOverride.GroupRelationship("5", GroupRelationshipType.SUB, -1)
        val encoded = json.encodeToString(DataSupplierOverride.serializer(), deep)
        assertEquals(deep, json.decodeFromString(DataSupplierOverride.serializer(), encoded))

        // Previously serialized values without a depth still decode, as direct relationships
        val legacy = DataSupplierOverride.GroupRelationship("5", GroupRelationshipType.SUB)
        val legacyEncoded = json.encodeToString(DataSupplierOverride.serializer(), legacy)
        assertFalse(legacyEncoded.contains("depth"))
        assertEquals(1, (json.decodeFromString(DataSupplierOverride.serializer(), legacyEncoded) as DataSupplierOverride.GroupRelationship).depth)
    }
}

package com.github.damontecres.stashapp.util

import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.proto.InterfacePreferences
import com.github.damontecres.stashapp.ui.components.COMPACT_HEADER_ROW_COUNT
import com.github.damontecres.stashapp.ui.components.encodeQrMatrix
import com.github.damontecres.stashapp.ui.components.prefs.compactHeaderTypesWith
import com.github.damontecres.stashapp.ui.components.prefs.isCompactHeader
import com.github.damontecres.stashapp.ui.components.stashBoxPerformerUrl
import com.github.damontecres.stashapp.ui.components.visibleDetailRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StashBoxUrlTest {
    @Test
    fun `strips graphql suffix`() {
        assertEquals(
            "https://stashdb.org/performers/abc-123",
            stashBoxPerformerUrl("https://stashdb.org/graphql", "abc-123"),
        )
    }

    @Test
    fun `strips graphql suffix with trailing slash and case`() {
        assertEquals(
            "https://stashdb.org/performers/abc",
            stashBoxPerformerUrl("https://stashdb.org/GraphQL/", "abc"),
        )
    }

    @Test
    fun `endpoint without graphql suffix`() {
        assertEquals(
            "https://theporndb.net/performers/xyz",
            stashBoxPerformerUrl(" https://theporndb.net/ ", " xyz "),
        )
    }

    @Test
    fun `graphql in the middle of the path is kept`() {
        assertEquals(
            "https://example.com/graphql/v2/performers/id",
            stashBoxPerformerUrl("https://example.com/graphql/v2", "id"),
        )
    }

    @Test
    fun `qr matrix has a white quiet zone`() {
        val matrix = encodeQrMatrix(stashBoxPerformerUrl("https://stashdb.org/graphql", "abc-123"))
        // Version 1 QR is 21 modules + 2 * 4 quiet zone
        assertTrue(matrix.width >= 29)
        assertEquals(matrix.width, matrix.height)
        for (i in 0 until matrix.width) {
            for (q in 0 until 4) {
                assertFalse(matrix[i, q])
                assertFalse(matrix[q, i])
                assertFalse(matrix[i, matrix.height - 1 - q])
                assertFalse(matrix[matrix.width - 1 - q, i])
            }
        }
        // The top-left finder pattern starts right after the quiet zone
        assertTrue(matrix[4, 4])
    }

    @Test
    fun `compact header types toggle`() {
        val compacted = compactHeaderTypesWith(emptyList(), DataType.PERFORMER, true)
        assertEquals(listOf("PERFORMER"), compacted)
        assertEquals(listOf("PERFORMER"), compactHeaderTypesWith(compacted, DataType.PERFORMER, true))
        val both = compactHeaderTypesWith(compacted, DataType.TAG, true)
        assertEquals(listOf("PERFORMER", "TAG"), both)
        assertEquals(listOf("TAG"), compactHeaderTypesWith(both, DataType.PERFORMER, false))
        assertEquals(listOf("TAG"), compactHeaderTypesWith(listOf("TAG"), DataType.GROUP, false))
    }

    @Test
    fun `isCompactHeader reads per data type`() {
        val prefs =
            InterfacePreferences
                .newBuilder()
                .addAllCompactHeaderTypes(listOf(DataType.STUDIO.name))
                .build()
        assertTrue(prefs.isCompactHeader(DataType.STUDIO))
        assertFalse(prefs.isCompactHeader(DataType.PERFORMER))
        assertFalse(InterfacePreferences.getDefaultInstance().isCompactHeader(DataType.STUDIO))
    }

    @Test
    fun `visible detail rows`() {
        val rows = (1..6).toList()
        assertEquals(rows, visibleDetailRows(rows, false))
        assertEquals(rows.take(COMPACT_HEADER_ROW_COUNT), visibleDetailRows(rows, true))
        assertEquals(listOf(1, 2), visibleDetailRows(listOf(1, 2), true))
    }
}

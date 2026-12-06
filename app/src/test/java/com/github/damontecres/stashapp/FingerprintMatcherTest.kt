package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.util.DiscoverFingerprint
import com.github.damontecres.stashapp.util.FingerprintMatcher
import com.github.damontecres.stashapp.util.FingerprintMatcher.LocalFp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FingerprintMatcherTest {
    @Test
    fun `matches exact oshash and md5 case-insensitively`() {
        val result =
            FingerprintMatcher.match(
                stashDbScenes =
                    mapOf(
                        "sdb-a" to listOf(DiscoverFingerprint("OSHASH", "ABCDEF0123456789")),
                        "sdb-b" to listOf(DiscoverFingerprint("MD5", "d41d8cd98f00b204e9800998ecf8427e")),
                        "sdb-c" to listOf(DiscoverFingerprint("OSHASH", "1111111111111111")),
                    ),
                localScenes =
                    mapOf(
                        "10" to listOf(LocalFp("oshash", "abcdef0123456789")),
                        "20" to listOf(LocalFp("md5", "D41D8CD98F00B204E9800998ECF8427E")),
                    ),
            )
        assertEquals(mapOf("sdb-a" to "10", "sdb-b" to "20"), result)
    }

    @Test
    fun `phash matches within distance and picks the closest`() {
        // 0x...00 vs 0x...03 = distance 2; 0x...0F = distance 4; 0xFF..FF = far away
        val result =
            FingerprintMatcher.match(
                stashDbScenes = mapOf("sdb" to listOf(DiscoverFingerprint("PHASH", "8000000000000000"))),
                localScenes =
                    mapOf(
                        "far" to listOf(LocalFp("phash", "7fffffffffffffff")),
                        "d4" to listOf(LocalFp("phash", "800000000000000f")),
                        "d2" to listOf(LocalFp("phash", "8000000000000003")),
                    ),
            )
        assertEquals(mapOf("sdb" to "d2"), result)
    }

    @Test
    fun `exact match wins over phash and garbage is ignored`() {
        val result =
            FingerprintMatcher.match(
                stashDbScenes =
                    mapOf(
                        "sdb" to
                            listOf(
                                DiscoverFingerprint("PHASH", "8000000000000000"),
                                DiscoverFingerprint("OSHASH", "aaaa"),
                            ),
                    ),
                localScenes =
                    mapOf(
                        "phash-only" to listOf(LocalFp("phash", "8000000000000000")),
                        "exact" to listOf(LocalFp("oshash", "AAAA"), LocalFp("phash", "not-hex")),
                    ),
            )
        assertEquals(mapOf("sdb" to "exact"), result)
    }

    @Test
    fun `phash distance helper`() {
        assertEquals(0, FingerprintMatcher.phashDistance("ffffffffffffffff", "FFFFFFFFFFFFFFFF"))
        assertEquals(64, FingerprintMatcher.phashDistance("0000000000000000", "ffffffffffffffff"))
        assertNull(FingerprintMatcher.phashDistance("zz", "00"))
        assertTrue(FingerprintMatcher.match(emptyMap(), emptyMap()).isEmpty())
    }
}

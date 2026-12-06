package com.github.damontecres.stashapp.util

/** A StashDB file fingerprint. [algorithm] is "OSHASH", "MD5" or "PHASH". */
data class DiscoverFingerprint(
    val algorithm: String,
    val hash: String,
    val submissions: Int = 0,
)

/**
 * Matches StashDB scenes to local Stash scenes by file fingerprint, for library scenes that don't have a
 * StashDB ID yet. OSHASH / MD5 must match exactly; PHASH matches when the images are visually near-identical.
 */
object FingerprintMatcher {
    /** Max Hamming distance between two 64-bit phashes to count as the same video (re-encodes differ slightly). */
    const val DEFAULT_MAX_PHASH_DISTANCE = 4

    /** A fingerprint on a local Stash file. [type] is "oshash", "md5" or "phash". */
    data class LocalFp(
        val type: String,
        val value: String,
    )

    fun phashDistance(
        a: String,
        b: String,
    ): Int? {
        val x = parsePhash(a) ?: return null
        val y = parsePhash(b) ?: return null
        return java.lang.Long.bitCount(x xor y)
    }

    private fun parsePhash(hex: String): Long? = runCatching { java.lang.Long.parseUnsignedLong(hex.trim(), 16) }.getOrNull()

    /** Returns StashDB scene id -> local scene id. Exact hash matches win over phash; closest phash wins. */
    fun match(
        stashDbScenes: Map<String, List<DiscoverFingerprint>>,
        localScenes: Map<String, List<LocalFp>>,
        maxPhashDistance: Int = DEFAULT_MAX_PHASH_DISTANCE,
    ): Map<String, String> {
        val exactIndex = HashMap<String, String>()
        val localPhashes = ArrayList<Pair<String, Long>>()
        for ((localId, fps) in localScenes) {
            for (fp in fps) {
                when (fp.type.lowercase()) {
                    "oshash" -> exactIndex.putIfAbsent("OSHASH:${fp.value.lowercase()}", localId)
                    "md5" -> exactIndex.putIfAbsent("MD5:${fp.value.lowercase()}", localId)
                    "phash" -> parsePhash(fp.value)?.let { localPhashes += localId to it }
                }
            }
        }

        val result = HashMap<String, String>()
        for ((stashId, fingerprints) in stashDbScenes) {
            val exact =
                fingerprints.firstNotNullOfOrNull { fp ->
                    val algo = fp.algorithm.uppercase()
                    if (algo == "OSHASH" || algo == "MD5") exactIndex["$algo:${fp.hash.lowercase()}"] else null
                }
            if (exact != null) {
                result[stashId] = exact
                continue
            }
            var best: String? = null
            var bestDist = Int.MAX_VALUE
            for (fp in fingerprints) {
                if (!fp.algorithm.equals("PHASH", ignoreCase = true)) continue
                val remote = parsePhash(fp.hash) ?: continue
                for ((localId, local) in localPhashes) {
                    val dist = java.lang.Long.bitCount(remote xor local)
                    if (dist <= maxPhashDistance && dist < bestDist) {
                        bestDist = dist
                        best = localId
                    }
                }
            }
            if (best != null) result[stashId] = best
        }
        return result
    }
}

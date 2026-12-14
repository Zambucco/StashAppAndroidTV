package com.github.damontecres.stashapp.util

import java.security.MessageDigest

/**
 * Helpers for the local share/invite flow.
 *
 * Nothing here talks to a server: the web URL is composed from the configured Stash base URL,
 * and the invite code is derived from that URL plus the scene ID, so the same scene always
 * produces the same code without storing or transmitting anything.
 */
object SceneInvite {
    /** Characters excluding the visually ambiguous ones (I, O, 0, 1). */
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /** Number of characters in an invite code, excluding the dash. */
    const val CODE_LENGTH = 6

    /** Characters per dash-separated group. */
    private const val GROUP_SIZE = 3

    /**
     * The Stash web UI URL for [sceneId], e.g. `http://host:9999/scenes/42`.
     */
    fun sceneWebUrl(
        serverUrl: String,
        sceneId: String,
    ): String = "${normalizeServer(serverUrl)}/scenes/${sceneId.trim()}"

    /**
     * A deterministic, human-typeable invite code for the scene, e.g. `K7M-Q2X`.
     */
    fun inviteCode(
        serverUrl: String,
        sceneId: String,
    ): String {
        val digest =
            MessageDigest
                .getInstance("SHA-256")
                .digest("${normalizeServer(serverUrl)}|${sceneId.trim()}".toByteArray(Charsets.UTF_8))
        val builder = StringBuilder(CODE_LENGTH + 1)
        for (i in 0 until CODE_LENGTH) {
            val hi = digest[i * 4].toInt() and 0xFF
            val lo = digest[i * 4 + 1].toInt() and 0xFF
            if (i > 0 && i % GROUP_SIZE == 0) {
                builder.append('-')
            }
            builder.append(ALPHABET[((hi shl 8) or lo) % ALPHABET.length])
        }
        return builder.toString()
    }

    /**
     * Re-formats user input into the display form of a code, ignoring case, spaces and dashes.
     */
    fun formatCode(input: String): String =
        input
            .filter { it.isLetterOrDigit() }
            .uppercase()
            .chunked(GROUP_SIZE)
            .joinToString("-")

    /**
     * Whether [input] is the invite code for the scene, tolerating case, spaces and dashes.
     */
    fun isValidCode(
        input: String,
        serverUrl: String,
        sceneId: String,
    ): Boolean = formatCode(input) == formatCode(inviteCode(serverUrl, sceneId))

    private fun normalizeServer(serverUrl: String): String = serverUrl.trim().trimEnd('/').lowercase()
}

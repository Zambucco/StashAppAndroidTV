package com.github.damontecres.stashapp

import com.github.damontecres.stashapp.util.SceneInvite
import org.junit.Assert
import org.junit.Test

class SceneInviteTest {
    private val server = "http://192.168.1.172:10000"
    private val otherServer = "http://192.168.1.172:9999"
    private val sceneId = "42"

    @Test
    fun `invite code is deterministic and well formed`() {
        val code = SceneInvite.inviteCode(server, sceneId)
        Assert.assertEquals(code, SceneInvite.inviteCode(server, sceneId))
        Assert.assertTrue("unexpected code: $code", Regex("^[A-Z2-9]{3}-[A-Z2-9]{3}$").matches(code))
        Assert.assertEquals(SceneInvite.CODE_LENGTH + 1, code.length)
        // visually ambiguous characters are never emitted
        Assert.assertFalse(code.any { it == 'I' || it == 'O' || it == '0' || it == '1' })
    }

    @Test
    fun `invite code ignores server trailing slash and case`() {
        val code = SceneInvite.inviteCode(server, sceneId)
        Assert.assertEquals(code, SceneInvite.inviteCode("$server/", sceneId))
        Assert.assertEquals(code, SceneInvite.inviteCode(server.uppercase(), sceneId))
        Assert.assertEquals(code, SceneInvite.inviteCode(" $server ", sceneId))
    }

    @Test
    fun `invite code differs per scene and per server`() {
        val code = SceneInvite.inviteCode(server, sceneId)
        Assert.assertNotEquals(code, SceneInvite.inviteCode(server, "43"))
        Assert.assertNotEquals(code, SceneInvite.inviteCode(otherServer, sceneId))
    }

    @Test
    fun `formatCode normalizes typed input`() {
        val code = SceneInvite.inviteCode(server, sceneId)
        Assert.assertEquals(code, SceneInvite.formatCode(code))
        Assert.assertEquals(code, SceneInvite.formatCode(code.lowercase()))
        Assert.assertEquals(code, SceneInvite.formatCode(code.replace("-", "")))
        Assert.assertEquals(code, SceneInvite.formatCode(" ${code.replace("-", " ")} "))
    }

    @Test
    fun `isValidCode accepts tolerant input and rejects others`() {
        val code = SceneInvite.inviteCode(server, sceneId)
        Assert.assertTrue(SceneInvite.isValidCode(code, server, sceneId))
        Assert.assertTrue(SceneInvite.isValidCode(code.lowercase(), server, sceneId))
        Assert.assertTrue(SceneInvite.isValidCode(code.replace("-", ""), server, sceneId))
        Assert.assertFalse(SceneInvite.isValidCode("AAA-AAA", server, sceneId))
        Assert.assertFalse(SceneInvite.isValidCode("", server, sceneId))
        // a code for another scene must not validate
        Assert.assertFalse(SceneInvite.isValidCode(SceneInvite.inviteCode(server, "43"), server, sceneId))
    }

    @Test
    fun `sceneWebUrl uses the stash web ui route and trims slashes`() {
        Assert.assertEquals("$server/scenes/42", SceneInvite.sceneWebUrl(server, sceneId))
        Assert.assertEquals("$server/scenes/42", SceneInvite.sceneWebUrl("$server/", sceneId))
        Assert.assertEquals("$server/scenes/42", SceneInvite.sceneWebUrl(" $server// ", " 42 "))
    }
}

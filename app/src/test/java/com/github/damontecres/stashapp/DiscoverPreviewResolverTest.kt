package com.github.damontecres.stashapp

import androidx.media3.common.MimeTypes
import com.github.damontecres.stashapp.util.DiscoverPreviewResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiscoverPreviewResolverTest {
    @Test
    fun `extracts woodman 1min 480p preview over full 2160p and 240p`() {
        val html =
            """
            <script>
            var sources = [
              {"src":"https:\/\/s58-pub-ct.high-cdn.com\/casting\/videos\/2160p_full_mp4\/22\/82\/S42282\/V32898\/maya-sinn-s42282-v32898-2160p_full_mp4.mp4?v=7"},
              {"src":"https:\/\/s49-pub-ct.high-cdn.com\/casting\/videos\/480p_1min_mp4\/22\/82\/S42282\/V32898\/maya-sinn-s42282-v32898-480p_1min_mp4.mp4?v=6"},
              {"src":"https:\/\/s51-pub-ct.high-cdn.com\/casting\/videos\/240p_1min_mp4\/22\/82\/S42282\/V32898\/maya-sinn-s42282-v32898-240p_1min_mp4.mp4?v=6"}
            ];
            </script>
            """.trimIndent()

        val extracted =
            DiscoverPreviewResolver.extractPreviewVideoUrl(
                html,
                "https://www.woodmancastingx.com/casting-x/maya-sinn_42278.html",
            )

        assertEquals(
            "https://s49-pub-ct.high-cdn.com/casting/videos/480p_1min_mp4/22/82/S42282/V32898/maya-sinn-s42282-v32898-480p_1min_mp4.mp4?v=6",
            extracted,
        )
    }

    @Test
    fun `extracts hegre trailer 480p over attachment full download`() {
        val html =
            """
            <a href="https://cc.hegre.com/films/test/test-2160p.mp4?d=attachment&amp;v=1">Full</a>
            <video poster="poster.jpg">
              <source src="https://pp.hegre.com/films/test/test-trailer-1080p.mp4?v=1" />
              <source src="https://pp.hegre.com/films/test/test-trailer-480p.mp4?v=1" />
            </video>
            """.trimIndent()

        val extracted =
            DiscoverPreviewResolver.extractPreviewVideoUrl(
                html,
                "https://www.hegre.com/films/test",
            )

        assertEquals(
            "https://pp.hegre.com/films/test/test-trailer-480p.mp4?v=1",
            extracted,
        )
    }

    @Test
    fun `extracts og video and json ld contentUrl and relative source urls`() {
        val ogHtml =
            """<meta property="og:video:secure_url" content="https://cdn.example.com/trailers/clip_720p.mp4" />"""
        assertEquals(
            "https://cdn.example.com/trailers/clip_720p.mp4",
            DiscoverPreviewResolver.extractPreviewVideoUrl(ogHtml, "https://studio.example.com/scene/1"),
        )

        val ldHtml =
            """<script type="application/ld+json">{"contentUrl":"https:\/\/cdn.example.com\/previews\/scene.webm"}</script>"""
        assertEquals(
            "https://cdn.example.com/previews/scene.webm",
            DiscoverPreviewResolver.extractPreviewVideoUrl(ldHtml, "https://studio.example.com/scene/1"),
        )

        val relHtml = """<video><source src="/trailers/preview.mp4?token=abc"></video>"""
        assertEquals(
            "https://studio.example.com/trailers/preview.mp4?token=abc",
            DiscoverPreviewResolver.extractPreviewVideoUrl(relHtml, "https://studio.example.com/scenes/1"),
        )

        assertNull(
            DiscoverPreviewResolver.extractPreviewVideoUrl("<html><body>No video here</body></html>", "https://studio.example.com/1"),
        )
    }

    @Test
    fun `prioritizes studio urls ahead of metadata aggregators and guesses mime type`() {
        val ordered =
            DiscoverPreviewResolver.prioritizeSceneUrls(
                listOf(
                    "ftp://invalid.example.com/video.mp4",
                    "https://theporndb.net/scenes/abc",
                    "https://www.woodmancastingx.com/casting-x/maya-sinn_42278.html",
                    "https://stashdb.org/scenes/123",
                ),
            )

        assertEquals(
            listOf(
                "https://www.woodmancastingx.com/casting-x/maya-sinn_42278.html",
                "https://theporndb.net/scenes/abc",
                "https://stashdb.org/scenes/123",
            ),
            ordered,
        )

        assertEquals(MimeTypes.VIDEO_MP4, DiscoverPreviewResolver.guessMimeType("https://cdn.example.com/a.mp4?v=1"))
        assertEquals(MimeTypes.VIDEO_WEBM, DiscoverPreviewResolver.guessMimeType("https://cdn.example.com/a.webm"))
        assertEquals(MimeTypes.APPLICATION_M3U8, DiscoverPreviewResolver.guessMimeType("https://cdn.example.com/a.m3u8"))
        assertNull(DiscoverPreviewResolver.guessMimeType("https://cdn.example.com/stream/123"))
    }

    @Test
    fun `prefers the scene-specific trailer over a site-wide header promo`() {
        val html =
            """
            <header><video src="https://cdn.studio.example.com/promo/site-trailer.mp4"></video></header>
            <main><video data-src="https://cdn.studio.example.com/scenes/88231/88231_preview.mp4"></video></main>
            """.trimIndent()
        assertEquals(
            "https://cdn.studio.example.com/scenes/88231/88231_preview.mp4",
            DiscoverPreviewResolver.extractPreviewVideoUrl(html, "https://studio.example.com/scene/88231/some-title"),
        )
    }

    @Test
    fun `slug words identify the scene when there is no numeric id`() {
        val html =
            """
            <video src="https://cdn.example.com/media/trailer.mp4"></video>
            <video src="https://cdn.example.com/media/summer-holiday-romance-trailer.mp4"></video>
            """.trimIndent()
        assertEquals(
            "https://cdn.example.com/media/summer-holiday-romance-trailer.mp4",
            DiscoverPreviewResolver.extractPreviewVideoUrl(html, "https://example.com/videos/summer-holiday-romance"),
        )
    }

    @Test
    fun `detects redirects to the homepage or an age gate`() {
        assertEquals(true, DiscoverPreviewResolver.isHomepageOrGateRedirect("https://a.com/scene/123/x", "https://a.com/"))
        assertEquals(true, DiscoverPreviewResolver.isHomepageOrGateRedirect("https://a.com/scene/123/title", "https://a.com/age"))
        assertEquals(false, DiscoverPreviewResolver.isHomepageOrGateRedirect("https://a.com/scene/123", "https://a.com/scene/123/"))
        assertEquals(false, DiscoverPreviewResolver.isHomepageOrGateRedirect("https://a.com/", "https://a.com/"))
    }
}

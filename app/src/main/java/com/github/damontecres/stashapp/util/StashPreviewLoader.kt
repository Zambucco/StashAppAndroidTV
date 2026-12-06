package com.github.damontecres.stashapp.util

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import android.widget.ImageView
import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation
import com.bumptech.glide.request.target.Target
import com.github.damontecres.stashapp.data.Scene
import com.github.rubensousa.previewseekbar.PreviewLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.nio.ByteBuffer
import java.security.MessageDigest
import kotlin.time.Duration.Companion.milliseconds

/**
 * Loads and presents scrubber previews
 *
 * @param sprites the parsed sprite VTT cues for the scene (see [loadSprites]). If empty, the sprite sheet is
 * assumed to be a 9x9 grid spread evenly over the scene's duration.
 */
class StashPreviewLoader(
    private val context: Context,
    private val imageView: ImageView,
    private val scene: Scene,
    private val sprites: List<SpriteData> = emptyList(),
) : PreviewLoader {
    override fun loadPreview(
        currentPosition: Long,
        max: Long,
    ) {
        Log.d(TAG, "loadPreview: currentPosition=$currentPosition")
        val cue = sprites.findCue(currentPosition.milliseconds)
        val transformation =
            if (cue != null) {
                GlideThumbnailTransformation(cue.x, cue.y, cue.w, cue.h)
            } else {
                GlideThumbnailTransformation((scene.duration!! * 1000).toLong(), currentPosition)
            }
        StashGlide
            .with(context, scene.spriteUrl!!)
            .skipMemoryCache(false)
            .override(Target.SIZE_ORIGINAL, Target.SIZE_ORIGINAL)
            .transform(transformation)
            .into(imageView)
    }

    companion object {
        private const val TAG = "StashPreviewLoader"

        /**
         * Fetch & parse the scene's sprite VTT so previews show the exact cue thumbnail.
         * Returns an empty list (grid fallback) if the scene has no VTT or anything fails.
         */
        suspend fun loadSprites(
            server: StashServer,
            vttUrl: String?,
        ): List<SpriteData> {
            if (vttUrl.isNullOrBlank()) return emptyList()
            return try {
                withContext(Dispatchers.IO) {
                    server.okHttpClient
                        .newCall(Request.Builder().url(vttUrl).get().build())
                        .execute()
                        .use { res ->
                            val bytes = if (res.isSuccessful) res.body?.bytes() else null
                            if (bytes == null) {
                                Log.d(TAG, "No sprite VTT: code=${res.code}")
                                emptyList()
                            } else {
                                parseSpriteVtt(bytes, StashClient.getServerRoot(server.url))
                            }
                        }
                }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Log.w(TAG, "Error loading sprite VTT, falling back to grid", ex)
                emptyList()
            }
        }
    }

    /**
     * Extracts a thumbnail scrubber image from the sprite sheet.
     *
     * If [w] & [h] are positive, crops the exact region ([x], [y], [w], [h]) from a VTT cue.
     * Otherwise [x] & [y] are the column & row of a [MAX_COLUMNS]x[MAX_LINES] grid.
     */
    class GlideThumbnailTransformation(
        private val x: Int,
        private val y: Int,
        private val w: Int,
        private val h: Int,
    ) : BitmapTransformation() {
        /**
         * Grid fallback: pick the grid cell for the given position of the video (in milliseconds)
         */
        constructor(duration: Long, position: Long) : this(
            gridSquare(duration, position) % MAX_COLUMNS,
            gridSquare(duration, position) / MAX_LINES,
            0,
            0,
        )

        override fun transform(
            pool: BitmapPool,
            toTransform: Bitmap,
            outWidth: Int,
            outHeight: Int,
        ): Bitmap {
            if (w > 0 && h > 0) {
                val left = x.coerceIn(0, toTransform.width - 1)
                val top = y.coerceIn(0, toTransform.height - 1)
                val width = w.coerceAtMost(toTransform.width - left)
                val height = h.coerceAtMost(toTransform.height - top)
                return Bitmap.createBitmap(toTransform, left, top, width, height)
            }
            val width = toTransform.width / MAX_COLUMNS
            val height = toTransform.height / MAX_LINES
            return Bitmap.createBitmap(toTransform, x * width, y * height, width, height)
        }

        override fun updateDiskCacheKey(messageDigest: MessageDigest) {
            messageDigest.update(KEY)
            val data =
                ByteBuffer
                    .allocate(16)
                    .putInt(x)
                    .putInt(y)
                    .putInt(w)
                    .putInt(h)
                    .array()
            messageDigest.update(data)
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other == null || javaClass != other.javaClass) return false
            val that = other as GlideThumbnailTransformation
            return x == that.x && y == that.y && w == that.w && h == that.h
        }

        override fun hashCode(): Int {
            var result = x
            result = 31 * result + y
            result = 31 * result + w
            result = 31 * result + h
            return result
        }

        companion object {
            private val KEY =
                GlideThumbnailTransformation::class.qualifiedName!!.encodeToByteArray()
            const val MAX_LINES = 9
            const val MAX_COLUMNS = 9

            private fun gridSquare(
                duration: Long,
                position: Long,
            ): Int {
                val squares = MAX_LINES * MAX_COLUMNS
                val perSquare = (duration / squares).coerceAtLeast(1L)
                return (position / perSquare).toInt().coerceIn(0, squares - 1)
            }
        }
    }
}

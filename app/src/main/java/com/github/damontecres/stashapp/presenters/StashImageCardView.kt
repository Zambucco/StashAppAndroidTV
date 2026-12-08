package com.github.damontecres.stashapp.presenters

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.annotation.ColorInt
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.StashApplication
import com.github.damontecres.stashapp.views.models.CardUiSettings
import java.util.EnumMap

class StashImageCardView(
    context: Context,
    val cardSettings: CardUiSettings,
) : FrameLayout(context) {
    companion object {
        const val ICON_SPACING = "  "
        val FA_FONT = StashApplication.getFont(R.font.fa_solid_900)
        val DEFAULT_TEXT_OVERLAY_SIZE = 12f
        val SMALL_TEXT_OVERLAY_SIZE = 10f
    }

    var titleText: CharSequence? = null
    var contentText: CharSequence? = null
    var contentExtra: CharSequence? = null
    var mainImage: Drawable? = null
    var mainImageView: ImageView? = null
    val imageView: ImageView = ImageView(context)
    var badgeImage: Drawable? = null
    var videoUrl: String? = null
    var blackImageBackground: Boolean = false
    var hideOverlayOnSelection: Boolean = false

    fun setMainImageDimensions(
        width: Int,
        height: Int,
        paddingDp: Int = 0,
    ) {}

    fun setMainImageScaleType(scaleType: ImageView.ScaleType) {}

    fun updateImageLayoutParams(matchParent: Boolean) {}

    fun onBindViewHolder() {}

    fun onUnbindViewHolder() {}

    fun setIsFavorite() {}

    fun setRating100(rating100: Int?) {}

    fun setProgress(progress: Double) {}

    fun setUpExtraRow(
        iconMap: EnumMap<com.github.damontecres.stashapp.data.DataType, Int>,
        oCounter: Int? = null,
        extraContent: (android.text.SpannableStringBuilder.() -> Unit)? = null,
    ) {}

    fun getTextOverlay(position: OverlayPosition): android.widget.TextView = android.widget.TextView(context)

    fun setTextOverlayText(
        position: OverlayPosition,
        text: CharSequence?,
        size: Float = DEFAULT_TEXT_OVERLAY_SIZE,
        @ColorInt color: Int = Color.WHITE,
        bold: Boolean = false,
    ) {}

    fun setTopRightImage(
        url: String?,
        fallbackText: CharSequence? = null,
    ) {}

    enum class OverlayPosition {
        TOP_LEFT,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_RIGHT,
    }
}

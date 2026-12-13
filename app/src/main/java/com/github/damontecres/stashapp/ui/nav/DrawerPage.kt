package com.github.damontecres.stashapp.ui.nav

import android.os.Parcelable
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.data.DataType
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize

sealed interface DrawerPage : Parcelable {
    val iconString: Int
    val name: Int

    /**
     * The string resource used to display this page, honoring the server's music/events mode
     */
    fun displayName(musicEventsMode: Boolean): Int =
        if (this is DataTypePage) {
            dataType.pluralNameRes(musicEventsMode)
        } else {
            name
        }

    @Parcelize
    data object HomePage : DrawerPage {
        @IgnoredOnParcel
        override val iconString = R.string.fa_house

        @IgnoredOnParcel
        override val name = R.string.home
    }

    @Parcelize
    data object SearchPage : DrawerPage {
        @IgnoredOnParcel
        override val iconString = R.string.fa_magnifying_glass_plus

        @IgnoredOnParcel
        override val name = R.string.stashapp_actions_search
    }

    @Parcelize
    data object SettingPage : DrawerPage {
        // Unused
        @IgnoredOnParcel
        override val iconString = R.string.fa_arrow_right_arrow_left

        @IgnoredOnParcel
        override val name = R.string.stashapp_settings
    }

    @Parcelize
    data object UtilitiesPage : DrawerPage {
        @IgnoredOnParcel
        override val iconString = R.string.fa_rotate_right

        @IgnoredOnParcel
        override val name = R.string.utilities
    }

    @Parcelize
    data object DiscoverPage : DrawerPage {
        @IgnoredOnParcel
        override val iconString = R.string.fa_film

        @IgnoredOnParcel
        override val name = R.string.discover
    }

    @Parcelize
    data object BrowsePage : DrawerPage {
        @IgnoredOnParcel
        override val iconString = R.string.fa_bars

        @IgnoredOnParcel
        override val name = R.string.browse
    }

    /**
     * The opt-in band list, shown only for a music/events server with a band tag configured. See
     * [com.github.damontecres.stashapp.util.BandTags].
     */
    @Parcelize
    data object BandPage : DrawerPage {
        @IgnoredOnParcel
        override val iconString = R.string.fa_tag

        @IgnoredOnParcel
        override val name = R.string.music_bands
    }

    @Parcelize
    data class DataTypePage(
        val dataType: DataType,
    ) : DrawerPage {
        override val iconString: Int
            get() = dataType.iconStringId
        override val name: Int
            get() = dataType.pluralStringId
    }
}

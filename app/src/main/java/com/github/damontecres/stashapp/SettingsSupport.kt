package com.github.damontecres.stashapp

import android.content.Context
import androidx.annotation.XmlRes
import coil3.imageLoader
import com.bumptech.glide.Glide
import com.github.damontecres.stashapp.util.Constants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PreferenceScreenOption(
    @XmlRes val preferenceRes: Int,
) {
    BASIC(R.xml.root_preferences),
    ADVANCED(R.xml.advanced_preferences),
    USER_INTERFACE(R.xml.ui_preferences),
    ;

    companion object {
        fun fromString(name: String?) = entries.firstOrNull { it.name == name } ?: BASIC
    }
}

object SettingsSupport {
    const val PREF_STASH_URL = "stashUrl"
    const val PREF_STASH_API_KEY = "stashApiKey"

    suspend fun clearCaches(context: Context) =
        withContext(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                Constants.getNetworkCache(context).evictAll()
                Glide.get(context).clearMemory()
            }
            Glide.get(context).clearDiskCache()
            context.imageLoader.memoryCache?.clear()
            context.imageLoader.diskCache?.clear()
        }
}

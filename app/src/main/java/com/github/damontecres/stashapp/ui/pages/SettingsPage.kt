package com.github.damontecres.stashapp.ui.pages

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.material3.MaterialTheme
import com.github.damontecres.stashapp.PreferenceScreenOption
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.components.prefs.PreferencesContent
import com.github.damontecres.stashapp.util.StashServer

@SuppressLint("RestrictedApi")
@Composable
fun SettingsPage(
    server: StashServer,
    navigationManager: NavigationManager,
    preferenceScreenOption: PreferenceScreenOption,
    uiConfig: ComposeUiConfig,
    modifier: Modifier = Modifier,
    onUpdateTitle: ((AnnotatedString) -> Unit)? = null,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
    ) {
        PreferencesContent(
            server = server,
            navigationManager = navigationManager,
            uiConfig = uiConfig,
            preferenceScreenOption = preferenceScreenOption,
            modifier = Modifier.fillMaxSize(),
            onUpdateTitle = onUpdateTitle,
        )
    }
}

package io.github.shuli6b.regionfree

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import io.github.shuli6b.regionfree.data.ModuleConfig
import io.github.shuli6b.regionfree.ui.PrefsState
import io.github.shuli6b.regionfree.ui.RegionFreeApp
import io.github.shuli6b.regionfree.ui.theme.RegionFreeTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state = remember { PrefsState(this) }
            DisposableEffect(state) {
                onDispose { state.dispose() }
            }
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (state.themeMode) {
                ModuleConfig.THEME_LIGHT -> false
                ModuleConfig.THEME_DARK -> true
                else -> systemDark
            }

            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            RegionFreeTheme(themeMode = state.themeMode) {
                RegionFreeApp(state = state)
            }
        }
    }
}

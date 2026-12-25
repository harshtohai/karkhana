package com.karkhana.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.karkhana.app.data.prefs.AppThemeMode
import com.karkhana.app.ui.KarkhanaRoot
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.strings.stringsFor
import com.karkhana.app.ui.theme.KarkhanaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.parseColor("#F1F1F1"),
                Color.parseColor("#0E0E0E")
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.parseColor("#F1F1F1"),
                Color.parseColor("#0E0E0E")
            )
        )
        setContent {
            val vm: KarkhanaViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isSunlight = state.themeMode == AppThemeMode.SUNLIGHT
            val isDark = when (state.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SUNLIGHT -> false
                AppThemeMode.SYSTEM -> systemDark
            }
            val shortcutAction = intent?.getStringExtra("karkhana_shortcut")

            LaunchedEffect(isDark, isSunlight) {
                val bgHex = when {
                    isSunlight -> "#FFFFFF"
                    isDark -> "#0E0E0E"
                    else -> "#F1F1F1"
                }
                window.decorView.setBackgroundColor(Color.parseColor(bgHex))
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.parseColor(bgHex))
                    } else {
                        SystemBarStyle.light(
                            Color.parseColor(bgHex),
                            Color.parseColor("#0E0E0E")
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.parseColor(bgHex))
                    } else {
                        SystemBarStyle.light(
                            Color.parseColor(bgHex),
                            Color.parseColor("#0E0E0E")
                        )
                    }
                )
            }

            CompositionLocalProvider(LocalStrings provides stringsFor(state.lang)) {
                KarkhanaTheme(isDark = isDark, isSunlight = isSunlight) {
                    KarkhanaRoot(
                        vm = vm,
                        state = state,
                        isDark = isDark,
                        initialShortcut = shortcutAction
                    )
                }
            }
        }
    }
}

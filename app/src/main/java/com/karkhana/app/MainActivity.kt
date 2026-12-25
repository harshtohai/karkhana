package com.karkhana.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.karkhana.app.data.prefs.AppThemeMode
import com.karkhana.app.ui.KarkhanaRoot
import com.karkhana.app.ui.components.KarkhanaSplashOverlay
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.strings.stringsFor
import com.karkhana.app.ui.theme.KarkhanaTheme

class MainActivity : ComponentActivity() {
    var pendingShortcut by mutableStateOf<String?>(null)
        private set

    var shortcutSeq by mutableIntStateOf(0)
        private set

    fun consumeShortcut() {
        pendingShortcut = null
    }

    private fun handleShortcutIntent(intent: Intent?) {
        val action = intent?.getStringExtra("karkhana_shortcut")?.takeIf { it.isNotBlank() } ?: return
        pendingShortcut = action
        shortcutSeq++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            handleShortcutIntent(intent)
        }
        val startDark = pendingShortcut == null
        val initBar = Color.parseColor(if (startDark) "#0E0E0E" else "#F1F1F1")
        enableEdgeToEdge(
            statusBarStyle = if (startDark) {
                SystemBarStyle.dark(initBar)
            } else {
                SystemBarStyle.light(initBar, Color.parseColor("#0E0E0E"))
            },
            navigationBarStyle = if (startDark) {
                SystemBarStyle.dark(initBar)
            } else {
                SystemBarStyle.light(initBar, Color.parseColor("#0E0E0E"))
            }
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
            val shortcutAction = pendingShortcut
            var showSplash by rememberSaveable { mutableStateOf(shortcutAction == null) }

            LaunchedEffect(isDark, isSunlight, showSplash) {
                val darkChrome = isDark || showSplash
                val bgHex = when {
                    showSplash -> "#0E0E0E"
                    isSunlight -> "#FFFFFF"
                    isDark -> "#0E0E0E"
                    else -> "#F1F1F1"
                }
                window.decorView.setBackgroundColor(Color.parseColor(bgHex))
                enableEdgeToEdge(
                    statusBarStyle = if (darkChrome) {
                        SystemBarStyle.dark(Color.parseColor(bgHex))
                    } else {
                        SystemBarStyle.light(
                            Color.parseColor(bgHex),
                            Color.parseColor("#0E0E0E")
                        )
                    },
                    navigationBarStyle = if (darkChrome) {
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
                    Box(modifier = Modifier.fillMaxSize()) {
                        KarkhanaRoot(
                            vm = vm,
                            state = state,
                            isDark = isDark,
                            initialShortcut = shortcutAction,
                            shortcutSeq = shortcutSeq
                        )
                        if (showSplash) {
                            KarkhanaSplashOverlay(onFinished = { showSplash = false })
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }
}

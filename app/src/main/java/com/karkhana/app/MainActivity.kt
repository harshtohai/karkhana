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
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0F172A")),
            navigationBarStyle = SystemBarStyle.light(
                Color.parseColor("#F8F9FA"),
                Color.parseColor("#0F172A")
            )
        )
        setContent {
            val vm: KarkhanaViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (state.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> systemDark
            }

            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.dark(
                        Color.parseColor(if (isDark) "#020617" else "#0F172A")
                    ),
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.parseColor("#0B1120"))
                    } else {
                        SystemBarStyle.light(
                            Color.parseColor("#F8F9FA"),
                            Color.parseColor("#0F172A")
                        )
                    }
                )
            }

            CompositionLocalProvider(LocalStrings provides stringsFor(state.lang)) {
                KarkhanaTheme(isDark = isDark) {
                    KarkhanaRoot(vm = vm, state = state, isDark = isDark)
                }
            }
        }
    }
}

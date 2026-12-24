package com.karkhana.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.karkhana.app.ui.KarkhanaRoot
import com.karkhana.app.ui.state.KarkhanaViewModel
import com.karkhana.app.ui.strings.LocalStrings
import com.karkhana.app.ui.strings.stringsFor
import com.karkhana.app.ui.theme.KarkhanaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0F172A")),
            navigationBarStyle = SystemBarStyle.light(
                Color.parseColor("#F8F9FA"),
                Color.parseColor("#E2E8F0")
            )
        )
        super.onCreate(savedInstanceState)
        setContent {
            val vm: KarkhanaViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalStrings provides stringsFor(state.lang)) {
                KarkhanaTheme {
                    KarkhanaRoot(vm = vm, state = state)
                }
            }
        }
    }
}

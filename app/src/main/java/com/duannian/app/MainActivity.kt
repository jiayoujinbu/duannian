package com.duannian.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.duannian.app.data.DarkMode
import com.duannian.app.data.Repository
import com.duannian.app.ui.DuanNianScreen
import com.duannian.app.ui.SettingsScreen
import com.duannian.app.ui.theme.DuanNianTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = Repository(applicationContext)
        setContent {
            val flow = remember { repository.state }
            val loaded by flow.collectAsState(initial = null)
            val state = loaded ?: return@setContent // 读到记录前不显示，免得先闪出「今天 0 次」
            val dark = when (state.darkMode) {
                DarkMode.System -> isSystemInDarkTheme()
                DarkMode.Light -> false
                DarkMode.Dark -> true
            }
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(style, style)
                onDispose {}
            }
            DuanNianTheme(state.theme, dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var settings by rememberSaveable { mutableStateOf(false) }
                    val modifier = Modifier.safeDrawingPadding()
                    if (settings) SettingsScreen(state, repository, onBack = { settings = false }, modifier)
                    else DuanNianScreen(state, repository, onOpenSettings = { settings = true }, modifier)
                }
            }
        }
    }
}

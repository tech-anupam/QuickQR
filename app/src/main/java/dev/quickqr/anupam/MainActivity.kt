package dev.quickqr.anupam

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.quickqr.anupam.core.ui.theme.QuickQrTheme
import dev.quickqr.anupam.navigation.QuickQrApp
import dev.quickqr.anupam.ui.SplashScreen
import dev.quickqr.anupam.util.BatteryPowerUtil
import dev.quickqr.anupam.util.LocalLowBatteryMode

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val context = this
            val prefs = remember { getSharedPreferences("quickqr_prefs", Context.MODE_PRIVATE) }
            var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM") }

            DisposableEffect(prefs) {
                val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    if (key == "theme_mode") {
                        themeMode = prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM"
                    }
                }
                prefs.registerOnSharedPreferenceChangeListener(listener)
                onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
            }

            val systemInDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> systemInDark
            }

            val lowPower = remember { BatteryPowerUtil.isSystemPowerSaveOrReducedMotion(context) }
            var splashFinished by remember { mutableStateOf(false) }

            CompositionLocalProvider(LocalLowBatteryMode provides lowPower) {
                QuickQrTheme(darkTheme = isDark) {
                    Crossfade(
                        targetState = splashFinished,
                        animationSpec = tween(260),
                        label = "splash_transition"
                    ) { ready ->
                        if (!ready) {
                            SplashScreen(onAnimationFinished = { splashFinished = true })
                        } else {
                            QuickQrApp()
                        }
                    }
                }
            }
        }
    }
}

package com.anfaro.courier

import android.content.Context
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.anfaro.courier.core.designsystem.theme.CourierTheme
import com.anfaro.courier.core.designsystem.theme.localeForAppLanguage
import com.anfaro.courier.core.designsystem.theme.readPersistedAppLanguage
import com.anfaro.courier.core.designsystem.theme.withAppLocale
import dagger.hilt.android.AndroidEntryPoint

private const val SPLASH_MIN_DISPLAY_MS = 900L

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val locale = localeForAppLanguage(readPersistedAppLanguage(newBase))
        super.attachBaseContext(if (locale != null) newBase.withAppLocale(locale) else newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Cold start is fast enough that the platform would dismiss the
        // splash before its 600ms icon animation can play. Hold it for a
        // minimum display window (startup work continues underneath),
        // unless the user has disabled animations system-wide.
        val animationsEnabled = runCatching {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
        val splashStartMillis = android.os.SystemClock.uptimeMillis()
        installSplashScreen().setKeepOnScreenCondition {
            animationsEnabled &&
                android.os.SystemClock.uptimeMillis() - splashStartMillis < SPLASH_MIN_DISPLAY_MS
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CourierTheme {
                CourierRoot()
            }
        }
    }
}

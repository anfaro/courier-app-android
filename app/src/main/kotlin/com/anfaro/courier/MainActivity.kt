package com.anfaro.courier

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.anfaro.courier.core.designsystem.theme.CourierTheme
import com.anfaro.courier.core.designsystem.theme.localeForAppLanguage
import com.anfaro.courier.core.designsystem.theme.readPersistedAppLanguage
import com.anfaro.courier.core.designsystem.theme.withAppLocale
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val locale = localeForAppLanguage(readPersistedAppLanguage(newBase))
        super.attachBaseContext(if (locale != null) newBase.withAppLocale(locale) else newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashStartMillis = android.os.SystemClock.uptimeMillis()
        installSplashScreen().setKeepOnScreenCondition {
            // Hold the splash briefly so the icon animation actually plays
            // instead of being dismissed on the first fast frame.
            android.os.SystemClock.uptimeMillis() - splashStartMillis < 700L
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

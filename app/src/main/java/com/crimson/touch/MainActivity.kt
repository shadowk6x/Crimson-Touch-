package com.crimson.touch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.crimson.touch.ui.CrimsonTouchRoot
import com.crimson.touch.ui.CrashReportScreen
import com.crimson.touch.ui.theme.setCrimsonTheme
import com.crimson.touch.ui.theme.setAppearanceBackground
import com.crimson.touch.ui.theme.updateAppearanceFontScale
import com.crimson.touch.ui.theme.updateAppearanceFontFamily
import com.crimson.touch.ui.theme.setCrimsonAccent
import com.crimson.touch.ui.theme.setReducedMotion
import com.crimson.touch.ui.theme.setHighContrast
import com.crimson.touch.ui.theme.updateShowScrollbars
import com.crimson.touch.ui.theme.setTransparency
import com.crimson.touch.ui.theme.updateAppearanceDensity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("crimson_touch_ui", MODE_PRIVATE)
        val savedTheme = preferences.getString("theme_mode", "Dark") ?: "Dark"
        val systemIsDark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        setCrimsonTheme(savedTheme, systemIsDark)
        setCrimsonAccent(preferences.getString("accent_color", "native") ?: "native")
        setReducedMotion(preferences.getBoolean("appearance_reduced_motion", false))
        setHighContrast(preferences.getBoolean("appearance_high_contrast", false))
        updateAppearanceDensity(preferences.getString("appearance_density", "Comfortable") ?: "Comfortable")
        setTransparency(preferences.getBoolean("appearance_transparency", false))
        updateShowScrollbars(preferences.getBoolean("appearance_show_scrollbar", false))
        updateAppearanceFontScale(when (preferences.getString("appearance_font_size", "Medium")) {
            "Small" -> 0.9f
            "Large" -> 1.1f
            "Extra large" -> 1.2f
            else -> 1f
        })
        updateAppearanceFontFamily(preferences.getString("appearance_font_family", "System") ?: "System")
        setAppearanceBackground(
            preferences.getString("appearance_background", "Solid") ?: "Solid",
            preferences.getString("appearance_background_uri", null),
        )
        enableEdgeToEdge()
        window.setBackgroundDrawable(null)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
        insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        val crashReport = CrashReporter.read(this)
        setContent {
            var reportState by remember { mutableStateOf(crashReport) }
            if (reportState != null) {
                CrashReportScreen(reportState!!) {
                    CrashReporter.clear(this@MainActivity)
                    reportState = null
                }
            } else {
                CrimsonTouchRoot()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

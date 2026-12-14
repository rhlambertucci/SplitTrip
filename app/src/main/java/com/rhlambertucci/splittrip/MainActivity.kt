package com.rhlambertucci.splittrip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rhlambertucci.splittrip.data.ThemePreferences
import com.rhlambertucci.splittrip.navigation.SplitTripNavigation
import com.rhlambertucci.splittrip.ui.theme.SplitTripTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val themePreferences = ThemePreferences(applicationContext)
        val initialDarkTheme = themePreferences.isDarkTheme()
        val seedSampleTrip = BuildConfig.DEBUG &&
            intent?.getBooleanExtra(EXTRA_DEBUG_SEED_REVEILLON, false) == true

        setContent {
            var isDarkTheme by rememberSaveable { mutableStateOf(initialDarkTheme) }
            val onToggleTheme: () -> Unit = {
                val next = !isDarkTheme
                isDarkTheme = next
                themePreferences.setDarkTheme(next)
            }

            SplitTripTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SplitTripNavigation(
                        seedSampleTrip = seedSampleTrip,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_DEBUG_SEED_REVEILLON = "debug_seed_reveillon"
    }
}

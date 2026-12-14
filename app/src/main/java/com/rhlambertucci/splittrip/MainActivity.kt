package com.rhlambertucci.splittrip

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.rhlambertucci.splittrip.navigation.SplitTripNavigation
import com.rhlambertucci.splittrip.ui.theme.SplitTripTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val seedSampleTrip = BuildConfig.DEBUG &&
            intent?.getBooleanExtra(EXTRA_DEBUG_SEED_REVEILLON, false) == true

        setContent {
            SplitTripTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SplitTripNavigation(seedSampleTrip = seedSampleTrip)
                }
            }
        }
    }

    companion object {
        const val EXTRA_DEBUG_SEED_REVEILLON = "debug_seed_reveillon"
    }
}

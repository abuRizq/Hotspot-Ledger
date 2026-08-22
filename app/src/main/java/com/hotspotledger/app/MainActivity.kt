package com.hotspotledger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.hotspotledger.app.ui.theme.HotspotLedgerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Must precede super.onCreate so the splash window is installed before the
        // activity's own window is drawn.
        installSplashScreen()
        // The previous UI had no inset handling at all -- the tab bar sat under the
        // gesture pill behind a magic 2dp of padding. Going edge-to-edge here means
        // the scaffold below deals in real WindowInsets instead.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            HotspotLedgerTheme {
                LedgerApplicationRoot(application as LedgerApp)
            }
        }
    }
}

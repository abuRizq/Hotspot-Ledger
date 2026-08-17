package com.hotspotledger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.hotspotledger.app.ui.App
import com.hotspotledger.app.ui.nav.AppViewModel
import com.hotspotledger.app.ui.theme.HotspotLedgerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels {
        AppViewModel.factory((application as LedgerApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HotspotLedgerTheme {
                App(viewModel)
            }
        }
    }
}

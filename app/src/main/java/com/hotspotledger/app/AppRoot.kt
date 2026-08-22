package com.hotspotledger.app

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hotspotledger.app.ui.LedgerViewModel
import com.hotspotledger.app.ui.navigation.LedgerNavHost

/** The composition root: builds the ViewModel and hands it to the navigation graph. */
@Composable
fun LedgerApplicationRoot(app: LedgerApp) {
    val viewModel: LedgerViewModel = viewModel(factory = LedgerViewModel.factory(app.repository))
    LedgerNavHost(viewModel = viewModel)
}

package com.hotspotledger.app

import android.app.Application
import com.hotspotledger.app.data.AppDatabase
import com.hotspotledger.app.data.LedgerRepository
import com.hotspotledger.app.data.seedIfEmpty
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LedgerApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob())

    val database by lazy { AppDatabase.get(this) }
    val repository by lazy { LedgerRepository(database) }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            seedIfEmpty(database)
        }
    }
}

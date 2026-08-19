package com.hotspotledger.app

import android.app.Application
import com.hotspotledger.app.data.AppDatabase
import com.hotspotledger.app.data.LedgerRepository

class LedgerApp : Application() {
    val database by lazy { AppDatabase.get(this) }
    val repository by lazy { LedgerRepository(database) }
}

package com.redwooddigital.callshield

import android.app.Application
import com.redwooddigital.callshield.screening.ScreeningRulesRefresher

class CallShieldApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ScreeningRulesRefresher.refreshAsync(this)
    }
}

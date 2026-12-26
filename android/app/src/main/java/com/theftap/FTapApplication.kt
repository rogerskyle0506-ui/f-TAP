package com.theftap

import android.app.Application
import com.theftap.data.BlackoutStore
import com.theftap.service.BartenderNotifier

/**
 * Zero-account, 100% local application entrypoint.
 * Raw intercepted message strings stay strictly in transient RAM and are never written to disk.
 */
class FTapApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { BlackoutStore.init(this) }
        runCatching { BartenderNotifier.ensureChannels(this) }
    }
}

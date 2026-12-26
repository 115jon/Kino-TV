package com.nuvio.tv.updater

import com.nuvio.tv.BuildConfig
import com.nuvio.tv.core.build.AppFeaturePolicy
import org.junit.Assert.assertEquals
import org.junit.Test

class KinoUpdatePolicyTest {
    @Test
    fun onlyTheProductionPackageCanInstallReleaseUpdates() {
        assertEquals(
            BuildConfig.APPLICATION_ID == "site.x115jon.kino.tv",
            AppFeaturePolicy.inAppUpdatesEnabled
        )
    }
}

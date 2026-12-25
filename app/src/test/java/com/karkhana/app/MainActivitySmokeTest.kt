package com.karkhana.app

import android.os.Looper
import androidx.test.core.app.ActivityScenario
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class MainActivitySmokeTest {

    @Test
    @Config(sdk = [24])
    fun launchesFreshInstallOnApi24() {
        ActivityScenario.launch(MainActivity::class.java).use {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    @Config(sdk = [34])
    fun launchesFreshInstallOnApi34() {
        ActivityScenario.launch(MainActivity::class.java).use {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
    }
}

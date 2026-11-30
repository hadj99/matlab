package com.example

import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityStartupTest {
    @Test
    fun launchesWithoutFirebaseConfiguration() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        val activity = controller.setup().get()

        assertNotNull(activity.window.decorView)
        controller.pause().stop().destroy()
    }
}

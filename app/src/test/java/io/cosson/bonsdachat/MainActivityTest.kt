package io.cosson.bonsdachat

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "en-rUS")
class MainActivityTest {
    @Test
    fun `the app is French on an English phone`() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).get()
        assertEquals("fr", activity.resources.configuration.locales[0].language)
    }
}

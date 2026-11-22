package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SessionPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ATU ONE", appName)
    }

    @Test
    fun `global theme defaults to dark navy and toggles to light mode`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)

        assertTrue(prefs.sessionFlow.first().isDarkTheme)

        prefs.setDarkTheme(false)
        assertFalse(prefs.sessionFlow.first().isDarkTheme)

        prefs.setDarkTheme(true)
        assertTrue(prefs.sessionFlow.first().isDarkTheme)
    }

    @Test
    fun `fresh session is not logged into any random account`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SessionPreferences(context)
        val initial = prefs.sessionFlow.first()

        assertFalse(initial.isLoggedIn)
        assertEquals("", initial.studentId)
        assertEquals("", initial.email)
    }
}

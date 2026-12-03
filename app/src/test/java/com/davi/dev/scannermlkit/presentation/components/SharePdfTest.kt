package com.davi.dev.scannermlkit.presentation.components

import android.app.Activity
import android.content.Intent
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.clearPdfs
import com.davi.dev.scannermlkit.pdf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SharePdfTest {
    @After
    fun clean() = app().clearPdfs()

    // One test on purpose: FileProvider caches its path roots per authority, so a second test would see the first one's data dir.
    @Test
    fun theChooserStartsInANewTaskOnlyWhenTheContextIsNotAnActivity() {
        val application = app()
        val file = application.pdf("a.pdf", 100f)

        application.sharePdf(file, "Share")
        val fromApplication = shadowOf(application).nextStartedActivity
        assertNotNull(fromApplication)
        assertTrue(fromApplication.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)

        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        activity.sharePdf(file, "Share")
        val fromActivity = shadowOf(activity).nextStartedActivity
        assertNotNull(fromActivity)
        assertEquals(0, fromActivity.flags and Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

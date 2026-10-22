package com.linkdeck.android

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleCallback
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.linkdeck.android.core.settings.AppSettingsStore
import com.linkdeck.android.core.typography.AppFont
import com.linkdeck.android.ui.clipboard.CleanClipboardActivity
import com.linkdeck.android.ui.testlink.TestLinkActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager

@RunWith(AndroidJUnit4::class)
class PlatformCompatibilityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun platformProvidesSocketAwareCertificateVerification() {
        val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        factory.init(null as KeyStore?)
        assertTrue(factory.trustManagers.any { it is X509ExtendedTrustManager })
    }

    @Test
    fun widgetsInflateUsingPlatformRemoteViews() {
        instrumentation.runOnMainSync {
            for (layout in listOf(R.layout.widget_status, R.layout.widget_multilink)) {
                assertNotNull(RemoteViews(context.packageName, layout).apply(context, FrameLayout(context)))
            }
        }
    }

    @Test
    fun bundledFontsLoadOnTheDevice() {
        for (font in AppFont.entries) {
            font.fontRes?.let { assertNotNull(font.displayName, ResourcesCompat.getFont(context, it)) }
        }
    }

    @Test
    fun cameraNativeLibrariesLoadOnTheDevice() {
        System.loadLibrary("surface_util_jni")
        System.loadLibrary("image_processing_util_jni")
    }

    @Test
    fun applicationDisablesUserDataBackup() {
        assertEquals(0, context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun clipboardCleaningCompletesAfterForegroundActivityLaunch() {
        val settings = AppSettingsStore(context)
        val previous = settings.isTrackingCleanerEnabled
        settings.isTrackingCleanerEnabled = true
        val finished = CountDownLatch(1)
        val callback = ActivityLifecycleCallback { activity, stage ->
            if (activity is CleanClipboardActivity && stage == Stage.DESTROYED) finished.countDown()
        }
        instrumentation.runOnMainSync { ActivityLifecycleMonitorRegistry.getInstance().addLifecycleCallback(callback) }
        try {
            ActivityScenario.launch<TestLinkActivity>(Intent(context, TestLinkActivity::class.java)).use { scenario ->
                onView(withId(R.id.editTestLinkInput)).check(matches(isDisplayed()))
                scenario.onActivity { activity ->
                    val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Test", "https://example.com/item?id=42&utm_source=share"))
                    activity.startActivity(Intent(activity, CleanClipboardActivity::class.java))
                }
                assertTrue("Clipboard activity did not finish", finished.await(10, TimeUnit.SECONDS))
                onView(withId(R.id.editTestLinkInput)).check(matches(isDisplayed()))
                scenario.onActivity { activity ->
                    val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    assertEquals("https://example.com/item?id=42", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
                    assertTrue(clipboard.primaryClipDescription?.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true)
                }
            }
        } finally {
            instrumentation.runOnMainSync { ActivityLifecycleMonitorRegistry.getInstance().removeLifecycleCallback(callback) }
            settings.isTrackingCleanerEnabled = previous
        }
    }
}

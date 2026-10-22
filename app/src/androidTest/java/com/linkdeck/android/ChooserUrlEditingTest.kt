package com.linkdeck.android

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.ViewInteraction
import androidx.test.espresso.ViewAction
import androidx.test.espresso.UiController
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.textfield.TextInputLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.linkdeck.android.core.intent.AppResolver
import com.linkdeck.android.core.intent.IntentSanitizer
import com.linkdeck.android.core.model.SanitizationResult
import com.linkdeck.android.core.preference.RoutingPreference
import com.linkdeck.android.core.preference.SharedPreferencesRoutingPreferenceStore
import com.linkdeck.android.core.settings.AppSettingsStore
import com.linkdeck.android.ui.chooser.ChooserActivity
import com.linkdeck.android.ui.inspector.LinkInspectorSecurityBinder
import com.linkdeck.android.core.security.CnameCloakingDetector
import com.linkdeck.android.core.security.TlsCertificateInfo
import com.linkdeck.android.core.security.TlsInspectionResult
import java.util.Date
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.hamcrest.Matcher

@RunWith(AndroidJUnit4::class)
class ChooserUrlEditingTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val settings = AppSettingsStore(context)
    private var scenario: ActivityScenario<ChooserActivity>? = null
    private lateinit var originalSettings: List<Boolean>

    @Before
    fun setUp() {
        originalSettings = listOf(
            settings.isAutomaticRoutingEnabled, settings.isRedirectCheckingEnabled,
            settings.isDeAmpingEnabled, settings.isTrackingCleanerEnabled, settings.isCnameDetectionEnabled
        )
        settings.isAutomaticRoutingEnabled = false
        settings.isRedirectCheckingEnabled = false
        settings.isDeAmpingEnabled = false
        settings.isTrackingCleanerEnabled = true
    }

    @After
    fun tearDown() {
        scenario?.close()
        settings.isAutomaticRoutingEnabled = originalSettings[0]
        settings.isRedirectCheckingEnabled = originalSettings[1]
        settings.isDeAmpingEnabled = originalSettings[2]
        settings.isTrackingCleanerEnabled = originalSettings[3]
        settings.isCnameDetectionEnabled = originalSettings[4]
    }

    @Test
    fun copyFollowsCleanedAndOriginalSelection() {
        val original = "https://example.com/item?id=7&utm_source=mail"
        launch(original)
        onDialogView(R.id.btnCopyLink).perform(click())
        assertClipboard("https://example.com/item?id=7")
        onDialogView(R.id.cbOpenOriginalLink).perform(click())
        onDialogView(R.id.btnCopyLink).perform(click())
        assertClipboard(original)
        scenario!!.recreate()
        onDialogView(R.id.btnCopyLink).perform(click())
        assertClipboard(original)
    }

    @Test
    fun editUsesTheOriginalSelectionAndCancelDiscardsDraft() {
        val original = "https://example.com/item?id=7&utm_source=mail"
        launch(original)
        onDialogView(R.id.cbOpenOriginalLink).perform(click())
        onDialogView(R.id.btnEditLink).perform(click())
        onDialogView(R.id.editInspectorUrl).check(matches(withText(original)))
        onDialogView(R.id.editInspectorUrl).perform(replaceText("https://other.example/path"))
        closeSoftKeyboard()
        onDialogView(R.id.btnInspectorCancelEdit).perform(click())
        onDialogView(R.id.btnInspectorDone).perform(click())
        onDialogView(R.id.btnCopyLink).perform(click())
        assertClipboard(original)
    }

    @Test
    fun applyRechecksDestinationAndCleansTheNewUrl() {
        launch("https://example.com/item")
        onDialogView(R.id.btnEditLink).perform(click())
        onDialogView(R.id.editInspectorUrl).perform(replaceText("https://example.org/item?id=42&utm_source=share&fbclid=click"))
        closeSoftKeyboard()
        onDialogView(R.id.btnInspectorApplyUrl).perform(click())
        onDialogView(R.id.textHost).check(matches(withText("example.org")))
        onDialogView(R.id.btnCopyLink).perform(click())
        assertClipboard("https://example.org/item?id=42")
        onDialogView(R.id.btnInspectLink).perform(click())
        onDialogView(R.id.textInspectorDestinationUrl).check(matches(withText("https://example.org/item?id=42")))
    }

    @Test
    fun systemBackFromEditorKeepsTheChooserAndDiscardsTheDraft() {
        launch("https://example.com/item?id=7")
        onDialogView(R.id.btnEditLink).perform(click())
        onDialogView(R.id.editInspectorUrl).perform(replaceText("https://example.org/changed"))
        closeSoftKeyboard()
        pressBack()
        onDialogView(R.id.btnCopyLink).perform(click())
        assertClipboard("https://example.com/item?id=7")
    }

    @Test
    fun httpsDetailsDoNotClaimTrustBeforeCertificateVerification() {
        launch("https://example.com/item")
        onDialogView(R.id.btnInspectLink).perform(click())
        onDialogView(R.id.textSecurityTransportStatus).check(matches(withText(R.string.inspector_tls_secure)))
        onDialogView(R.id.textSecurityTransportStatus).check { view, error ->
            if (error != null) throw error
            LinkInspectorSecurityBinder.renderTlsResult(
                view.context, view.rootView, TlsInspectionResult.HandshakeFailed("Untrusted certificate", null)
            )
        }
        onDialogView(R.id.textSecurityTransportStatus).check(matches(withText(R.string.inspector_tls_failed)))
        onDialogView(R.id.btnInspectCertificate).check(matches(isDisplayed()))
    }

    @Test
    fun disabledCnameSectionStaysGoneAfterCertificateDetailsAppear() {
        settings.isCnameDetectionEnabled = false
        launch("https://example.com/item")
        onDialogView(R.id.btnInspectLink).perform(click())
        onDialogView(R.id.textSecurityTransportStatus).check { view, error ->
            if (error != null) throw error
            val root = view.rootView
            LinkInspectorSecurityBinder.renderTlsResult(view.context, root, verifiedCertificate())
            assertEquals(View.VISIBLE, root.findViewById<View>(R.id.layoutCertificateDetails).visibility)
            val section = root.findViewById<View>(R.id.layoutCnameSection)
            assertEquals(View.GONE, section.visibility)
            assertTrue(section is android.view.ViewGroup)
            assertTrue(root.findViewById<View>(R.id.textCnameStatus).parent === section)
            assertTrue(root.findViewById<View>(R.id.textCnameDesc).parent === section)
        }
        scenario!!.recreate()
        onDialogView(R.id.textSecurityTransportStatus).check { view, error ->
            if (error != null) throw error
            assertEquals(View.GONE, view.rootView.findViewById<View>(R.id.layoutCnameSection).visibility)
        }
    }

    @Test
    fun cnameSectionAppearsOnlyWithAResultAndHidesAgainWhenCleared() {
        settings.isCnameDetectionEnabled = true
        launch("https://example.com/item")
        onDialogView(R.id.btnInspectLink).perform(click())
        onDialogView(R.id.textSecurityTransportStatus).check { view, error ->
            if (error != null) throw error
            val root = view.rootView
            val section = root.findViewById<View>(R.id.layoutCnameSection)
            LinkInspectorSecurityBinder.renderTlsResult(view.context, root, verifiedCertificate())
            assertEquals(View.GONE, section.visibility)
            val results = listOf(
                CnameCloakingDetector.CnameResult.DirectResolution,
                CnameCloakingDetector.CnameResult.Clean("cdn.example.com"),
                CnameCloakingDetector.CnameResult.CloakingDetected("metrics.example.com", "Example tracker"),
                CnameCloakingDetector.CnameResult.Error("Lookup unavailable")
            )
            for (result in results) {
                LinkInspectorSecurityBinder.renderCnameResult(view.context, root, result)
                assertEquals(View.VISIBLE, section.visibility)
                assertTrue(root.findViewById<TextView>(R.id.textCnameStatus).text.isNotBlank())
                LinkInspectorSecurityBinder.renderCnameResult(view.context, root, null)
                assertEquals(View.GONE, section.visibility)
            }
        }
    }

    private fun verifiedCertificate() = TlsInspectionResult.Success(
        TlsCertificateInfo(
            protocol = "TLSv1.3", cipherSuite = "TLS_AES_128_GCM_SHA256",
            subjectCn = "example.com", subjectOrg = null,
            issuerCn = "Example issuer", issuerOrg = null,
            validFrom = Date(0), validTo = Date(4_102_444_800_000L),
            daysRemaining = 1, isExpired = false, isExpiringSoon = false,
            serialNumberHex = "01", publicKeyAlgorithm = "EC", publicKeySizeBits = 256,
            signatureAlgorithm = "SHA256withECDSA", sha256Fingerprint = "00:11:22:33",
            subjectAlternativeNames = listOf("example.com")
        )
    )

    @Test
    fun urlActionLabelsRemainVisibleWhenTextSizeDoubles() {
        launch("https://example.com/item")
        onDialogView(R.id.btnInspectLink).perform(click())
        val actions = listOf(R.id.btnInspectorCopyUrl, R.id.btnInspectorEditUrl)
        for (id in actions) {
            onDialogView(id).check { view, error ->
                if (error != null) throw error
                (view as TextView).setTextSize(TypedValue.COMPLEX_UNIT_PX, view.textSize * 2)
            }
        }
        for (id in actions) {
            onDialogView(id).check { view, error ->
                if (error != null) throw error
                val button = view as TextView
                val layout = button.layout
                val details = "${button.text}: lines=${layout.lineCount}, maxLines=${button.maxLines}, " +
                    "layoutHeight=${layout.height}, height=${button.height}, " +
                    "padding=${button.compoundPaddingTop + button.compoundPaddingBottom}"
                assertEquals(details, button.text.length, layout.getLineEnd(layout.lineCount - 1))
                for (line in 0 until layout.lineCount) assertEquals(details, 0, layout.getEllipsisCount(line))
                assertTrue(details, layout.height <= button.height - button.compoundPaddingTop - button.compoundPaddingBottom)
            }
        }
    }

    @Test
    fun invalidSchemeShowsErrorWithoutReplacingTheLink() {
        launch("https://example.com/item")
        onDialogView(R.id.btnEditLink).perform(click())
        onDialogView(R.id.editInspectorUrl).perform(replaceText("javascript:alert(1)"))
        closeSoftKeyboard()
        onDialogView(R.id.btnInspectorApplyUrl).perform(click())
        onDialogView(R.id.layoutInspectorUrlInput).check { view, error ->
            if (error != null) throw error
            assertNotNull((view as TextInputLayout).error)
        }
        onDialogView(R.id.editInspectorUrl).check(matches(isDisplayed()))
        onDialogView(R.id.btnInspectorCancelEdit).perform(click())
        onDialogView(R.id.btnInspectorDone).perform(click())
        onDialogView(R.id.btnCopyLink).perform(click())
        assertClipboard("https://example.com/item")
    }

    @Test
    fun draftAndCallbacksSurviveActivityRecreation() {
        launch("https://example.com/item")
        onDialogView(R.id.btnEditLink).perform(click())
        val draft = "https://example.org/changed?id=99&utm_source=share"
        onDialogView(R.id.editInspectorUrl).perform(replaceText(draft))
        closeSoftKeyboard()
        scenario!!.recreate()
        onDialogView(R.id.editInspectorUrl).check(matches(withText(draft)))
        closeSoftKeyboard()
        onDialogView(R.id.btnInspectorApplyUrl).perform(click())
        onDialogView(R.id.textHost).check(matches(withText("example.org")))
        onDialogView(R.id.btnCopyLink).perform(click())
        assertClipboard("https://example.org/changed?id=99")
    }

    @Test
    fun applyingAnEditKeepsChooserOpenWhenAutomaticRoutingMatches() {
        launch("https://example.com/item")
        val input = (IntentSanitizer.sanitizeUrl("https://example.org/changed") as SanitizationResult.Success).link
        val target = AppResolver(context.packageManager, context.packageName).resolve(input).first()
        val store = SharedPreferencesRoutingPreferenceStore(context)
        val previous = store.getAllPreferences().firstOrNull { it.domain == "example.org" }
        try {
            store.savePreference(RoutingPreference("example.org", target.packageName, target.appLabel))
            settings.isAutomaticRoutingEnabled = true
            onDialogView(R.id.btnEditLink).perform(click())
            onDialogView(R.id.editInspectorUrl).perform(replaceText(input.rawUrl))
            closeSoftKeyboard()
            onDialogView(R.id.btnInspectorApplyUrl).perform(click())
            onDialogView(R.id.textHost).check(matches(withText("example.org")))
            scenario!!.onActivity { assertFalse(it.isFinishing) }
        } finally {
            store.removePreference("example.org")
            previous?.let(store::savePreference)
        }
    }

    private fun onDialogView(id: Int): ViewInteraction = onView(withId(id)).inRoot(isDialog())
        .perform(object : ViewAction {
            override fun getConstraints(): Matcher<View> = isDisplayed()
            override fun getDescription() = "wait for the bottom sheet to settle"
            override fun perform(uiController: UiController, view: View) {
                val sheet = generateSequence(view) { it.parent as? View }
                    .first { it.id == com.google.android.material.R.id.design_bottom_sheet }
                val behavior = BottomSheetBehavior.from(sheet)
                val deadline = SystemClock.uptimeMillis() + 5_000
                do {
                    uiController.loopMainThreadForAtLeast(16)
                    val moving = behavior.state == BottomSheetBehavior.STATE_SETTLING ||
                        behavior.state == BottomSheetBehavior.STATE_DRAGGING
                    if (!moving && !sheet.isLayoutRequested) return
                } while (SystemClock.uptimeMillis() < deadline)
                throw AssertionError("Bottom sheet did not settle; state=${behavior.state}")
            }
        })

    private fun launch(url: String) {
        scenario = ActivityScenario.launch(Intent(context, ChooserActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(url)
        })
    }

    private fun assertClipboard(expected: String) {
        scenario!!.onActivity {
            val clipboard = it.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            assertEquals(expected, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        }
    }
}

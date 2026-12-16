package com.sdm.downloadmanager

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Not a pass/fail test: walks the main screens and saves screenshots, so layouts can be checked at
 * several screen sizes (tools/screens.sh runs it per size and collects the images). Skipped in the
 * normal test run unless the "size" argument is given.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val size: String? = InstrumentationRegistry.getArguments().getString("size")
    private val dir by lazy {
        File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "screens").apply { mkdirs() }
    }

    private fun exists(text: String) = rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun settle() { rule.waitForIdle(); Thread.sleep(900); rule.waitForIdle() }

    private fun save(node: SemanticsNodeInteraction, name: String) {
        settle()
        val bmp = node.captureToImage().asAndroidBitmap()
        File(dir, "$size-$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun shot(name: String) = save(rule.onAllNodes(isRoot()).onFirst(), name)
    private fun dialogShot(name: String) = save(rule.onAllNodes(isRoot()).onLast(), name)
    private fun tab(label: String) { rule.onNodeWithTag("nav-$label").performClick(); settle() }
    private fun back() { rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }; settle() }

    private fun add(url: String) {
        rule.onAllNodesWithContentDescription("Add download").onFirst().performClick()
        rule.waitUntil(5_000) { exists("Add download") }
        rule.onNode(hasSetTextAction()).performTextInput(url)
        rule.onAllNodesWithText("Next").onFirst().performClick()
        rule.waitUntil(30_000) { exists("Download file") }
    }

    private fun confirm() {
        val label = listOf("Download anyway", "Confirm download", "Download").first { l -> rule.onAllNodesWithText(l).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText(label).onFirst().performClick()
        settle()
    }

    @Test fun captureScreens() {
        if (size == null) return
        rule.waitUntil(15_000) { exists("Skip") || exists("Home") }
        if (exists("Skip")) {
            shot("01-onboarding")
            rule.onAllNodesWithText("Next").onFirst().performClick(); shot("02-onboarding-2")
            rule.onAllNodesWithText("Skip").onFirst().performClick()
        }
        rule.waitUntil(10_000) { rule.onAllNodes(androidx.compose.ui.test.hasTestTag("nav-Home")).fetchSemanticsNodes().isNotEmpty() }
        tab("Downloads")
        add(SMALL); dialogShot("05-add-dialog"); confirm()
        runCatching { add(BIG); confirm() }
        Thread.sleep(4_000)
        tab("Home"); shot("03-home")
        tab("Downloads"); shot("04-downloads")
        tab("Browser"); shot("06-browser")
        tab("Files"); shot("07-files")
        tab("Settings"); shot("08-settings")
        rule.onAllNodesWithText("Appearance").onFirst().performClick(); shot("09-appearance"); back()
        rule.onAllNodesWithText("Queue").fetchSemanticsNodes().let { if (it.isNotEmpty()) { rule.onAllNodesWithText("Queue").onFirst().performClick(); shot("10-queue"); back() } }
    }

    private companion object {
        const val SMALL = "https://github.com/edulazycreator-beep/SDM/releases/download/build-7/SDM-release-build7.apk"
        const val BIG = "https://github.com/edulazycreator-beep/SDM/releases/download/build-55/SDM-release-build55.apk"
    }
}

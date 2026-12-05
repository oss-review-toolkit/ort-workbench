package org.ossreviewtoolkit.workbench.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest

import io.kotest.core.spec.style.WordSpec
import io.kotest.engine.spec.tempfile

import java.io.File

import org.ossreviewtoolkit.workbench.testResultFile

/** A text that is only shown on the Summary screen. */
private const val SUMMARY_TEXT = "https://example.org/app.git"

/** A text that is only shown on the Issues screen. */
private const val ISSUES_TEXT = "Could not resolve the POM of lib-b."

private const val TIMEOUT_MILLIS = 30_000L

@OptIn(ExperimentalTestApi::class)
class AppNavigationTest : WordSpec({
    "The app" should {
        "show the summary after loading a result and switch screens via the menu" {
            runComposeUiTest {
                val controller = WorkbenchController()
                setContent { App(controller) }

                controller.openOrtResult(testResultFile)
                awaitText(SUMMARY_TEXT)

                selectMenuItem(MenuItem.ISSUES)
                awaitText(ISSUES_TEXT)
                assertTextIsNotShown(SUMMARY_TEXT)

                selectMenuItem(MenuItem.SUMMARY)
                awaitText(SUMMARY_TEXT)
                assertTextIsNotShown(ISSUES_TEXT)
            }
        }

        "open the details of a package and go back" {
            runComposeUiTest {
                val controller = WorkbenchController()
                setContent { App(controller) }

                controller.openOrtResult(testResultFile)
                selectMenuItem(MenuItem.PACKAGES)
                awaitText("Details")

                // The packages are sorted by their identifiers, so the second entry after the project is lib-a.
                onAllNodesWithText("Details")[1].performClick()
                awaitContentDescription("Back")
                awaitText("Maven:org.example:lib-a:1.0")
                assertTextIsNotShown("Details")

                onNodeWithContentDescription("Back").performClick()
                awaitText("Details")
                assertContentDescriptionIsNotShown("Back")
            }
        }

        "keep the selected screen of each result" {
            val otherResultFile = tempfile(suffix = ".yml").also { testResultFile.copyTo(it, overwrite = true) }

            runComposeUiTest {
                val controller = WorkbenchController()
                setContent { App(controller) }

                controller.openOrtResult(testResultFile)
                selectMenuItem(MenuItem.ISSUES)
                awaitText(ISSUES_TEXT)

                controller.openOrtResult(otherResultFile)
                awaitText(SUMMARY_TEXT)

                selectResult(testResultFile)
                awaitText(ISSUES_TEXT)

                selectResult(otherResultFile)
                awaitText(SUMMARY_TEXT)
            }
        }

        "show the remaining result after closing the selected one" {
            val otherResultFile = tempfile(suffix = ".yml").also { testResultFile.copyTo(it, overwrite = true) }

            runComposeUiTest {
                val controller = WorkbenchController()
                setContent { App(controller) }

                controller.openOrtResult(testResultFile)
                selectMenuItem(MenuItem.ISSUES)
                awaitText(ISSUES_TEXT)

                controller.openOrtResult(otherResultFile)
                awaitText(SUMMARY_TEXT)

                // Both results have the same name, so close the selected one via its position in the menu.
                openResultMenu()
                onAllNodesWithContentDescription("close")[1].performClick()

                awaitText(ISSUES_TEXT)
                assertTextIsNotShown(otherResultFile.absolutePath)
            }
        }
    }
})

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.selectMenuItem(item: MenuItem) {
    onNodeWithContentDescription(item.label).performClick()
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.openResultMenu() {
    onNodeWithContentDescription("collapse").performClick()
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.selectResult(file: File) {
    openResultMenu()
    onNodeWithText(file.absolutePath).performClick()
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.awaitText(text: String) {
    waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.awaitContentDescription(description: String) {
    waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
        onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
    }
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.assertTextIsNotShown(text: String) {
    onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() || error("The text '$text' is shown.")
}

@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.assertContentDescriptionIsNotShown(description: String) {
    onAllNodesWithContentDescription(description).fetchSemanticsNodes().isEmpty() ||
        error("The content description '$description' is shown.")
}

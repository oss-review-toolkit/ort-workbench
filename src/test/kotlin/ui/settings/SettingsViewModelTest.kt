package org.ossreviewtoolkit.workbench.ui.settings

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.shouldBe

import org.ossreviewtoolkit.utils.ort.ortDataDirectory
import org.ossreviewtoolkit.workbench.awaitValue
import org.ossreviewtoolkit.workbench.model.WorkbenchTheme
import org.ossreviewtoolkit.workbench.testConfigDir
import org.ossreviewtoolkit.workbench.ui.WorkbenchController

class SettingsViewModelTest : WordSpec({
    "SettingsViewModel" should {
        "show the settings of the controller and change them" {
            // Write the settings before creating the controller, so that waiting for them below ensures that the
            // controller has finished loading them and does not overwrite the changes made by the test.
            ortDataDirectory.resolve("workbench/settings.yml").apply { parentFile.mkdirs() }.writeText(
                """
                ortConfigDir: "${testConfigDir.invariantSeparatorsPath}"
                theme: "DARK"
                """.trimIndent()
            )

            val controller = WorkbenchController()
            val viewModel = SettingsViewModel(controller)

            viewModel.theme.awaitValue { it == WorkbenchTheme.DARK }
            viewModel.ortConfigDir.value.fileInfo.file shouldBe testConfigDir
            viewModel.ortConfigDir.value.fileInfo.exists shouldBe true

            viewModel.setTheme(WorkbenchTheme.LIGHT)

            viewModel.theme.awaitValue { it == WorkbenchTheme.LIGHT }
            controller.settings.value.theme shouldBe WorkbenchTheme.LIGHT
        }
    }
})

package org.ossreviewtoolkit.workbench.ui.dependencies

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.containExactlyInAnyOrder
import io.kotest.matchers.should

import org.ossreviewtoolkit.workbench.awaitValueOfType
import org.ossreviewtoolkit.workbench.createTestOrtModel

class DependenciesViewModelTest : WordSpec({
    "state" should {
        "contain the dependency tree" {
            val viewModel = DependenciesViewModel(createTestOrtModel())

            val state = viewModel.state.awaitValueOfType<DependenciesState.Success>()

            // The order of the scopes is not defined, so only check the keys, which contain the path in the tree.
            state.treeState.items.map { it.key } should containExactlyInAnyOrder(
                "Maven:org.example:app:1.0",
                "Maven:org.example:app:1.0|compile",
                "Maven:org.example:app:1.0|compile|Maven:org.example:lib-a:1.0",
                "Maven:org.example:app:1.0|compile|Maven:org.example:lib-a:1.0|Maven:org.example:lib-b:1.0",
                "Maven:org.example:app:1.0|test",
                "Maven:org.example:app:1.0|test|Maven:org.example:lib-c:1.0"
            )
        }
    }
})

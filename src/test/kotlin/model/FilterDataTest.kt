package org.ossreviewtoolkit.workbench.model

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.beEmpty
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe

class FilterDataTest : WordSpec({
    "updateOptions()" should {
        "replace the options" {
            val filterData = FilterData(options = listOf("a", "b"))

            val updated = filterData.updateOptions(listOf("c", "b"))

            updated.options should containExactly("c", "b")
            updated.selectedItem shouldBe null
        }

        "keep the selected item if it is still an option" {
            val filterData = FilterData(options = listOf("a", "b"), selectedItem = "b")

            val updated = filterData.updateOptions(listOf("b", "c"))

            updated.options should containExactly("b", "c")
            updated.selectedItem shouldBe "b"
        }

        "reset the selected item if it is not an option anymore" {
            val filterData = FilterData(options = listOf("a", "b"), selectedItem = "a")

            val updated = filterData.updateOptions(listOf("b", "c"))

            updated.options should containExactly("b", "c")
            updated.selectedItem shouldBe null
        }

        "reset the selected item if there are no options anymore" {
            val filterData = FilterData(options = listOf("a"), selectedItem = "a")

            val updated = filterData.updateOptions(emptyList())

            updated.options should beEmpty()
            updated.selectedItem shouldBe null
        }

        "keep a selected item that was not an option before if it is an option now" {
            val filterData = FilterData(selectedItem = "a")

            val updated = filterData.updateOptions(listOf("a"))

            updated.selectedItem shouldBe "a"
        }

        "keep duplicate options and their order" {
            val updated = FilterData<String>().updateOptions(listOf("b", "a", "b"))

            updated.options should containExactly("b", "a", "b")
        }

        "not change the original instance" {
            val filterData = FilterData(options = listOf("a"), selectedItem = "a")

            filterData.updateOptions(listOf("b"))

            filterData shouldBe FilterData(options = listOf("a"), selectedItem = "a")
        }
    }
})

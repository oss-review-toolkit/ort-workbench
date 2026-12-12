package org.ossreviewtoolkit.workbench.composables

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.collections.containExactly
import io.kotest.matchers.collections.haveSize
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe

class ListScreenListTest : WordSpec({
    "toUniqueKeys()" should {
        "return the keys of the items if they are unique" {
            val keys = listOf("lib-a", "lib-b").toUniqueKeys { it.uppercase() }

            keys should containExactly("LIB-A", "LIB-B")
        }

        "keep the key of an item if other items are removed" {
            val keys = listOf("lib-a", "lib-b", "lib-c").toUniqueKeys { it }
            val filteredKeys = listOf("lib-a", "lib-c").toUniqueKeys { it }

            filteredKeys should containExactly(keys[0], keys[2])
        }

        "return unique keys if items have the same key" {
            val keys = listOf("lib-a", "lib-b", "lib-a", "lib-a").toUniqueKeys { it }

            keys.toSet() should haveSize(4)
            keys[0] shouldBe "lib-a"
            keys[1] shouldBe "lib-b"
        }
    }
})

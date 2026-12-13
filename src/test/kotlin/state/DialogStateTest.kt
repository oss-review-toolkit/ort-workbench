package org.ossreviewtoolkit.workbench.state

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.shouldBe

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch

class DialogStateTest : WordSpec({
    "awaitResult()" should {
        "return the result passed to onResult()" {
            val state = DialogState<String>()

            val result = async(start = CoroutineStart.UNDISPATCHED) { state.awaitResult() }

            state.isAwaiting shouldBe true

            state.onResult("result")

            result.await() shouldBe "result"
            state.isAwaiting shouldBe false
        }

        "reset the state if the awaiting coroutine is cancelled" {
            val state = DialogState<String>()

            val job = launch(start = CoroutineStart.UNDISPATCHED) { state.awaitResult() }
            job.cancelAndJoin()

            state.isAwaiting shouldBe false
        }

        "not reset the state of a newer call if an older call is cancelled" {
            val state = DialogState<String>()

            val olderJob = launch(start = CoroutineStart.UNDISPATCHED) { state.awaitResult() }
            val newerResult = async(start = CoroutineStart.UNDISPATCHED) { state.awaitResult() }
            olderJob.cancelAndJoin()

            state.isAwaiting shouldBe true

            state.onResult("result")

            newerResult.await() shouldBe "result"
            state.isAwaiting shouldBe false
        }

        "pass the result only to the newest call if it is called several times" {
            val state = DialogState<String>()

            val olderJob = launch(start = CoroutineStart.UNDISPATCHED) { state.awaitResult() }
            val newerResult = async(start = CoroutineStart.UNDISPATCHED) { state.awaitResult() }

            state.onResult("result")

            newerResult.await() shouldBe "result"
            olderJob.isActive shouldBe true
            state.isAwaiting shouldBe false

            olderJob.cancelAndJoin()

            state.isAwaiting shouldBe false
        }
    }

    "onResult()" should {
        "do nothing if no result is awaited" {
            val state = DialogState<String>()

            state.onResult("result") shouldBe null

            state.isAwaiting shouldBe false
        }
    }
})

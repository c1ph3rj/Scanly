package `in`.c1ph3rj.scanly.core.engine

import `in`.c1ph3rj.scanly.core.engine.StepReport.Outcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The order of steps, who releases which image, and what a failure or a cancellation leaves behind. */
class PagePipelineTest {
    /** Compared by identity, like a bitmap. */
    private class Image(val name: String) {
        override fun toString() = name
    }

    /** Runs when the recipe names it. */
    private class Step(
        override val name: String,
        override val required: Boolean = false,
        private val work: (Image) -> Image?,
    ) : PageStep<Image, Set<String>> {
        override fun appliesTo(recipe: Set<String>) = name in recipe
        override fun run(page: Image, recipe: Set<String>) = work(page)
    }

    private val photo = Image("photo")

    /** Every release in order, so a double release shows up as a repeated image. */
    private val released = mutableListOf<Image>()

    private fun pipeline(vararg steps: Step) =
        PagePipeline<Image, Set<String>>(steps.toList(), release = { released += it })

    private fun adds(name: String) = Step(name) { Image("$it+$name") }

    private fun fails(name: String, error: Throwable, required: Boolean = false) = Step(name, required) { throw error }

    @Test
    fun stepsRunInOrderOnTheResultOfTheStepBefore() = runBlocking {
        val result = pipeline(adds("a"), adds("b"), adds("c")).run(photo, setOf("c", "b", "a"))

        assertEquals("photo+a+b+c", result.image.name)
        assertEquals(listOf("a", "b", "c"), result.reports.map { it.name })
        assertTrue(result.reports.all { it.outcome == Outcome.CHANGED })
    }

    @Test
    fun aStepTheRecipeDoesNotNeedIsSkippedAndReported() = runBlocking {
        val unwanted = Step("b") { error("A skipped step must not run") }
        val result = pipeline(adds("a"), unwanted, adds("c")).run(photo, setOf("a", "c"))

        assertEquals("photo+a+c", result.image.name)
        assertEquals(listOf(Outcome.CHANGED, Outcome.SKIPPED, Outcome.CHANGED), result.reports.map { it.outcome })
    }

    @Test
    fun everyReplacedImageIsReleasedOnceAndTheResultNever() = runBlocking {
        val first = Image("first")
        val second = Image("second")
        val result = pipeline(
            Step("a") { first },
            Step("b") { null },
            Step("c") { second },
        ).run(photo, setOf("a", "b", "c"))

        assertSame(second, result.image)
        assertEquals(listOf(photo, first), released)
    }

    @Test
    fun nullAndTheSameImageBothLeaveThePageAlone() = runBlocking {
        val result = pipeline(Step("a") { null }, Step("b") { it }).run(photo, setOf("a", "b"))

        assertSame(photo, result.image)
        assertEquals(listOf(Outcome.UNCHANGED, Outcome.UNCHANGED), result.reports.map { it.outcome })
        assertEquals(emptyList<Image>(), released)
    }

    @Test
    fun aPipelineWithNothingToDoReturnsThePhoto() = runBlocking {
        assertSame(photo, pipeline().run(photo, emptySet()).image)
        assertSame(photo, pipeline(adds("a")).run(photo, emptySet()).image)
        assertEquals(emptyList<Image>(), released)
    }

    @Test
    fun aFailedOptionalStepIsReportedAndTheNextOneGetsTheImageBeforeIt() = runBlocking {
        val failure = IllegalStateException("no text")
        val made = Image("made")
        var seenByNext: Image? = null
        val result = pipeline(
            Step("a") { made },
            fails("b", failure),
            Step("c") { page -> null.also { seenByNext = page } },
        ).run(photo, setOf("a", "b", "c"))

        assertSame(made, seenByNext)
        assertSame(made, result.image)
        assertEquals(listOf(Outcome.CHANGED, Outcome.FAILED, Outcome.UNCHANGED), result.reports.map { it.outcome })
        assertSame(failure, result.reports[1].error)
        assertNull(result.reports[2].error)
        assertEquals(listOf(photo), released)
    }

    /** Large pages can run out of memory; the page is still worth saving without that step. */
    @Test
    fun runningOutOfMemoryCountsAsAFailedStep() = runBlocking {
        val result = pipeline(fails("a", OutOfMemoryError("too big")), adds("b")).run(photo, setOf("a", "b"))

        assertEquals("photo+b", result.image.name)
        assertEquals(listOf(Outcome.FAILED, Outcome.CHANGED), result.reports.map { it.outcome })
    }

    @Test
    fun aFailedRequiredStepFailsThePageAndReleasesItOnce() = runBlocking {
        val failure = IllegalStateException("no outline")
        val made = Image("made")
        val error = runCatching {
            pipeline(Step("a") { made }, fails("b", failure, required = true), adds("c"))
                .run(photo, setOf("a", "b", "c"))
        }.exceptionOrNull()

        assertSame(failure, error)
        assertEquals(listOf(photo, made), released)
    }

    /** A cancelled step is not a failed one: skipping it would save a page nobody asked for any more. */
    @Test
    fun aStepThatIsCancelledStopsThePipeline() = runBlocking {
        var nextRan = false
        val error = runCatching {
            pipeline(fails("a", CancellationException("stop")), Step("b") { null.also { nextRan = true } })
                .run(photo, setOf("a", "b"))
        }.exceptionOrNull()

        assertTrue("Got $error", error is CancellationException)
        assertTrue("The next step ran", !nextRan)
        assertEquals(listOf(photo), released)
    }

    @Test
    fun cancellingTheJobStopsBeforeTheNextStep() = runBlocking {
        val made = Image("made")
        var nextRan = false
        var finished = false
        lateinit var job: Job
        val steps = pipeline(
            Step("a") { made.also { job.cancel() } },
            Step("b") { null.also { nextRan = true } },
        )
        job = launch(start = CoroutineStart.LAZY) {
            steps.run(photo, setOf("a", "b"))
            finished = true
        }
        job.join()

        assertTrue("The next step ran", !nextRan)
        assertTrue("A cancelled run returned a page", !finished && job.isCancelled)
        assertEquals(listOf(photo, made), released)
    }
}

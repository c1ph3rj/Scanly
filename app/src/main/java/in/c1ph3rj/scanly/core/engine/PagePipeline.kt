package `in`.c1ph3rj.scanly.core.engine

import `in`.c1ph3rj.scanly.core.common.runCatchingImageWork
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * One piece of work on a page. A step only decides whether it is needed and makes the new image;
 * [PagePipeline] owns the images, the order and what happens when a step fails.
 */
interface PageStep<Image : Any, in Recipe> {
    val name: String

    /** Optional steps are skipped when they fail; a required one fails the whole page. */
    val required: Boolean get() = false

    fun appliesTo(recipe: Recipe): Boolean

    /** The new image, or null to leave [page] as it is. Must not change or release [page]. */
    fun run(page: Image, recipe: Recipe): Image?
}

/** What one step did to a page, for logs and tests. */
data class StepReport(val name: String, val outcome: Outcome, val millis: Long, val error: Throwable? = null) {
    enum class Outcome { SKIPPED, UNCHANGED, CHANGED, FAILED }
}

/**
 * Runs [steps] in order. [run] takes over the image it is given: it is either returned or released
 * once a step replaces it, also when a step fails or the work is cancelled between two steps.
 */
class PagePipeline<Image : Any, Recipe>(
    val steps: List<PageStep<Image, Recipe>>,
    private val release: (Image) -> Unit,
) {
    data class Result<Image>(val image: Image, val reports: List<StepReport>)

    suspend fun run(source: Image, recipe: Recipe): Result<Image> {
        val reports = ArrayList<StepReport>(steps.size)
        var image = source
        try {
            for (step in steps) {
                currentCoroutineContext().ensureActive()
                if (!step.appliesTo(recipe)) {
                    reports += StepReport(step.name, StepReport.Outcome.SKIPPED, 0)
                    continue
                }
                val started = System.nanoTime()
                val attempt = runCatchingImageWork { step.run(image, recipe) }
                val millis = (System.nanoTime() - started) / 1_000_000
                val error = attempt.exceptionOrNull()
                if (error != null && step.required) throw error
                val changed = attempt.getOrNull()?.takeIf { it !== image }
                if (changed != null) {
                    release(image)
                    image = changed
                }
                val outcome = when {
                    error != null -> StepReport.Outcome.FAILED
                    changed != null -> StepReport.Outcome.CHANGED
                    else -> StepReport.Outcome.UNCHANGED
                }
                reports += StepReport(step.name, outcome, millis, error)
            }
        } catch (error: Throwable) {
            release(image)
            throw error
        }
        return Result(image, reports)
    }
}

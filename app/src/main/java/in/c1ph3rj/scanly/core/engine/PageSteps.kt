package `in`.c1ph3rj.scanly.core.engine

import android.graphics.Bitmap
import `in`.c1ph3rj.scanly.core.ml.restore.PageRestoration
import `in`.c1ph3rj.scanly.core.processing.BookPageFlattening
import `in`.c1ph3rj.scanly.core.processing.PageStraightener
import `in`.c1ph3rj.scanly.core.processing.PerspectiveBitmapTransform
import `in`.c1ph3rj.scanly.core.processing.ShowThroughRemover

/**
 * The steps that turn an upright photo into a clean page, before its look is drawn.
 * The order matters: text is levelled on the cropped page, show-through is judged against level
 * paper, and sharpening comes last so it never sharpens marks that were about to be removed.
 */
internal object PageSteps {
    val prepare: List<PageStep<Bitmap, PageRecipe>> = listOf(CutOut, Straighten, RemoveShowThrough, Sharpen)

    /** Lifts the page out of the photo: flattened when the recipe asks for it and it works, else a plain crop. */
    object CutOut : PageStep<Bitmap, PageRecipe> {
        override val name = "cut out"
        override val required = true

        override fun appliesTo(recipe: PageRecipe) = recipe.outline != null

        override fun run(page: Bitmap, recipe: PageRecipe): Bitmap {
            val outline = checkNotNull(recipe.outline)
            val flat = if (recipe.flattens) BookPageFlattening.flatten(page, outline) else null
            return flat ?: PerspectiveBitmapTransform.correct(page, outline)
        }
    }

    /** Levels tilted lines of text. */
    object Straighten : PageStep<Bitmap, PageRecipe> {
        override val name = "straighten"

        override fun appliesTo(recipe: PageRecipe) = recipe.straightens

        override fun run(page: Bitmap, recipe: PageRecipe) = PageStraightener.straighten(page)
    }

    /** Fades print from the back of the sheet. */
    object RemoveShowThrough : PageStep<Bitmap, PageRecipe> {
        override val name = "show-through"

        override fun appliesTo(recipe: PageRecipe) = recipe.adjustments.removeShowThrough

        override fun run(page: Bitmap, recipe: PageRecipe) = ShowThroughRemover.remove(page)
    }

    /** AI sharpen, the page's own choice. It only changes pages that are blurry. */
    object Sharpen : PageStep<Bitmap, PageRecipe> {
        override val name = "sharpen"

        override fun appliesTo(recipe: PageRecipe) = recipe.adjustments.ai.sharpen

        override fun run(page: Bitmap, recipe: PageRecipe) = PageRestoration.sharpenIfBlurry(page)
    }
}

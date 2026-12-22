package `in`.c1ph3rj.scanly.core.engine

import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.core.processing.BookPageFlattening
import `in`.c1ph3rj.scanly.domain.model.PageFilterAdjustments
import `in`.c1ph3rj.scanly.domain.model.PageFilterPreset
import `in`.c1ph3rj.scanly.domain.model.ScanMode

/**
 * Everything that decides how an upright photo becomes a finished page. The same photo and the
 * same recipe give the same page, so saving, re-saving and the editor's preview match. (The AI
 * models may round a pixel's last bit differently from run to run; nothing else varies.)
 */
data class PageRecipe(
    /** The page's corners in the upright photo, or null to keep the whole photo. */
    val outline: DocumentCornerQuad? = null,
    val look: PageFilterPreset = PageFilterPreset.AUTO,
    val adjustments: PageFilterAdjustments = PageFilterAdjustments.Default,
    val scanMode: ScanMode = ScanMode.DOCUMENT,
    /** The "Restore pages with AI" setting: flattens curved pages and lets Auto pick the AI look. */
    val restoreWithAi: Boolean = false,
    /** The photo shows a monitor or phone, so Auto may pick the Screen look. */
    val showsScreen: Boolean = false,
) {
    /** Book and Document pages are flattened; cards and pages that already fill the photo are not. */
    val flattens: Boolean
        get() = restoreWithAi && BookPageFlattening.appliesTo(scanMode, outline)

    /** Cards carry little text to level by, and are already square to their outline. */
    val straightens: Boolean
        get() = adjustments.straighten && scanMode != ScanMode.ID_CARD
}

package `in`.c1ph3rj.scanly.feature.camera

import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.core.ml.DocumentCornerQuad
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.model.ScanPage

/** Who decides which way round the ID card guide is. */
enum class CardOrientationMode {
    AUTOMATIC,
    LANDSCAPE,
    PORTRAIT,
    ;

    /** The orientation the user fixed, or null when detection decides. */
    val fixed: CardOrientation?
        get() = when (this) {
            AUTOMATIC -> null
            LANDSCAPE -> CardOrientation.LANDSCAPE
            PORTRAIT -> CardOrientation.PORTRAIT
        }
}

/** The ID card guide as drawn and as detection uses it. */
data class CardGuideState(
    val orientation: CardOrientation = CardOrientation.LANDSCAPE,
    val mode: CardOrientationMode = CardOrientationMode.AUTOMATIC,
)

/**
 * Decides when the card guide turns. It only follows a card that has clearly been the other way
 * round for [framesToTurn] detections over at least [minDurationMillis]; one detection that agrees
 * with the guide starts the count again, so mixed results never make it flip back and forth.
 * Frames that say nothing (no card, or a shape that could be either) are bridged for
 * [maxGapMillis]. Not thread-safe.
 */
class CardOrientationTracker(
    private val framesToTurn: Int = 4,
    private val minDurationMillis: Long = 500L,
    private val maxGapMillis: Long = 600L,
) {
    private var contraryFrames = 0
    private var contrarySinceMillis = 0L
    private var lastContraryMillis = 0L

    /** @return the orientation the guide should have from now on. */
    fun evaluate(seen: CardOrientation?, current: CardOrientation, nowMillis: Long): CardOrientation {
        if (seen == null) return current
        if (seen == current) {
            reset()
            return current
        }
        if (contraryFrames == 0 || nowMillis - lastContraryMillis > maxGapMillis) {
            contraryFrames = 0
            contrarySinceMillis = nowMillis
        }
        contraryFrames += 1
        lastContraryMillis = nowMillis
        if (contraryFrames < framesToTurn || nowMillis - contrarySinceMillis < minDurationMillis) return current
        reset()
        return seen
    }

    fun reset() {
        contraryFrames = 0
    }
}

/**
 * The guide's first guess when the session continues an earlier capture: a retake starts the way
 * the page was, and a missing back side the way its front was. Null when there is nothing to go by.
 */
internal fun startingCardOrientation(
    pages: List<ScanPage>,
    card: IdCardCaptureState,
    replacementId: String?,
): CardOrientation? {
    val page = pages.firstOrNull { it.id == replacementId }
        ?: pages.firstOrNull {
            it.scanMode == ScanMode.ID_CARD && it.idCardPairId != null &&
                it.idCardPairId == card.pairId && it.idCardSide == IdCardSide.FRONT
        }
    return page?.cropQuad?.let(::savedCropOrientation)
}

/**
 * A saved crop is stored relative to its photo, whose shape is not kept. Both 3:4 and 4:3 photos
 * put cards on the same side of square even so (an upright one at 0.84 and 0.47, a level one at
 * 2.1 and 1.2), which is enough for a first guess.
 */
private fun savedCropOrientation(quad: DocumentCornerQuad): CardOrientation =
    if (quad.estimatedAspectRatio() >= 1f) CardOrientation.LANDSCAPE else CardOrientation.PORTRAIT

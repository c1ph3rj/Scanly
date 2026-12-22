package `in`.c1ph3rj.scanly.domain.model

import androidx.annotation.StringRes
import `in`.c1ph3rj.scanly.core.common.appString
import `in`.c1ph3rj.scanly.R

/**
 * On-device document corner models, ordered from fastest to highest accuracy.
 *
 * Storage values stay tied to the underlying asset identity so existing
 * preferences continue to resolve to the same weights after renames:
 * [HIGH] was previously labelled "Accurate" (`accurate` → 384 px regression).
 */
enum class DocumentCornerModel(
    val storageValue: String,
    @param:StringRes val displayNameRes: Int,
) {
    LITE("lite", R.string.document_corner_model_lite),
    STANDARD("standard", R.string.document_corner_model_standard),
    HIGH("accurate", R.string.document_corner_model_high),
    ;

    val displayName: String get() = appString(displayNameRes)


    companion object {
        fun fromStorage(value: String?): DocumentCornerModel =
            entries.firstOrNull { it.storageValue == value }
                // Also covers "high" and "legacy", the removed YOLO-pose model once labelled "Accurate".
                ?: HIGH
    }
}

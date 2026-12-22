package `in`.c1ph3rj.scanly.core.ml

import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel

internal data class ScanlyModelContract(
    val assetPath: String,
    val presenceThreshold: Float,
)

internal object ScanlyModelAssets {
    fun contract(model: DocumentCornerModel): ScanlyModelContract = when (model) {
        DocumentCornerModel.LITE -> ScanlyModelContract(
            assetPath = "models/document_corners_lite.tflite",
            presenceThreshold = 0.875f,
        )
        DocumentCornerModel.STANDARD -> ScanlyModelContract(
            assetPath = "models/document_corners_standard.tflite",
            presenceThreshold = 0.95f,
        )
        DocumentCornerModel.HIGH -> ScanlyModelContract(
            assetPath = "models/document_corners_accurate.tflite",
            presenceThreshold = 0.725f,
        )
    }
}

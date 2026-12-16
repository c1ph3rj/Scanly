package `in`.c1ph3rj.scanly.domain.usecase

import `in`.c1ph3rj.scanly.core.common.ScanlyResult
import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.domain.model.PageCaptureDraft
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.repository.PageRepository
import javax.inject.Inject

class PrepareReplacementCaptureUseCase @Inject constructor(
    private val pageRepository: PageRepository,
) {
    /** @param cardOrientation which way round the camera guide is, for ID card pages. */
    suspend operator fun invoke(
        pageId: String,
        cardOrientation: CardOrientation? = null,
    ): ScanlyResult<PageCaptureDraft> = when (val prepared = pageRepository.prepareReplacementCapture(pageId)) {
        is ScanlyResult.Success -> ScanlyResult.Success(
            prepared.value.copy(
                cardOrientation = cardOrientation.takeIf { prepared.value.scanMode == ScanMode.ID_CARD },
            ),
        )
        is ScanlyResult.Failure -> prepared
    }
}

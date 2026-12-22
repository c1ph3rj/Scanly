package `in`.c1ph3rj.scanly.domain.model

/**
 * Why a page was not simply read with the engine it asked for: [OcrEngine.INDRA] handed it to
 * ML Kit, or ML Kit was needed and isn't on the phone yet. Stored by name.
 */
enum class OcrFallbackReason {
    /** Indra threw while reading this page, or this exact page crashed the process before. */
    INDRA_FAILED,

    /** Indra ran but found no text, and ML Kit did. */
    INDRA_EMPTY,

    /** Indra took longer than the per-page limit. */
    INDRA_TIMEOUT,

    /** Indra could not start this session, or its circuit breaker is open. */
    INDRA_UNAVAILABLE,

    /** The crash guard paused Indra after repeated native crashes. */
    INDRA_SUSPENDED,

    /**
     * ML Kit was needed but Google Play services has not downloaded it. The page is read again
     * once it has; until then the row holds whatever text there was before, or none.
     */
    ML_KIT_NOT_READY,
}

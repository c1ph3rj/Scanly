package `in`.c1ph3rj.scanly.domain.model

/** How the on-device models clean a page up before its filter is drawn. */
enum class AiCleanup(val storageValue: String) {
    OFF("off"),

    /** Shadows and uneven light removed, colours kept. */
    NO_SHADOW("no_shadow"),

    /** Shadow-free page with white paper and dark ink. */
    CLEAN("clean"),

    /** Black text on white, even under strong shadows. */
    BLACK_AND_WHITE("black_and_white");

    companion object {
        fun fromStorage(value: String?): AiCleanup = entries.firstOrNull { it.storageValue == value } ?: OFF
    }
}

/**
 * The AI tools a page uses. They make the page the filter is drawn on, so any filter can follow
 * them. Each page keeps its own choice; the setting only decides how new pages start.
 */
data class AiPageTools(
    val cleanup: AiCleanup = AiCleanup.OFF,
    /** Flattens a curved or folded page. ID cards and pages that fill the photo are left as they are. */
    val flatten: Boolean = false,
    /** Deblurs the page, when it is blurry. */
    val sharpen: Boolean = false,
) {
    val isOff: Boolean get() = this == Off

    companion object {
        val Off = AiPageTools()

        /** What new pages start with when the setting is on. */
        val NewPage = AiPageTools(AiCleanup.NO_SHADOW, flatten = true)
    }
}

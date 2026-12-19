package `in`.c1ph3rj.scanly.domain.model

enum class PageFilterPreset(
    val storageValue: String,
) {
    ORIGINAL("original"),
    AUTO("auto"),

    /** AI page restoration (on-device models): shadows and uneven light removed, colours kept. */
    AI_SHADOW_FREE("ai_shadow_free"),

    /** AI page restoration: shadow-free page with white paper and dark ink. */
    AI_CLEAN("ai_clean"),

    /** AI page restoration: black text on white, even under strong shadows. */
    AI_BLACK_AND_WHITE("ai_black_and_white"),
    MAGIC_COLOR("magic_color"),
    NATURAL_COLOR("natural_color"),
    VIVID_COLOR("vivid_color"),
    SCREEN("screen"),
    GRAYSCALE("grayscale"),
    BLACK_AND_WHITE("black_and_white"),
    WHITEBOARD("whiteboard"),
    FADED("faded");

    /** True for the looks drawn by the on-device restoration models. */
    val isAiRestoration: Boolean
        get() = this == AI_SHADOW_FREE || this == AI_CLEAN || this == AI_BLACK_AND_WHITE

    /** Closest classic look, used when the restoration models are unavailable or fail. */
    val classicFallback: PageFilterPreset
        get() = when (this) {
            AI_SHADOW_FREE -> NATURAL_COLOR
            AI_CLEAN -> MAGIC_COLOR
            AI_BLACK_AND_WHITE -> BLACK_AND_WHITE
            else -> this
        }

    companion object {
        /**
         * Presets removed in the v1.1 filter overhaul, mapped to the closest new look so
         * existing pages, documents and settings keep a sensible filter.
         */
        private val legacyStorageValues: Map<String, PageFilterPreset> = mapOf(
            "enhanced_color" to NATURAL_COLOR,
            "shadow_reduction" to MAGIC_COLOR,
            "clean" to GRAYSCALE,
            "soft_black_and_white" to FADED,
            "receipt" to FADED,
        )

        fun fromStorage(value: String): PageFilterPreset =
            entries.firstOrNull { it.storageValue == value }
                ?: legacyStorageValues[value]
                ?: ORIGINAL

        /** Legacy storage value → replacement storage value (used by the Room migration). */
        val legacyStorageMigrations: Map<String, String>
            get() = legacyStorageValues.mapValues { (_, preset) -> preset.storageValue }
    }
}

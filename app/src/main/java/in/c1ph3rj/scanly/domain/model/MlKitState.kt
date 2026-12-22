package `in`.c1ph3rj.scanly.domain.model

/** Whether ML Kit can read text; Google Play services downloads its model separately. */
enum class MlKitState {
    /** Not looked at yet since the app started. */
    UNKNOWN,

    READY,

    NOT_DOWNLOADED,

    DOWNLOADING,

    /** The download failed or was cancelled, or ML Kit could not start. It can be tried again. */
    FAILED,

    /** This phone has no Google Play services, or they are turned off or too old. */
    UNAVAILABLE,
}

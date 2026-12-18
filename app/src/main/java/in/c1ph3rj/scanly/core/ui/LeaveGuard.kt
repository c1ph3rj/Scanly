package `in`.c1ph3rj.scanly.core.ui

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Lets a screen with unsaved work ask before the navigation rail takes the user away from it.
 * Back is handled by the screen itself.
 */
class LeaveGuard {
    /** Set while there is something to lose; gets the pending navigation to run once confirmed. */
    var onLeaveRequested: ((proceed: () -> Unit) -> Unit)? = null

    fun leave(navigate: () -> Unit) {
        onLeaveRequested?.invoke(navigate) ?: navigate()
    }
}

val LocalLeaveGuard = staticCompositionLocalOf { LeaveGuard() }

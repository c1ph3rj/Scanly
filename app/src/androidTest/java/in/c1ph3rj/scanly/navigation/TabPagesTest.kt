package `in`.c1ph3rj.scanly.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TabPagesTest {
    @get:Rule
    val rule = createComposeRule()

    private var selected by mutableStateOf("a")
    private val lifecycles = mutableMapOf<String, Lifecycle>()
    private var disposed = 0

    private fun show(warmUp: List<String> = emptyList()) = rule.setContent {
        TabPages(selected = selected, warmUp = warmUp, modifier = Modifier.fillMaxSize()) { route ->
            lifecycles[route] = LocalLifecycleOwner.current.lifecycle
            val visit = remember { mutableIntStateOf(0) }
            DisposableEffect(Unit) {
                visit.intValue++
                onDispose { disposed++ }
            }
            Text("$route built ${visit.intValue}")
        }
    }

    @Test
    fun aTabIsKeptAndPausedBehindAnother() {
        show()
        rule.onNodeWithText("a built 1").assertIsDisplayed()
        assertNull("b is not built before it is needed", lifecycles["b"])

        rule.runOnIdle { selected = "b" }
        rule.onNodeWithText("b built 1").assertIsDisplayed()
        rule.onNodeWithText("a built 1").assertIsNotDisplayed()
        rule.runOnIdle {
            assertEquals(Lifecycle.State.CREATED, lifecycles.getValue("a").currentState)
            assertEquals(Lifecycle.State.RESUMED, lifecycles.getValue("b").currentState)
        }

        rule.runOnIdle { selected = "a" }
        rule.onNodeWithText("a built 1").assertIsDisplayed()
        rule.onNodeWithText("b built 1").assertIsNotDisplayed()
        rule.runOnIdle {
            assertEquals(Lifecycle.State.RESUMED, lifecycles.getValue("a").currentState)
            assertEquals(0, disposed)
        }
    }

    @Test
    fun aWarmedTabIsBuiltButStaysHiddenAndPaused() {
        show(warmUp = listOf("b"))
        rule.waitUntil(5_000) { "b" in lifecycles }
        rule.onNodeWithText("b built 1").assertIsNotDisplayed()
        rule.onNodeWithText("a built 1").assertIsDisplayed()
        rule.runOnIdle { assertEquals(Lifecycle.State.CREATED, lifecycles.getValue("b").currentState) }
    }

    @Test
    fun switchingFasterThanTheFadeEndsOnTheLastTab() {
        rule.mainClock.autoAdvance = false
        show()
        rule.mainClock.advanceTimeByFrame()
        for (next in listOf("b", "c", "a", "c")) {
            rule.runOnUiThread { selected = next }
            rule.mainClock.advanceTimeBy(40)
        }
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("c built 1").assertIsDisplayed()
        rule.onNodeWithText("a built 1").assertIsNotDisplayed()
        rule.onNodeWithText("b built 1").assertIsNotDisplayed()
    }
}

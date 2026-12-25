package io.github.halilozel1903.shortcuts

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp")
class ShortcutHostTest {
    @get:Rule
    val compose = createComposeRule()

    private val state = ShortcutState()
    private val runs = mutableListOf<String>()

    @Test
    fun shortcutsComeAndGoWithTheScreen() {
        var editing by mutableStateOf(false)
        compose.setContent {
            ShortcutHost(state = state) {
                Shortcut("New note", Ctrl + Key.N) { runs += "new" }
                if (editing) Shortcut("Bold", Ctrl + Key.B) { runs += "bold" }
            }
        }
        compose.runOnIdle { assertEquals(listOf("New note"), state.shortcuts.map { it.label }) }
        editing = true
        compose.runOnIdle { assertEquals(listOf("New note", "Bold"), state.shortcuts.map { it.label }) }
        editing = false
        compose.runOnIdle { assertEquals(listOf("New note"), state.shortcuts.map { it.label }) }
    }

    @Test
    fun choosingInTheSheetRunsTheShortcut() {
        compose.setContent {
            ShortcutHost(state = state) {
                Shortcut("New note", Ctrl + Key.N, group = "Notes") { runs += "new" }
                Shortcut("Go to pinned", Key.G then Key.P, group = "Go to") { runs += "pinned" }
            }
        }
        compose.runOnIdle { state.isSheetOpen = true }
        compose.onNodeWithText("Go to").assertIsDisplayed()
        compose.onNodeWithText("Go to pinned").performClick()
        compose.runOnIdle {
            assertEquals(listOf("pinned"), runs)
            assertFalse(state.isSheetOpen)
        }
    }

    @Test
    fun enterRunsTheFirstMatch() {
        compose.setContent {
            ShortcutHost(state = state) {
                Shortcut("New note", Ctrl + Key.N) { runs += "new" }
                Shortcut("Duplicate", Ctrl + Key.D) { runs += "duplicate" }
            }
        }
        compose.runOnIdle { state.isSheetOpen = true }
        compose.onNode(hasSetTextAction()).performTextInput("dup")
        compose.onNode(hasSetTextAction()).performImeAction()
        compose.runOnIdle { assertEquals(listOf("duplicate"), runs) }
    }

    @Test
    fun anEmptySearchSaysSo() {
        compose.setContent { ShortcutHost(state = state) { Shortcut("New note", Ctrl + Key.N) {} } }
        compose.runOnIdle { state.isSheetOpen = true }
        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.onNodeWithText("No shortcut matches").assertIsDisplayed()
    }

    @Test
    fun aLayerBlocksEvenWithoutShortcutsOfItsOwn() {
        var open by mutableStateOf(false)
        compose.setContent {
            ShortcutHost(state = state) {
                Column {
                    Shortcut("Save", Ctrl + Key.S) {}
                    if (open) ShortcutLayer { Text("Viewer") }
                }
            }
        }
        compose.runOnIdle { assertEquals(1, state.shortcuts.size) }
        open = true
        compose.runOnIdle { assertEquals(0, state.shortcuts.size) }
        open = false
        compose.runOnIdle { assertEquals(1, state.shortcuts.size) }
    }
}

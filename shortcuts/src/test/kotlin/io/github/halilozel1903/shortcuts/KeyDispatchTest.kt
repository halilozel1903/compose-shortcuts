package io.github.halilozel1903.shortcuts

import android.os.SystemClock
import android.view.InputDevice
import android.view.InputEvent
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import kotlin.test.assertEquals

/** Sends keys to the activity's window, the way the system does. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeyDispatchTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val field = TextFieldState()
    private var next = 0

    private fun press(code: Int, window: Window = compose.activity.window, meta: Int = 0) {
        compose.waitForIdle()
        val now = SystemClock.uptimeMillis()
        listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP).forEach { action ->
            val event = KeyEvent(now, now, action, code, 0, meta, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD)
            callViewRoot(window, "dispatchInputEvent", ClassParameter.from(InputEvent::class.java, event))
        }
    }

    private fun callViewRoot(window: Window, method: String, parameter: ClassParameter<*>) {
        compose.runOnUiThread { ReflectionHelpers.callInstanceMethod<Unit>(window.decorView.parent, method, parameter) }
        compose.waitForIdle()
    }

    private fun showField() = compose.setContent {
        ShortcutHost {
            Column {
                Shortcut("Next", Key.J.alone()) { next++ }
                BasicTextField(field, Modifier.size(200.dp, 48.dp).testTag("field"))
            }
        }
    }

    @Test
    fun shortcutsRunWithoutAnyFocus() {
        showField()
        press(KeyEvent.KEYCODE_J)
        compose.runOnIdle { assertEquals(1, next) }
    }

    @Test
    fun aTextFieldGetsTheKeysItCanUse() {
        showField()
        compose.onNodeWithTag("field").requestFocus()
        press(KeyEvent.KEYCODE_J)
        compose.runOnIdle {
            assertEquals("j", field.text.toString())
            assertEquals(0, next)
        }
    }

    @Test
    fun aNestedLayerDoesNotHandleAKeyTwice() {
        compose.setContent {
            ShortcutHost {
                Shortcut("Next", Key.J.alone()) { next++ }
                ShortcutLayer(blocking = false) { Shortcut("Other", Key.K.alone()) {} }
            }
        }
        press(KeyEvent.KEYCODE_J)
        compose.runOnIdle { assertEquals(1, next) }
    }

    @Test
    fun aDialogHasTheKeysToItself() {
        var zoom = 0
        val state = ShortcutState()
        compose.setContent {
            ShortcutHost(state = state) {
                Shortcut("Next", Key.J.alone()) { next++ }
                Dialog({}) { ShortcutLayer { Shortcut("Zoom", Key.Z.alone()) { zoom++ } } }
            }
        }
        val window = ShadowDialog.getLatestDialog().window!!
        // Robolectric leaves the window focus with the activity, and a window without it drops its keys.
        callViewRoot(window, "windowFocusChanged", ClassParameter.from(Boolean::class.java, true))
        press(KeyEvent.KEYCODE_J, window)
        press(KeyEvent.KEYCODE_Z, window)
        press(KeyEvent.KEYCODE_SLASH, window, KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON)
        compose.runOnIdle {
            assertEquals(0, next)
            assertEquals(1, zoom)
            assertEquals(true, state.isSheetOpen)
        }
    }
}

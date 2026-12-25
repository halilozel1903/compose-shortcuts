package io.github.halilozel1903.shortcuts

import android.view.KeyEvent
import androidx.compose.ui.input.key.Key
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShortcutStateTest {
    private val state = ShortcutState()
    private val runs = mutableListOf<String>()
    private var now = 0L

    private fun add(name: String, keys: KeySequence, layer: Layer = Layer.Bottom, enabled: Boolean = true, repeats: Boolean = false) =
        ShortcutEntry(layer, name, keys, null, enabled, repeats) { runs += name }.also(state::add)

    private fun add(name: String, keys: KeyCombo, layer: Layer = Layer.Bottom, enabled: Boolean = true, repeats: Boolean = false) =
        add(name, keys.asSequence(), layer, enabled, repeats)

    private fun press(code: Int, meta: Int = 0, repeat: Int = 0, after: Long = 100): Boolean {
        now += after
        return state.onKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, repeat, meta))
    }

    private val ctrl = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
    private val shift = KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON

    @Test
    fun modifiersMustMatchExactly() {
        add("undo", Ctrl + Key.Z)
        add("redo", Ctrl + Shift + Key.Z)
        assertTrue(press(KeyEvent.KEYCODE_Z, ctrl))
        assertTrue(press(KeyEvent.KEYCODE_Z, ctrl or shift))
        assertFalse(press(KeyEvent.KEYCODE_Z))
        assertEquals(listOf("undo", "redo"), runs)
    }

    @Test
    fun keyUpAndModifiersAloneAreLeftAlone() {
        add("save", Ctrl + Key.S)
        assertFalse(state.onKeyEvent(KeyEvent(0, 0, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_S, 0, ctrl)))
        assertFalse(press(KeyEvent.KEYCODE_CTRL_LEFT, ctrl))
        assertTrue(runs.isEmpty())
    }

    @Test
    fun aSequenceNeedsBothPressesInTime() {
        add("inbox", Key.G then Key.I)
        assertTrue(press(KeyEvent.KEYCODE_G))
        assertEquals(listOf(Key.G.alone()), state.pending)
        assertTrue(press(KeyEvent.KEYCODE_I))
        assertEquals(emptyList(), state.pending)
        assertEquals(listOf("inbox"), runs)

        press(KeyEvent.KEYCODE_G)
        assertFalse(press(KeyEvent.KEYCODE_I, after = 5_000))
        assertEquals(listOf("inbox"), runs)
    }

    @Test
    fun aBrokenSequenceStillRunsTheOtherShortcut() {
        add("inbox", Key.G then Key.I)
        add("next", Key.J.alone())
        press(KeyEvent.KEYCODE_G)
        assertTrue(press(KeyEvent.KEYCODE_J))
        assertEquals(listOf("next"), runs)
        assertEquals(emptyList(), state.pending)
    }

    @Test
    fun holdingAKeyRepeatsOnlyWhenAsked() {
        add("next", Key.J.alone(), repeats = true)
        add("new", Key.N.alone())
        repeat(3) { press(KeyEvent.KEYCODE_J, repeat = it) }
        repeat(3) { assertTrue(press(KeyEvent.KEYCODE_N, repeat = it)) }
        assertEquals(listOf("next", "next", "next", "new"), runs)
    }

    @Test
    fun theLatestShortcutWinsAndDisabledOnesAreSkipped() {
        add("first", Ctrl + Key.D)
        val second = add("second", Ctrl + Key.D)
        press(KeyEvent.KEYCODE_D, ctrl)
        second.enabled = false
        press(KeyEvent.KEYCODE_D, ctrl)
        state.remove(second)
        press(KeyEvent.KEYCODE_D, ctrl)
        assertEquals(listOf("second", "first", "first"), runs)
    }

    @Test
    fun aBlockingLayerHidesTheScreenBelow() {
        add("save", Ctrl + Key.S)
        add("sheet", Ctrl + Key.Slash, Layer.Always)
        val zoom = add("zoom", Key.Z.alone(), Layer(1, blocking = true))
        assertEquals(listOf("sheet", "zoom"), state.shortcuts.map { it.label })
        assertFalse(press(KeyEvent.KEYCODE_S, ctrl))
        assertTrue(press(KeyEvent.KEYCODE_SLASH, ctrl))
        assertTrue(press(KeyEvent.KEYCODE_Z))
        state.remove(zoom)
        assertTrue(press(KeyEvent.KEYCODE_S, ctrl))
        assertEquals(listOf("sheet", "zoom", "save"), runs)
    }

    @Test
    fun aTypedCharacterFollowsTheKeyboardLayout() {
        add("help", typed('?'))
        assertFalse(press(KeyEvent.KEYCODE_SLASH))
        assertTrue(press(KeyEvent.KEYCODE_SLASH, shift))
        assertEquals(listOf("?"), typed('?').labels)
    }

    @Test
    fun labelsReadLikeTheKeyboard() {
        assertEquals("Ctrl + Shift + Z", (Shift + Ctrl + Key.Z).toString())
        assertEquals("Ctrl + K then S", ((Ctrl + Key.K) then Key.S).toString())
        assertEquals("\u2191", Key.DirectionUp.alone().toString())
        assertEquals("F5", Key.F5.alone().toString())
        assertEquals("Media play", readableName("KEYCODE_MEDIA_PLAY"))
    }

    @Test
    fun theSystemListGetsPlainShortcutsOnly() {
        add("save", Ctrl + Key.S)
        add("inbox", Key.G then Key.I)
        add("help", typed('?'))
        val groups = state.systemGroups("Notes")
        assertEquals(listOf("Notes"), groups.map { it.label })
        val item = groups.single().items.single()
        assertEquals("save", item.label)
        assertEquals(KeyEvent.KEYCODE_S, item.keycode)
        assertEquals(KeyEvent.META_CTRL_ON, item.modifiers)
    }

    @Test
    fun searchLooksAtLabelsGroupsAndKeys() {
        add("New note", Ctrl + Key.N)
        add("Search", Ctrl + Key.F)
        fun find(query: String) = search(state.shortcuts, query, "General").flatMap { it.second }.map { it.label }
        assertEquals(listOf("New note"), find("note"))
        assertEquals(listOf("Search"), find("ctrl f"))
        assertEquals(listOf("New note", "Search"), find("general"))
        assertEquals(emptyList(), find("print"))
    }
}

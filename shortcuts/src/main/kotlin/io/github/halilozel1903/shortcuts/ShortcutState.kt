package io.github.halilozel1903.shortcuts

import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.nativeKeyCode

/** A shortcut that works right now, for lists and menus. */
@Immutable
public class ShortcutInfo internal constructor(
    /** What the shortcut does, such as "New note". */
    public val label: String,
    /** The keys that run it. */
    public val keys: KeySequence,
    /** The heading it is listed under, or null. */
    public val group: String?,
    /** Whether it can run at the moment. A disabled shortcut is listed but does nothing. */
    public val enabled: Boolean,
    private val entry: ShortcutEntry,
) {
    /** Runs the shortcut, unless it is disabled now. */
    public fun run() {
        if (entry.enabled) entry.action()
    }
}

/** Creates and remembers a [ShortcutState]. */
@Composable
public fun rememberShortcutState(): ShortcutState = remember { ShortcutState() }

/** Knows every [Shortcut] on screen, runs them and controls the cheat sheet. */
@Stable
public class ShortcutState {
    private val entries = mutableStateListOf<ShortcutEntry>()
    private val pressed = mutableListOf<KeyCombo>()
    private var lastPressTime = 0L

    /** Whether the cheat sheet is open. [ShortcutHost] shows it. */
    public var isSheetOpen: Boolean by mutableStateOf(false)

    /** The first presses of a sequence that is not finished yet, such as G of "G then I". Empty most of the time. */
    public var pending: List<KeyCombo> by mutableStateOf(emptyList())
        private set

    /**
     * The shortcuts that work now, in the order they were added. When a [ShortcutLayer] blocks the screen below, only
     * its own shortcuts are listed.
     */
    public val shortcuts: List<ShortcutInfo>
        get() = activeEntries().filter { it.label != null }.map { ShortcutInfo(it.label.orEmpty(), it.keys, it.group, it.enabled, it) }

    /**
     * Handles a key event and returns whether a shortcut used it. [ShortcutHost] calls this for every key that nothing
     * on screen used, so call it yourself only for keys that reach you another way.
     */
    public fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN || KeyEvent.isModifierKey(event.keyCode)) return false
        if (pressed.isNotEmpty() && event.eventTime - lastPressTime > SequenceTimeoutMillis) clearPending()
        val active = activeEntries()
        val match = match(active, event)
        if (match != null) {
            if (match.keys.combos.size == pressed.size + 1) {
                clearPending()
                if (event.repeatCount == 0 || match.repeats) match.action()
            } else if (event.repeatCount == 0) {
                pressed += match.keys.combos[pressed.size]
                pending = pressed.toList()
                lastPressTime = event.eventTime
            }
            return true
        }
        if (pressed.isEmpty()) return false
        // "G then X" is not a sequence, but X may be a shortcut of its own.
        clearPending()
        return onKeyEvent(event)
    }

    /**
     * The same shortcuts for Android's own list, which opens with Meta and `/`. Sequences and typed characters can't be
     * shown there and are left out.
     *
     * ```
     * override fun onProvideKeyboardShortcuts(data: MutableList<KeyboardShortcutGroup>, menu: Menu?, deviceId: Int) {
     *     data += shortcutState.systemGroups(defaultLabel = getString(R.string.app_name))
     * }
     * ```
     */
    @RequiresApi(24)
    public fun systemGroups(defaultLabel: String): List<KeyboardShortcutGroup> =
        shortcuts.filter { it.enabled }.groupBy { it.group ?: defaultLabel }.mapNotNull { (group, shortcuts) ->
            val items = shortcuts.mapNotNull { shortcut ->
                val combo = shortcut.keys.combos.singleOrNull()
                combo?.key?.let { KeyboardShortcutInfo(shortcut.label, it.nativeKeyCode, combo.metaState()) }
            }
            if (items.isEmpty()) null else KeyboardShortcutGroup(group, items)
        }

    internal fun add(entry: ShortcutEntry) {
        entries += entry
    }

    internal fun remove(entry: ShortcutEntry) {
        entries -= entry
        clearPending()
    }

    internal fun clearPending() {
        pressed.clear()
        if (pending.isNotEmpty()) pending = emptyList()
    }

    /** The latest shortcut wins, and a whole sequence wins over one that has only started. */
    private fun match(active: List<ShortcutEntry>, event: KeyEvent): ShortcutEntry? {
        val index = pressed.size
        val candidates = active.asReversed().filter { entry ->
            val combos = entry.keys.combos
            entry.enabled && combos.size > index && combos.subList(0, index) == pressed && combos[index].matches(event)
        }
        return candidates.firstOrNull { it.keys.combos.size == index + 1 } ?: candidates.firstOrNull()
    }

    private fun activeEntries(): List<ShortcutEntry> {
        val top = entries.filter { it.layer.blocking }.maxOfOrNull { it.layer.depth } ?: return entries.toList()
        return entries.filter { it.layer.depth >= top }
    }

    private companion object {
        const val SequenceTimeoutMillis = 1_500L
    }
}

/** A registered shortcut. One without a [label] is not listed. */
@Stable
internal class ShortcutEntry(
    val layer: Layer,
    label: String?,
    keys: KeySequence,
    group: String?,
    enabled: Boolean,
    repeats: Boolean,
    var action: () -> Unit,
) {
    var label by mutableStateOf(label)
    var keys by mutableStateOf(keys)
    var group by mutableStateOf(group)
    var enabled by mutableStateOf(enabled)
    var repeats by mutableStateOf(repeats)
}

@Immutable
internal class Layer(val depth: Int, val blocking: Boolean) {
    companion object {
        val Bottom = Layer(depth = 0, blocking = false)

        /** Never blocked, for the keys that open and close the cheat sheet. */
        val Always = Layer(depth = Int.MAX_VALUE, blocking = false)
    }
}

private fun KeyCombo.metaState(): Int = modifiers.fold(0) { state, modifier ->
    state or when (modifier) {
        ModifierKey.Ctrl -> KeyEvent.META_CTRL_ON
        ModifierKey.Alt -> KeyEvent.META_ALT_ON
        ModifierKey.Shift -> KeyEvent.META_SHIFT_ON
        ModifierKey.Meta -> KeyEvent.META_META_ON
    }
}

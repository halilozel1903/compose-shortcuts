package io.github.halilozel1903.shortcuts

import android.view.KeyEvent
import androidx.compose.runtime.Immutable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.nativeKeyCode

/** A modifier key. Join modifiers and a [Key] with `+`: `Ctrl + Shift + Key.Z`. */
public enum class ModifierKey(internal val label: String) {
    Ctrl("Ctrl"),
    Alt("Alt"),
    Shift("Shift"),

    /** The Search, Windows or Command key. Android uses it for its own shortcuts, so prefer [Ctrl]. */
    Meta("Meta"),
}

/** Shorthand for [ModifierKey.Ctrl]. */
public val Ctrl: ModifierKey = ModifierKey.Ctrl

/** Shorthand for [ModifierKey.Alt]. */
public val Alt: ModifierKey = ModifierKey.Alt

/** Shorthand for [ModifierKey.Shift]. */
public val Shift: ModifierKey = ModifierKey.Shift

/** Shorthand for [ModifierKey.Meta]. */
public val Meta: ModifierKey = ModifierKey.Meta

/** One press: a key or a typed character, with the modifiers that are held down. */
@Immutable
public class KeyCombo internal constructor(
    /** The key, or null for a combo made with [typed]. */
    public val key: Key?,
    /** The character, or null for a combo made of a key. */
    public val character: Char?,
    /** The modifiers held down. Empty for a combo made with [typed]. */
    public val modifiers: Set<ModifierKey>,
) {
    /** What to print on the key caps, in the order they are pressed: `["Ctrl", "Shift", "Z"]`. */
    public val labels: List<String>
        get() = ModifierKey.entries.filter { it in modifiers }.map { it.label } +
            (character?.uppercase() ?: keyLabel(requireNotNull(key).nativeKeyCode))

    internal fun matches(event: KeyEvent): Boolean {
        if (character != null) {
            // The character the layout produced already includes Shift, so only Ctrl, Alt and Meta count here.
            return event.unicodeChar.toChar().equals(character, ignoreCase = true) &&
                !event.isCtrlPressed && !event.isMetaPressed
        }
        return event.keyCode == requireNotNull(key).nativeKeyCode &&
            event.isCtrlPressed == (ModifierKey.Ctrl in modifiers) &&
            event.isAltPressed == (ModifierKey.Alt in modifiers) &&
            event.isShiftPressed == (ModifierKey.Shift in modifiers) &&
            event.isMetaPressed == (ModifierKey.Meta in modifiers)
    }

    override fun equals(other: Any?): Boolean =
        other is KeyCombo && key == other.key && character == other.character && modifiers == other.modifiers

    override fun hashCode(): Int = 31 * (31 * (key?.hashCode() ?: 0) + (character?.hashCode() ?: 0)) + modifiers.hashCode()

    override fun toString(): String = labels.joinToString(" + ")
}

/** One or more [KeyCombo]s pressed one after the other, such as G and then I. */
@Immutable
public class KeySequence internal constructor(
    /** The presses, in order. Never empty. */
    public val combos: List<KeyCombo>,
) {
    override fun equals(other: Any?): Boolean = other is KeySequence && combos == other.combos

    override fun hashCode(): Int = combos.hashCode()

    override fun toString(): String = combos.joinToString(" then ")
}

/** The modifiers of a combo that has no key yet. */
@Immutable
public class ModifierKeys internal constructor(internal val keys: Set<ModifierKey>) {
    /** Adds another modifier. */
    public operator fun plus(modifier: ModifierKey): ModifierKeys = ModifierKeys(keys + modifier)

    /** Finishes the combo with [key]. */
    public operator fun plus(key: Key): KeyCombo = KeyCombo(key, null, keys)
}

/** Joins two modifiers: `Ctrl + Shift`. */
public operator fun ModifierKey.plus(other: ModifierKey): ModifierKeys = ModifierKeys(setOf(this, other))

/** A modifier and a key: `Ctrl + Key.S`. */
public operator fun ModifierKey.plus(key: Key): KeyCombo = KeyCombo(key, null, setOf(this))

/** This key on its own as a [KeyCombo]. */
public fun Key.alone(): KeyCombo = KeyCombo(this, null, emptySet())

/**
 * Matches the character that is typed instead of the key that is pressed. Use it for punctuation: `?` is Shift and `/`
 * on a US keyboard and Shift and `*` on a Turkish one, and `typed('?')` works on both.
 */
public fun typed(character: Char): KeyCombo = KeyCombo(null, character, emptySet())

/** This combo as a sequence of one. */
public fun KeyCombo.asSequence(): KeySequence = KeySequence(listOf(this))

/** A press followed by another: `Key.G then Key.I`. */
public infix fun Key.then(next: Key): KeySequence = KeySequence(listOf(alone(), next.alone()))

/** A press followed by another: `(Ctrl + Key.K) then Key.S`. */
public infix fun KeyCombo.then(next: Key): KeySequence = KeySequence(listOf(this, next.alone()))

/** A press followed by another: `(Ctrl + Key.K) then (Ctrl + Key.S)`. */
public infix fun KeyCombo.then(next: KeyCombo): KeySequence = KeySequence(listOf(this, next))

/** Adds one more press to the sequence. */
public infix fun KeySequence.then(next: Key): KeySequence = KeySequence(combos + next.alone())

internal fun keyLabel(keyCode: Int): String = when (keyCode) {
    in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z -> ('A' + (keyCode - KeyEvent.KEYCODE_A)).toString()
    in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> ('0' + (keyCode - KeyEvent.KEYCODE_0)).toString()
    in KeyEvent.KEYCODE_F1..KeyEvent.KEYCODE_F12 -> "F${keyCode - KeyEvent.KEYCODE_F1 + 1}"
    KeyEvent.KEYCODE_DPAD_UP -> "\u2191"
    KeyEvent.KEYCODE_DPAD_DOWN -> "\u2193"
    KeyEvent.KEYCODE_DPAD_LEFT -> "\u2190"
    KeyEvent.KEYCODE_DPAD_RIGHT -> "\u2192"
    KeyEvent.KEYCODE_ENTER -> "Enter"
    KeyEvent.KEYCODE_ESCAPE -> "Esc"
    KeyEvent.KEYCODE_DEL -> "Backspace"
    KeyEvent.KEYCODE_FORWARD_DEL -> "Delete"
    KeyEvent.KEYCODE_TAB -> "Tab"
    KeyEvent.KEYCODE_SPACE -> "Space"
    KeyEvent.KEYCODE_PAGE_UP -> "Page Up"
    KeyEvent.KEYCODE_PAGE_DOWN -> "Page Down"
    KeyEvent.KEYCODE_MOVE_HOME -> "Home"
    KeyEvent.KEYCODE_MOVE_END -> "End"
    KeyEvent.KEYCODE_SLASH -> "/"
    KeyEvent.KEYCODE_BACKSLASH -> "\\"
    KeyEvent.KEYCODE_COMMA -> ","
    KeyEvent.KEYCODE_PERIOD -> "."
    KeyEvent.KEYCODE_SEMICOLON -> ";"
    KeyEvent.KEYCODE_APOSTROPHE -> "'"
    KeyEvent.KEYCODE_LEFT_BRACKET -> "["
    KeyEvent.KEYCODE_RIGHT_BRACKET -> "]"
    KeyEvent.KEYCODE_MINUS -> "-"
    KeyEvent.KEYCODE_EQUALS -> "="
    KeyEvent.KEYCODE_PLUS -> "+"
    KeyEvent.KEYCODE_GRAVE -> "`"
    else -> readableName(KeyEvent.keyCodeToString(keyCode))
}

/** `KEYCODE_MEDIA_PLAY` becomes "Media play". */
internal fun readableName(constant: String): String =
    constant.removePrefix("KEYCODE_").replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }

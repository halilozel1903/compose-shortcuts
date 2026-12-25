package io.github.halilozel1903.shortcuts

import android.content.res.Configuration
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat

/** The state of the nearest [ShortcutHost], for buttons that open the cheat sheet or list shortcuts. */
public val LocalShortcutState: ProvidableCompositionLocal<ShortcutState> = staticCompositionLocalOf {
    error("Shortcuts need a ShortcutHost around them")
}

private val LocalLayer = compositionLocalOf { Layer.Bottom }

/** The view whose window is listened to already, so that nested layers don't handle a key twice. */
private val LocalListeningView = compositionLocalOf<View?> { null }

/**
 * Makes every [Shortcut] inside [content] work, whatever has the focus. Put one around the whole screen.
 *
 * It only sees keys that nothing else used, so typing in a text field never runs a shortcut, and Ctrl and C still
 * copies.
 *
 * @param sheetKeys opens the cheat sheet with every shortcut. Null leaves it to you, through [ShortcutState.isSheetOpen].
 * @param sheet the cheat sheet. Replace it to use your own.
 */
@Composable
public fun ShortcutHost(
    modifier: Modifier = Modifier,
    state: ShortcutState = rememberShortcutState(),
    sheetKeys: KeyCombo? = Ctrl + Key.Slash,
    sheet: @Composable (state: ShortcutState) -> Unit = { ShortcutSheet(it, onDismiss = { it.isSheetOpen = false }) },
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalShortcutState provides state) {
        UnhandledKeys(state) {
            if (sheetKeys != null) {
                CompositionLocalProvider(LocalLayer provides Layer.Always) {
                    RegisterShortcut(null, sheetKeys.asSequence(), null, enabled = true, repeats = false) {
                        state.isSheetOpen = !state.isSheetOpen
                    }
                }
            }
            Box(modifier.keepsFocus()) { content() }
            if (state.isSheetOpen) sheet(state)
        }
    }
}

/**
 * Takes the focus when nothing else has it. On the first key press after a touch, Android gives the focus to the first
 * focusable element, and a text field there would swallow the key.
 */
@Composable
private fun Modifier.keepsFocus(): Modifier {
    var contentFocused by remember { mutableStateOf(false) }
    return onFocusChanged { contentFocused = it.hasFocus && !it.isFocused }
        // Not a stop of its own when moving through the content with Tab.
        .focusProperties { canFocus = !contentFocused }
        .focusTarget()
}

/**
 * A keyboard shortcut that works for as long as this is on screen.
 *
 * When two shortcuts share the same keys, the one that appeared last runs.
 *
 * @param label what it does, for the cheat sheet: "New note".
 * @param keys the keys, such as `Ctrl + Key.N`.
 * @param group the heading in the cheat sheet, such as "Notes".
 * @param repeats whether holding the keys runs it again and again, for moving through a list.
 */
@Composable
public fun Shortcut(
    label: String,
    keys: KeyCombo,
    group: String? = null,
    enabled: Boolean = true,
    repeats: Boolean = false,
    onPress: () -> Unit,
) {
    RegisterShortcut(label, keys.asSequence(), group, enabled, repeats, onPress)
}

/** A shortcut of several presses in a row, such as `Key.G then Key.I`. See the other overload for the parameters. */
@Composable
public fun Shortcut(
    label: String,
    keys: KeySequence,
    group: String? = null,
    enabled: Boolean = true,
    onPress: () -> Unit,
) {
    RegisterShortcut(label, keys, group, enabled, repeats = false, onPress)
}

/**
 * Puts the shortcuts inside [content] above the ones outside. Use it for a dialog, a full screen viewer or anything
 * else that covers the screen.
 *
 * Dialogs and popups have a window of their own, and this listens to its keys too.
 *
 * @param blocking whether the shortcuts of the screen below stop working in the meantime.
 */
@Composable
public fun ShortcutLayer(blocking: Boolean = true, content: @Composable () -> Unit) {
    val state = LocalShortcutState.current
    val parent = LocalLayer.current
    val layer = remember(parent, blocking) { Layer(parent.depth + 1, blocking) }
    DisposableEffect(state, layer) {
        // Blocks the screen below even while the layer has no shortcuts.
        val marker = ShortcutEntry(layer, null, KeySequence(emptyList()), null, enabled = false, repeats = false) {}
        state.add(marker)
        onDispose { state.remove(marker) }
    }
    CompositionLocalProvider(LocalLayer provides layer) {
        UnhandledKeys(state, content)
    }
}

@Composable
private fun RegisterShortcut(
    label: String?,
    keys: KeySequence,
    group: String?,
    enabled: Boolean,
    repeats: Boolean,
    onPress: () -> Unit,
) {
    val state = LocalShortcutState.current
    val layer = LocalLayer.current
    val entry = remember(state, layer) { ShortcutEntry(layer, label, keys, group, enabled, repeats, onPress) }
    SideEffect {
        entry.label = label
        entry.keys = keys
        entry.group = group
        entry.enabled = enabled
        entry.repeats = repeats
        entry.action = onPress
    }
    DisposableEffect(state, entry) {
        state.add(entry)
        onDispose { state.remove(entry) }
    }
}

/** Sends the keys that no view of this window used to [state]. */
@Composable
private fun UnhandledKeys(state: ShortcutState, content: @Composable () -> Unit) {
    val view = LocalView.current
    val listening = LocalListeningView.current === view
    DisposableEffect(view, state, listening) {
        if (listening) return@DisposableEffect onDispose {}
        val listener = ViewCompat.OnUnhandledKeyEventListenerCompat { _, event -> state.onKeyEvent(event) }
        ViewCompat.addOnUnhandledKeyEventListener(view, listener)
        onDispose { ViewCompat.removeOnUnhandledKeyEventListener(view, listener) }
    }
    CompositionLocalProvider(LocalListeningView provides view, content = content)
}

/** Whether a keyboard is attached now. Use it to show key caps only to people who can press them. */
@Composable
public fun isKeyboardAttached(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.keyboard == Configuration.KEYBOARD_QWERTY &&
        configuration.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES
}

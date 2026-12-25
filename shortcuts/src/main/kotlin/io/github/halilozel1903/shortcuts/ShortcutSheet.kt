package io.github.halilozel1903.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** The texts of [ShortcutSheet]. Pass your own to translate them. */
public class ShortcutSheetTexts(
    public val title: String = "Keyboard shortcuts",
    public val search: String = "Search shortcuts",
    /** The heading for shortcuts without a group. */
    public val general: String = "General",
    public val nothingFound: String = "No shortcut matches",
    /** The word between two presses of a sequence. */
    public val then: String = "then",
)

/**
 * A dialog with every shortcut that works on the screen below, grouped and searchable. Choosing one runs it, and Enter
 * runs the first match, so it doubles as a command palette. [ShortcutHost] opens it with Ctrl and `/`.
 *
 * @param focusSearch whether the search field takes the focus at once. By default only when a keyboard is attached, because
 * the software keyboard would cover the list.
 */
@Composable
public fun ShortcutSheet(
    state: ShortcutState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    texts: ShortcutSheetTexts = remember { ShortcutSheetTexts() },
    focusSearch: Boolean = isKeyboardAttached(),
) {
    // Taken once: the sheet's own layer hides the shortcuts below from the state while it is open.
    val all = remember { state.shortcuts }
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(all, query, texts) { search(all, query, texts.general) }
    val first = found.firstOrNull()?.second?.firstOrNull { it.enabled }.takeIf { query.isNotBlank() }
    fun choose(shortcut: ShortcutInfo) {
        onDismiss()
        shortcut.run()
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ShortcutLayer {
            Surface(
                modifier.padding(24.dp).widthIn(max = 920.dp).fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(top = 24.dp)) {
                    Text(
                        texts.title,
                        Modifier.padding(horizontal = 24.dp).semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    val focus = remember { FocusRequester() }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp).fillMaxWidth().focusRequester(focus),
                        placeholder = { Text(texts.search) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { first?.let(::choose) }),
                    )
                    if (focusSearch) LaunchedEffect(Unit) { focus.requestFocus() }
                    if (found.isEmpty()) {
                        Text(
                            texts.nothingFound,
                            Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyVerticalStaggeredGrid(
                            StaggeredGridCells.Adaptive(320.dp),
                            Modifier.heightIn(max = 560.dp),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalItemSpacing = 16.dp,
                        ) {
                            items(found, key = { it.first }) { (group, shortcuts) ->
                                Group(group, shortcuts, first, texts.then, ::choose)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Group(title: String, shortcuts: List<ShortcutInfo>, first: ShortcutInfo?, then: String, onChoose: (ShortcutInfo) -> Unit) {
    Column {
        Text(
            title,
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp).semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        shortcuts.forEach { shortcut ->
            Surface(
                Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = shortcut.enabled) { onChoose(shortcut) },
                color = if (shortcut === first) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        shortcut.label,
                        Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (shortcut.enabled) 1f else 0.38f),
                    )
                    KeyCaps(shortcut.keys, then = then)
                }
            }
        }
    }
}

/** The keys of a shortcut drawn as key caps, for menus, buttons and tooltips. */
@Composable
public fun KeyCaps(keys: KeySequence, modifier: Modifier = Modifier, then: String = "then") {
    val description = keys.combos.joinToString(" $then ") { it.labels.joinToString(" ") }
    Row(
        modifier.clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        keys.combos.forEachIndexed { index, combo ->
            if (index > 0) {
                Text(
                    then,
                    Modifier.padding(horizontal = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            combo.labels.forEach { KeyCap(it) }
        }
    }
}

/** [KeyCaps] for a single combo. */
@Composable
public fun KeyCaps(keys: KeyCombo, modifier: Modifier = Modifier) {
    KeyCaps(remember(keys) { keys.asSequence() }, modifier)
}

@Composable
private fun KeyCap(label: String) {
    // Two layers: the lower one shows as the edge of the key.
    Surface(shape = RoundedCornerShape(7.dp), color = MaterialTheme.colorScheme.outlineVariant) {
        Surface(
            Modifier.padding(bottom = 2.dp),
            shape = RoundedCornerShape(7.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(Modifier.height(24.dp).defaultMinSize(minWidth = 26.dp).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
        }
    }
}

/** Groups the shortcuts, keeping the order they were added in, and filters them by label, group or keys. */
internal fun search(all: List<ShortcutInfo>, query: String, general: String): List<Pair<String, List<ShortcutInfo>>> {
    val words = query.trim().split(' ').filter { it.isNotEmpty() }
    return all.filter { shortcut ->
        val text = "${shortcut.label} ${shortcut.group ?: general} ${shortcut.keys}"
        words.all { text.contains(it, ignoreCase = true) }
    }.groupBy { it.group ?: general }.toList()
}

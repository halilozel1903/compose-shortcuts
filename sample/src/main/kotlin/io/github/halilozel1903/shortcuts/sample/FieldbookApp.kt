package io.github.halilozel1903.shortcuts.sample

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.halilozel1903.shortcuts.Ctrl
import io.github.halilozel1903.shortcuts.KeyCaps
import io.github.halilozel1903.shortcuts.KeySequence
import io.github.halilozel1903.shortcuts.Shift
import io.github.halilozel1903.shortcuts.Shortcut
import io.github.halilozel1903.shortcuts.ShortcutHost
import io.github.halilozel1903.shortcuts.ShortcutState
import io.github.halilozel1903.shortcuts.alone
import io.github.halilozel1903.shortcuts.asSequence
import io.github.halilozel1903.shortcuts.isKeyboardAttached
import io.github.halilozel1903.shortcuts.plus
import io.github.halilozel1903.shortcuts.then
import io.github.halilozel1903.shortcuts.typed
import kotlinx.coroutines.flow.drop

@Composable
fun FieldbookApp(notebook: Notebook, shortcuts: ShortcutState, dark: Boolean, onDarkChange: (Boolean) -> Unit) {
    FieldbookTheme(dark) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ShortcutHost(state = shortcuts) {
                BoxWithConstraints(Modifier.safeDrawingPadding()) {
                    Fieldbook(notebook, shortcuts, twoPane = maxWidth >= 720.dp, wide = maxWidth >= 1_000.dp, dark, onDarkChange)
                    PendingKeys(shortcuts, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
    }
}

@Composable
private fun Fieldbook(
    notebook: Notebook,
    shortcuts: ShortcutState,
    twoPane: Boolean,
    wide: Boolean,
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val search = remember { FocusRequester() }
    val title = remember { FocusRequester() }
    var sidebar by rememberSaveable { mutableStateOf(true) }
    var typing by remember { mutableStateOf(false) }
    var textSize by rememberSaveable { mutableFloatStateOf(18f) }
    // On a phone the list and the note are two screens.
    var noteOpen by rememberSaveable { mutableStateOf(false) }
    var focusTitle by remember { mutableStateOf(false) }

    fun new() {
        notebook.add()
        noteOpen = true
        focusTitle = true
    }
    LaunchedEffect(focusTitle) {
        if (focusTitle) title.requestFocus()
        focusTitle = false
    }

    val hasNote = notebook.selected != null
    Shortcut("New note", Ctrl + Key.N, group = "Notes") { new() }
    Shortcut("Duplicate note", Ctrl + Key.D, group = "Notes", enabled = hasNote) { notebook.duplicate() }
    Shortcut("Pin or unpin", Ctrl + Shift + Key.P, group = "Notes", enabled = hasNote) { notebook.togglePin() }
    Shortcut("Archive or restore", Ctrl + Key.E, group = "Notes", enabled = hasNote) { notebook.toggleArchive() }

    Shortcut("Next note", Key.J.alone(), group = "Move around", repeats = true) { notebook.move(1) }
    Shortcut("Previous note", Key.K.alone(), group = "Move around", repeats = true) { notebook.move(-1) }
    Shortcut("Search notes", Ctrl + Key.F, group = "Move around") {
        noteOpen = false
        search.requestFocus()
    }
    Shortcut("Stop typing", Key.Escape.alone(), group = "Move around", enabled = typing) { focusManager.clearFocus() }

    Shortcut("Go to all notes", GoToAll, group = "Go to") { notebook.show(Section.All) }
    Shortcut("Go to pinned", GoToPinned, group = "Go to") { notebook.show(Section.Pinned) }
    Shortcut("Go to archive", GoToArchive, group = "Go to") { notebook.show(Section.Archive) }

    if (wide) Shortcut("Show or hide the sidebar", Ctrl + Key.Backslash, group = "View") { sidebar = !sidebar }
    Shortcut("Dark or light", Ctrl + Shift + Key.L, group = "View") { onDarkChange(!dark) }
    Shortcut("Larger text", Ctrl + Key.Equals, group = "View", enabled = textSize < 28) { textSize += 2 }
    Shortcut("Smaller text", Ctrl + Key.Minus, group = "View", enabled = textSize > 14) { textSize -= 2 }
    Shortcut("Show this list", typed('?'), group = "View") { shortcuts.isSheetOpen = true }

    Row(Modifier.fillMaxSize().onFocusChanged { if (!it.hasFocus) typing = false }) {
        AnimatedVisibility(wide && sidebar, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
            Sidebar(notebook, onNew = ::new, onShortcuts = { shortcuts.isSheetOpen = true })
        }
        if (twoPane || !noteOpen) {
            NoteList(
                notebook,
                chips = !(wide && sidebar),
                showSelection = twoPane,
                search = search,
                onNew = ::new,
                onOpen = {
                    notebook.selectedId = it.id
                    noteOpen = true
                },
                onTyping = { typing = it },
                modifier = if (twoPane) Modifier.width(340.dp) else Modifier.fillMaxWidth(),
            )
        }
        if (twoPane || noteOpen) {
            BackHandler(enabled = !twoPane) { noteOpen = false }
            Editor(
                notebook,
                textSize = textSize,
                title = title,
                onBack = if (twoPane) null else ({ noteOpen = false }),
                onTyping = { typing = it },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val GoToAll = Key.G then Key.A
private val GoToPinned = Key.G then Key.P
private val GoToArchive = Key.G then Key.R

@Composable
private fun Sidebar(notebook: Notebook, onNew: () -> Unit, onShortcuts: () -> Unit) {
    Column(Modifier.width(264.dp).fillMaxHeight().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Fieldbook",
            Modifier.padding(start = 12.dp, top = 8.dp, bottom = 20.dp),
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = FontFamily.Serif,
        )
        Button(onNew, Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp, 12.dp)) {
            Icon(Icons.Add, null, Modifier.size(20.dp))
            Text("New note", Modifier.padding(start = 8.dp).weight(1f))
            KeyHint((Ctrl + Key.N).asSequence())
        }
        Spacer(Modifier.padding(6.dp))
        SectionRow(notebook, Section.All, Icons.Notes, GoToAll)
        SectionRow(notebook, Section.Pinned, Icons.Pin, GoToPinned)
        SectionRow(notebook, Section.Archive, Icons.Archive, GoToArchive)
        Spacer(Modifier.weight(1f))
        TextButton(onShortcuts) {
            Icon(Icons.Keyboard, null)
            Text("Shortcuts", Modifier.padding(horizontal = 8.dp))
            KeyHint((Ctrl + Key.Slash).asSequence())
        }
    }
}

@Composable
private fun SectionRow(notebook: Notebook, section: Section, icon: ImageVector, keys: KeySequence) {
    val selected = notebook.section == section
    Surface(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable { notebook.show(section) },
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(20.dp))
            Text(section.title, Modifier.weight(1f), fontWeight = if (selected) FontWeight.SemiBold else null, maxLines = 1)
            KeyHint(keys)
        }
    }
}

@Composable
private fun NoteList(
    notebook: Notebook,
    chips: Boolean,
    showSelection: Boolean,
    search: FocusRequester,
    onNew: () -> Unit,
    onOpen: (Note) -> Unit,
    onTyping: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val notes = notebook.visible
    val listState = rememberLazyListState()
    LaunchedEffect(notebook.selectedId) {
        val index = notes.indexOfFirst { it.id == notebook.selectedId }
        val shown = listState.layoutInfo.visibleItemsInfo
        if (index >= 0 && shown.isNotEmpty() && (index <= shown.first().index || index >= shown.last().index)) {
            listState.animateScrollToItem(index)
        }
    }
    Column(modifier.fillMaxHeight().padding(top = 16.dp)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                notebook.query,
                { notebook.query = it },
                Modifier.weight(1f).focusRequester(search).onFocusChanged { onTyping(it.isFocused) },
                placeholder = { Text("Search notes") },
                trailingIcon = { KeyHint((Ctrl + Key.F).asSequence(), Modifier.padding(end = 12.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )
            if (chips) {
                IconButton(onNew) { Icon(Icons.Add, "New note") }
            }
        }
        if (chips) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Section.entries.forEach { section ->
                    FilterChip(notebook.section == section, { notebook.show(section) }, { Text(section.title) })
                }
            }
        } else {
            Text(
                "${notebook.section.title}, ${notes.size}",
                Modifier.padding(start = 24.dp, top = 16.dp, bottom = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(state = listState, contentPadding = PaddingValues(horizontal = 8.dp)) {
            items(notes, key = { it.id }) { note ->
                NoteRow(note, selected = showSelection && note.id == notebook.selectedId, onClick = { onOpen(note) })
            }
        }
    }
}

@Composable
private fun NoteRow(note: Note, selected: Boolean, onClick: () -> Unit) {
    Surface(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    note.title.ifBlank { "Untitled" },
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (note.pinned) Icon(Icons.Pin, "Pinned", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Text(
                note.body.replace('\n', ' ').ifBlank { "Empty note" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Editor(
    notebook: Notebook,
    textSize: Float,
    title: FocusRequester,
    onBack: (() -> Unit)?,
    onTyping: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize().padding(8.dp), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
        val note = notebook.selected
        if (note == null) {
            Box(contentAlignment = Alignment.Center) { Text("No note selected", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            return@Surface
        }
        Column {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) IconButton(onBack) { Icon(Icons.Back, "Back") }
                Text(
                    listOf(note.place, note.day).filter { it.isNotEmpty() }.joinToString(", "),
                    Modifier.weight(1f).padding(start = 24.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(notebook::togglePin) {
                    Icon(Icons.Pin, if (note.pinned) "Unpin" else "Pin", tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(notebook::duplicate) { Icon(Icons.Copy, "Duplicate") }
                IconButton(notebook::toggleArchive) { Icon(Icons.Archive, if (note.archived) "Restore" else "Archive") }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val ink = MaterialTheme.colorScheme.onSurface
                Field(
                    note.id,
                    note.title,
                    "Title",
                    TextStyle(ink, 32.sp, FontWeight.Medium, fontFamily = FontFamily.Serif, lineHeight = 40.sp),
                    Modifier.focusRequester(title).onFocusChanged { onTyping(it.isFocused) },
                ) { text -> notebook.edit(note.id) { it.copy(title = text) } }
                Field(
                    note.id,
                    note.body,
                    "What did you see?",
                    TextStyle(ink, textSize.sp, lineHeight = (textSize * 1.6f).sp),
                    Modifier.onFocusChanged { onTyping(it.isFocused) },
                ) { text -> notebook.edit(note.id) { it.copy(body = text) } }
            }
        }
    }
}

@Composable
private fun Field(noteId: Int, value: String, hint: String, style: TextStyle, modifier: Modifier, onChange: (String) -> Unit) {
    val state = remember(noteId) { TextFieldState(value) }
    LaunchedEffect(state) { snapshotFlow { state.text.toString() }.drop(1).collect { onChange(it) } }
    BasicTextField(
        state,
        modifier.widthIn(max = 640.dp).fillMaxWidth(),
        textStyle = style,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorator = { field ->
            if (state.text.isEmpty()) Text(hint, style = style.copy(color = MaterialTheme.colorScheme.outline))
            field()
        },
    )
}

/** The keys of a button, for people who have a keyboard. */
@Composable
private fun KeyHint(keys: KeySequence, modifier: Modifier = Modifier) {
    if (isKeyboardAttached()) KeyCaps(keys, modifier)
}

/** Shows the first key of a sequence until the second one follows. */
@Composable
private fun PendingKeys(shortcuts: ShortcutState, modifier: Modifier = Modifier) {
    AnimatedVisibility(shortcuts.pending.isNotEmpty(), modifier.padding(24.dp), enter = fadeIn(), exit = fadeOut()) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface) {
            Row(
                Modifier.padding(16.dp, 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                shortcuts.pending.forEach { KeyCaps(it) }
                Text("then A, P or R")
            }
        }
    }
}

<p align="center">
  <img src="docs/banner.svg" alt="A keyboard with the Ctrl, S, G and A keys highlighted" width="100%">
</p>

<p align="center">
  <a href="https://github.com/halilozel1903/compose-shortcuts/actions/workflows/ci.yml"><img src="https://github.com/halilozel1903/compose-shortcuts/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://jitpack.io/#halilozel1903/compose-shortcuts"><img src="https://jitpack.io/v/halilozel1903/compose-shortcuts.svg" alt="JitPack"></a>
  <img src="https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.5">
  <img src="https://img.shields.io/badge/minSdk-24-3DDC84?logo=android&logoColor=white" alt="minSdk 24">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.12-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT License"></a>
</p>

**compose-shortcuts** gives a Compose app keyboard shortcuts for tablets with a keyboard, desktop windows and ChromeOS. Declare a shortcut next to the thing it does. It works for as long as that part of the screen is there, whatever has the focus, and it shows up in a searchable cheat sheet.

```kotlin
ShortcutHost {
    Shortcut("New note", Ctrl + Key.N, group = "Notes") { notebook.add() }
    Shortcut("Go to pinned", Key.G then Key.P, group = "Go to") { notebook.show(Pinned) }

    NotesScreen(notebook)
}
```

## Screenshots

CI captures these from the sample app on a Pixel Tablet emulator, and gets to each one with real key presses. The notes are made up for the sample.

| Pinned notes, opened with G and then P |
| :---: |
| <img src="docs/screenshots/tablet-notes.png" alt="A notes app with key caps next to its buttons" width="820"> |

| The cheat sheet, opened with Ctrl and / | Searching it. Enter runs the first match |
| :---: | :---: |
| <img src="docs/screenshots/tablet-sheet.png" alt="A dialog listing every shortcut in groups, with key caps" width="400"> | <img src="docs/screenshots/tablet-search.png" alt="The same dialog in dark mode, filtered by the word go" width="400"> |

## Features

- **Lives in the composition.** A shortcut appears and disappears with the composable that declares it. No central key handler and nothing to unregister.
- **No focus needed.** Keys work right after a touch, when nothing on the screen has the focus.
- **Polite to text fields.** A shortcut only gets keys that nothing else used, so typing J in a note types a J, and Ctrl and C still copies.
- **Sequences.** `Key.G then Key.P`, or `(Ctrl + Key.K) then (Ctrl + Key.S)`.
- **Any keyboard layout.** `typed('?')` matches the character, wherever the layout puts it.
- **Cheat sheet and command palette.** Groups, search, and a click or Enter runs the shortcut.
- **Layers.** A dialog or a full screen viewer can hold back the shortcuts of the screen below it.
- **Key caps.** `KeyCaps(Ctrl + Key.N)` for buttons, menus and tooltips.
- **Android's own list.** Feed the same shortcuts to the system dialog that opens with Meta and `/`.

## Installation

Add JitPack to `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Then add the dependency:

```kotlin
dependencies {
    implementation("com.github.halilozel1903.compose-shortcuts:compose-shortcuts:1.0.0")
}
```

It needs `compileSdk` 37.2 or newer, like the Compose version it is built with.

## Usage

**One host around the screen**

```kotlin
setContent {
    AppTheme {
        ShortcutHost { App() }
    }
}
```

Anything inside can declare shortcuts.

**Disable and repeat**

```kotlin
Shortcut("Delete", Key.Delete.alone(), enabled = selection.isNotEmpty()) { delete(selection) }
Shortcut("Next note", Key.J.alone(), repeats = true) { list.next() }   // keeps going while J is held
```

A disabled shortcut stays in the cheat sheet, greyed out, and its keys go to the next shortcut that has them.

**A dialog with its own shortcuts**

```kotlin
Dialog(onDismissRequest = ::close) {
    ShortcutLayer {
        Shortcut("Zoom in", Ctrl + Key.Equals) { zoom *= 1.25f }
        PhotoViewer(photo, zoom)
    }
}
```

`ShortcutLayer(blocking = false)` keeps the shortcuts of the screen below as well.

**Show the keys on a button**

```kotlin
Button(onClick = ::addNote) {
    Text("New note")
    if (isKeyboardAttached()) KeyCaps(Ctrl + Key.N)
}
```

**Open the cheat sheet yourself**

```kotlin
val shortcuts = LocalShortcutState.current

IconButton(onClick = { shortcuts.isSheetOpen = true }) { Icon(Keyboard, "Keyboard shortcuts") }
```

Ctrl and `/` opens it by default. Pass other `sheetKeys`, or `null` for none, and replace `sheet` to translate it or draw your own:

```kotlin
ShortcutHost(sheet = { ShortcutSheet(it, onDismiss = { it.isSheetOpen = false }, texts = myTexts) }) { App() }
```

**Android's own shortcut list**

```kotlin
class MainActivity : ComponentActivity() {
    private val shortcuts = ShortcutState()   // pass it to ShortcutHost(state = shortcuts)

    override fun onProvideKeyboardShortcuts(data: MutableList<KeyboardShortcutGroup>, menu: Menu?, deviceId: Int) {
        data += shortcuts.systemGroups(defaultLabel = getString(R.string.app_name))
    }
}
```

## Good to know

- When two shortcuts share the same keys, the one that appeared last runs.
- Don't give a shortcut the first key of a sequence. With both `Key.G.alone()` and `Key.G then Key.P`, G runs at once and the sequence never starts.
- The second key of a sequence has to follow within a second and a half. `ShortcutState.pending` holds the first one in the meantime, for a hint on the screen.
- Android keeps most shortcuts with the Meta key for itself.

## API

| API | What it does |
| --- | --- |
| `ShortcutHost(modifier, state, sheetKeys, sheet) { }` | Makes the shortcuts inside work and shows the cheat sheet |
| `Shortcut(label, keys, group, enabled, repeats) { }` | A shortcut, for as long as it is composed |
| `ShortcutLayer(blocking) { }` | Shortcuts above those of the screen below |
| `Ctrl + Shift + Key.Z`, `Key.J.alone()`, `typed('?')`, `Key.G then Key.P` | The keys |
| `ShortcutState` | `shortcuts`, `pending`, `isSheetOpen`, `onKeyEvent(event)`, `systemGroups(label)` |
| `ShortcutSheet(state, onDismiss, modifier, texts, focusSearch)` | The cheat sheet |
| `KeyCaps(keys)`, `isKeyboardAttached()` | Key caps, and whether they are of any use |

## Sample app

`./gradlew :sample:installDebug` installs Fieldbook, a small notes app that can be used without touching the screen. On an emulator, turn on "Enable keyboard input" in the device settings first.

## License

MIT, see [LICENSE](LICENSE).

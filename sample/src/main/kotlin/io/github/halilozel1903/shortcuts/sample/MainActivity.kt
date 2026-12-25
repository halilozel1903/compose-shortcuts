package io.github.halilozel1903.shortcuts.sample

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.KeyboardShortcutGroup
import android.view.Menu
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.halilozel1903.shortcuts.ShortcutState
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val shortcuts = ShortcutState()
    private val notebook = Notebook()
    private var dark by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dark = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        setContent {
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            FieldbookApp(notebook, shortcuts, dark, onDarkChange = { dark = it })
            // scripts/screenshots.sh waits for this line and then presses real keys.
            LaunchedEffect(Unit) {
                delay(1_500)
                Log.i("SampleScene", "SCENE_READY notes")
            }
        }
    }

    /** Adds the shortcuts to the list that Android shows for Meta and `/`. */
    override fun onProvideKeyboardShortcuts(data: MutableList<KeyboardShortcutGroup>, menu: Menu?, deviceId: Int) {
        data += shortcuts.systemGroups(defaultLabel = getString(R.string.app_name))
    }
}

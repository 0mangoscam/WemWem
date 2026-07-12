package com.mangoscam.wemwem

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.mangoscam.wemwem.model.ArtMode
import com.mangoscam.wemwem.ui.WemWemScreen

class MainActivity : ComponentActivity() {
    private var mode by mutableStateOf(ArtMode.TEMPORAL_SLICE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            WemWemScreen(
                lifecycleOwner = this@MainActivity,
                mode = mode,
                onModeChanged = { mode = it }
            )
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                mode = mode.next()
                true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                mode = mode.previous()
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }
}

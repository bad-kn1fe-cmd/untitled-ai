package com.example.desktop

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.desktop.data.DesktopDatabase
import com.example.desktop.data.DesktopPreferences
import com.example.desktop.ui.DesktopApp
import com.example.desktop.vm.DesktopAppState
import com.example.desktop.vm.DesktopSection
import androidx.compose.ui.Alignment

fun main() = application {
    val prefs = remember { DesktopPreferences() }
    val db = remember { DesktopDatabase.create() }
    val scope = rememberCoroutineScope()
    val appState = remember { DesktopAppState(db, prefs, scope) }

    val initialSettings = remember { prefs.current }
    val windowState = rememberWindowState(
        size = DpSize(initialSettings.windowWidthDp.dp, initialSettings.windowHeightDp.dp),
        position = WindowPosition.Aligned(Alignment.Center)
    )

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                prefs.update {
                    it.copy(
                        windowWidthDp = windowState.size.width.value.toInt().coerceIn(800, 3840),
                        windowHeightDp = windowState.size.height.value.toInt().coerceIn(560, 2160)
                    )
                }
            }
            runCatching { db.close() }
        }
    }

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Untitled AI — Desktop (Linux & Windows)",
        onPreviewKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown && (event.isCtrlPressed || event.isMetaPressed)) {
                when (event.key) {
                    Key.Comma -> {
                        appState.selectSection(DesktopSection.SETTINGS)
                        true
                    }
                    Key.N -> {
                        val charId = appState.activeCharacter.value?.id
                            ?: appState.characters.value.firstOrNull()?.id
                        if (charId != null) {
                            appState.createNewChat(charId)
                            true
                        } else false
                    }
                    Key.D -> {
                        appState.selectSection(DesktopSection.DEBUG)
                        true
                    }
                    else -> false
                }
            } else {
                false
            }
        }
    ) {
        window.minimumSize = java.awt.Dimension(860, 560)
        DesktopApp(appState)
    }
}

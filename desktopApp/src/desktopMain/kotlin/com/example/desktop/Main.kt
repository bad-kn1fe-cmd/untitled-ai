package com.example.desktop

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.desktop.resources.Res
import com.example.desktop.resources.untitled_logo_default
import com.example.desktop.ui.UntitledDesktopApp
import org.jetbrains.compose.resources.painterResource
import java.awt.Dimension

fun main() {
    val controller = DesktopAppController()

    application {
        val initial = controller.prefs.current
        val windowState = rememberWindowState(
            size = DpSize(initial.windowWidth.dp, initial.windowHeight.dp)
        )

        Window(
            onCloseRequest = {
                controller.prefs.update {
                    it.copy(
                        windowWidth = windowState.size.width.value.toInt().coerceIn(800, 3840),
                        windowHeight = windowState.size.height.value.toInt().coerceIn(600, 2160)
                    )
                }
                controller.db.close()
                exitApplication()
            },
            title = "Untitled AI — Desktop",
            state = windowState,
            icon = painterResource(Res.drawable.untitled_logo_default)
        ) {
            window.minimumSize = Dimension(960, 620)
            UntitledDesktopApp(controller)
        }
    }
}

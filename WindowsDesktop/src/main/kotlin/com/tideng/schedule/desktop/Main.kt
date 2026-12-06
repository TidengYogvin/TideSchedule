package com.tideng.schedule.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "潮汐 TideSchedule",
        icon = painterResource("app-icon.png"),
        state = rememberWindowState(
            size = DpSize(1240.dp, 820.dp),
            position = WindowPosition(Alignment.Center)
        )
    ) {
        LaunchedEffect(Unit) {
            // AWT 的窗口尺寸是逻辑像素，150% 缩放由 JVM 自己处理
            window.minimumSize = Dimension(1024, 680)
        }
        TideDesktopApp()
    }
}

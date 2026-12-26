package com.java.myapplication.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.java.myapplication.data.webdav.WebDavManager
import com.java.myapplication.ui.calendar.CalendarScreen
import com.java.myapplication.ui.settings.SettingsScreen
import com.java.myapplication.ui.stats.StatsScreen
import com.java.myapplication.ui.today.TodayScreen

private enum class Destination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("今天", Icons.Filled.Today, Icons.Outlined.Today),
    CALENDAR("日历", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    STATS("统计", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    SETTINGS("设置", Icons.Filled.Settings, Icons.Outlined.Settings)
}

/**
 * 自适应导航：手机用底部 NavigationBar，平板/横屏大窗用侧边 NavigationRail
 * （Material 3 adaptive 规范）。不再依赖 Navigation Compose 的字符串路由，
 * 四个顶层页面用状态切换并保留各自滚动位置（rememberSaveable 选中项）。
 */
@Composable
fun HappyRoot(viewModel: MainViewModel = viewModel()) {
    var destination by rememberSaveable { mutableStateOf(Destination.TODAY) }
    val message by viewModel.message.collectAsState()
    val pendingRestore by viewModel.pendingRestore.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        Destination.entries.forEach { item ->
                            val selected = destination == item
                            NavigationBarItem(
                                selected = selected,
                                onClick = { destination = item },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (useRail) {
                    NavigationRail {
                        Destination.entries.forEach { item ->
                            val selected = destination == item
                            NavigationRailItem(
                                selected = selected,
                                onClick = { destination = item },
                                icon = {
                                    Icon(
                                        if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
                AnimatedContent(
                    targetState = destination,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "destination",
                    modifier = Modifier.weight(1f)
                ) { current ->
                    when (current) {
                        Destination.TODAY -> TodayScreen(viewModel)
                        Destination.CALENDAR -> CalendarScreen(viewModel)
                        Destination.STATS -> StatsScreen(viewModel)
                        Destination.SETTINGS -> SettingsScreen(viewModel)
                    }
                }
            }
        }
    }

    pendingRestore?.let { backup ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelRestore() },
            title = { Text("确认恢复这份备份？") },
            text = {
                Text(
                    WebDavManager.describe(backup) +
                        "\n\n恢复将替换当前全部数据。当前数据会先自动保存为内部快照，误操作可找回。"
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmRestore() }) { Text("确认恢复") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelRestore() }) { Text("取消") }
            }
        )
    }
}

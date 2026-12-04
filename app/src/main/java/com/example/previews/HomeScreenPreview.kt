package com.example.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.screens.home.HomeDashboardUiState
import com.example.screens.home.HomeScreen
import com.example.theme.MydailyTheme

@Preview(showBackground = true, name = "Home Screen - Light")
@Composable
fun HomeScreenLightPreview() {
    MydailyTheme(darkTheme = false) {
        HomeScreen(
            uiState = HomeDashboardUiState(),
            onToggleHabit = {},
            onToggleBlockerMaster = {},
            onOpenCustomize = {},
            onDismissCustomize = {},
            onToggleWidgetVisibility = {},
            onMoveWidgetUp = {},
            onMoveWidgetDown = {},
            onResetWidgetDefaults = {},
            onWidgetNavigate = {},
            onQuickFocusClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Home Screen - Dark")
@Composable
fun HomeScreenDarkPreview() {
    MydailyTheme(darkTheme = true) {
        HomeScreen(
            uiState = HomeDashboardUiState(),
            onToggleHabit = {},
            onToggleBlockerMaster = {},
            onOpenCustomize = {},
            onDismissCustomize = {},
            onToggleWidgetVisibility = {},
            onMoveWidgetUp = {},
            onMoveWidgetDown = {},
            onResetWidgetDefaults = {},
            onWidgetNavigate = {},
            onQuickFocusClick = {}
        )
    }
}

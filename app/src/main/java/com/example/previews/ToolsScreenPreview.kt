package com.example.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.screens.tools.ToolsScreen
import com.example.screens.tools.sampleToolCards
import com.example.theme.MydailyTheme

@Preview(showBackground = true, name = "Tools Screen - Light")
@Composable
fun ToolsScreenLightPreview() {
    MydailyTheme(darkTheme = false) {
        ToolsScreen(
            toolCards = sampleToolCards(),
            onToolClick = {},
            onOpenPinSheet = {}
        )
    }
}

@Preview(showBackground = true, name = "Tools Screen - Dark")
@Composable
fun ToolsScreenDarkPreview() {
    MydailyTheme(darkTheme = true) {
        ToolsScreen(
            toolCards = sampleToolCards(),
            onToolClick = {},
            onOpenPinSheet = {}
        )
    }
}

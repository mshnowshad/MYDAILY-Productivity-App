package com.example.screens.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.components.ScreenHeader
import com.example.components.SectionHeader
import com.example.core.currency.AppCurrency
import com.example.core.data.export.DataExportManager
import com.example.core.data.validation.BackupFileFormat
import com.example.core.data.validation.BackupToolId
import com.example.core.data.validation.ImportConflictStrategy
import com.example.core.data.validation.ImportIssueReason
import com.example.core.localization.AppLanguage
import com.example.screens.settings.components.CurrencyPickerSheet
import com.example.screens.settings.components.DataExportSheet
import com.example.screens.settings.components.DataImportSheet
import com.example.screens.settings.components.ExportFileFormat
import com.example.screens.settings.components.ExportScopeOption
import com.example.screens.settings.components.LanguageSelectorBlock
import com.example.screens.settings.components.SettingsActionRow
import com.example.screens.settings.components.SettingsCardDivider
import com.example.screens.settings.components.SettingsGroupCard
import com.example.screens.settings.components.SettingsInfoRow
import com.example.screens.settings.components.ThemeSelectorBlock
import com.example.screens.tools.MydailyToolId
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    selectedLanguage: AppLanguage,
    pinnedTools: List<MydailyToolId>,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenCustomizeDashboard: () -> Unit,
    onOpenPinTools: () -> Unit,
    onSettingItemClick: (String) -> Unit,
    selectedCurrency: AppCurrency = AppCurrency.BDT,
    onSelectCurrency: (AppCurrency) -> Unit = {},
    dataManagementState: DataManagementUiState = DataManagementUiState(),
    onPrepareExport: (BackupFileFormat, Boolean, BackupToolId) -> Unit = { _, _, _ -> },
    onExportUriSelected: (Uri) -> Unit = {},
    onImportUriSelected: (Uri) -> Unit = {},
    onSelectConflictStrategy: (ImportConflictStrategy) -> Unit = {},
    onConfirmImport: () -> Unit = {},
    onCancelOverwrite: () -> Unit = {},
    onClearImportPreview: () -> Unit = {},
    onConsumeDataFeedback: () -> Unit = {},
    onShowDataFeedback: (String) -> Unit = onSettingItemClick,
    resolveImportIssueLabel: (ImportIssueReason) -> String = { it.name },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    var isExportSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isImportSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isCurrencySheetOpen by rememberSaveable { mutableStateOf(false) }

    val exportJsonLauncher = if (!isInspection) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null) {
                onExportUriSelected(uri)
            }
        }
    } else {
        null
    }

    val exportCsvLauncher = if (!isInspection) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("text/csv")
        ) { uri ->
            if (uri != null) {
                onExportUriSelected(uri)
            }
        }
    } else {
        null
    }

    val importFileLauncher = if (!isInspection) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                onImportUriSelected(uri)
            }
        }
    } else {
        null
    }

    LaunchedEffect(dataManagementState.feedbackMessage) {
        val message = dataManagementState.feedbackMessage ?: return@LaunchedEffect
        isImportSheetOpen = false
        onShowDataFeedback(message)
        onConsumeDataFeedback()
    }

    val pinnedSummary = if (pinnedTools.isEmpty()) {
        stringResource(R.string.settings_pinned_tools_none)
    } else {
        val names = pinnedTools.joinToString(", ") { context.getString(it.shortTitleRes) }
        stringResource(R.string.settings_pinned_tools_format, pinnedTools.size, names)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val horizontalMargin = if (maxWidth >= MydailyDimensions.widePhoneThreshold) {
            MydailySpacing.xl
        } else {
            MydailySpacing.lg
        }

        Column(
            modifier = Modifier
                .widthIn(max = MydailyDimensions.maxContentWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalMargin, vertical = MydailySpacing.lg)
        ) {
            ScreenHeader(
                title = stringResource(R.string.settings_screen_title)
            )

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            // 1. Settings -> Language
            SectionHeader(title = stringResource(R.string.settings_section_language))
            SettingsGroupCard {
                LanguageSelectorBlock(
                    selectedLanguage = selectedLanguage,
                    onSelectLanguage = onSelectLanguage
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            // 2. Settings -> Appearance
            SectionHeader(title = stringResource(R.string.settings_section_appearance))
            SettingsGroupCard {
                ThemeSelectorBlock(
                    selectedMode = themeMode,
                    onSelectMode = onSelectThemeMode
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            // 3. Settings -> Data Management (Centralized Export & Import)
            SectionHeader(title = stringResource(R.string.settings_section_data_management))
            SettingsGroupCard {
                SettingsActionRow(
                    icon = Icons.Outlined.Upload,
                    title = stringResource(R.string.settings_export_data_title),
                    subtitle = stringResource(R.string.settings_export_data_subtitle),
                    onClick = { isExportSheetOpen = true },
                    testTag = "settings_export_data_row"
                )
                SettingsCardDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.Download,
                    title = stringResource(R.string.settings_import_data_title),
                    subtitle = stringResource(R.string.settings_import_data_subtitle),
                    onClick = { isImportSheetOpen = true },
                    testTag = "settings_import_data_row"
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            SectionHeader(title = stringResource(R.string.settings_section_customization))
            SettingsGroupCard {
                SettingsActionRow(
                    icon = Icons.Outlined.DashboardCustomize,
                    title = stringResource(R.string.settings_home_widgets_title),
                    subtitle = stringResource(R.string.settings_home_widgets_subtitle),
                    onClick = onOpenCustomizeDashboard,
                    testTag = "settings_customize_dashboard_row"
                )
                SettingsCardDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.PushPin,
                    title = stringResource(R.string.settings_pinned_tools_title),
                    subtitle = pinnedSummary,
                    onClick = onOpenPinTools,
                    testTag = "settings_pin_tools_row"
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            SectionHeader(title = stringResource(R.string.settings_section_defaults))
            SettingsGroupCard {
                val currencyTitle = stringResource(R.string.settings_currency_title)
                val quietTitle = stringResource(R.string.settings_water_quiet_title)
                val blockerTitle = stringResource(R.string.settings_blocker_platforms_title)

                SettingsActionRow(
                    icon = Icons.Outlined.AttachMoney,
                    title = currencyTitle,
                    subtitle = stringResource(selectedCurrency.displayNameRes),
                    onClick = { isCurrencySheetOpen = true },
                    testTag = "settings_currency_row"
                )
                SettingsCardDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.Bedtime,
                    title = quietTitle,
                    subtitle = stringResource(R.string.settings_water_quiet_value),
                    onClick = { onSettingItemClick(quietTitle) },
                    testTag = "settings_water_quiet_row"
                )
                SettingsCardDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.Shield,
                    title = blockerTitle,
                    subtitle = stringResource(R.string.settings_blocker_platforms_value),
                    onClick = { onSettingItemClick(blockerTitle) },
                    testTag = "settings_blocker_row"
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            SectionHeader(title = stringResource(R.string.settings_section_privacy))
            SettingsGroupCard {
                val permissionsTitle = stringResource(R.string.settings_permissions_title)

                SettingsActionRow(
                    icon = Icons.Outlined.NotificationsNone,
                    title = permissionsTitle,
                    subtitle = stringResource(R.string.settings_permissions_subtitle),
                    onClick = { onSettingItemClick(permissionsTitle) },
                    testTag = "settings_permissions_row"
                )
                SettingsCardDivider()
                SettingsInfoRow(
                    icon = Icons.Outlined.Lock,
                    title = stringResource(R.string.settings_offline_privacy_title),
                    subtitle = stringResource(R.string.settings_offline_privacy_subtitle),
                    testTag = "settings_offline_privacy_row"
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            SectionHeader(title = stringResource(R.string.settings_section_about))
            SettingsGroupCard {
                val licensesTitle = stringResource(R.string.settings_licenses_title)

                SettingsInfoRow(
                    icon = Icons.Outlined.Info,
                    title = stringResource(R.string.settings_version_title),
                    subtitle = stringResource(R.string.settings_version_value),
                    testTag = "settings_version_row"
                )
                SettingsCardDivider()
                SettingsActionRow(
                    icon = Icons.Outlined.Description,
                    title = licensesTitle,
                    subtitle = stringResource(R.string.settings_licenses_subtitle),
                    onClick = { onSettingItemClick(licensesTitle) },
                    testTag = "settings_licenses_row"
                )
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))
        }
    }

    if (isExportSheetOpen) {
        DataExportSheet(
            onDismiss = { isExportSheetOpen = false },
            onConfirmExport = { format, scope ->
                isExportSheetOpen = false
                val backupFormat = format.toBackupFormat()
                val exportAll = scope == ExportScopeOption.ALL_TOOLS
                val selectedTool = when (scope) {
                    ExportScopeOption.TASK_MANAGER -> BackupToolId.TASK_MANAGER
                    ExportScopeOption.ALL_TOOLS, ExportScopeOption.INCOME_EXPENSE -> BackupToolId.INCOME_EXPENSE
                }
                onPrepareExport(backupFormat, exportAll, selectedTool)
                val suggestedName = DataExportManager.suggestedFileName(
                    format = backupFormat,
                    exportAllTools = exportAll,
                    selectedTool = selectedTool
                )
                when (backupFormat) {
                    BackupFileFormat.JSON -> exportJsonLauncher?.launch(suggestedName)
                    BackupFileFormat.CSV -> exportCsvLauncher?.launch(suggestedName)
                }
            }
        )
    }

    if (isImportSheetOpen || dataManagementState.importPreviewReport != null) {
        DataImportSheet(
            previewReport = dataManagementState.importPreviewReport,
            selectedStrategy = dataManagementState.selectedConflictStrategy,
            awaitingOverwriteConfirmation = dataManagementState.awaitingOverwriteConfirmation,
            isBusy = dataManagementState.isBusy,
            resolveIssueLabel = resolveImportIssueLabel,
            onDismiss = {
                isImportSheetOpen = false
                onClearImportPreview()
            },
            onPickImportFile = {
                importFileLauncher?.launch(
                    arrayOf(
                        "application/json",
                        "text/csv",
                        "text/comma-separated-values",
                        "text/plain",
                        "*/*"
                    )
                )
            },
            onSelectStrategy = onSelectConflictStrategy,
            onConfirmImport = onConfirmImport,
            onCancelOverwrite = onCancelOverwrite
        )
    }

    if (isCurrencySheetOpen) {
        CurrencyPickerSheet(
            selectedCurrency = selectedCurrency,
            onSelectCurrency = onSelectCurrency,
            onDismiss = { isCurrencySheetOpen = false }
        )
    }
}

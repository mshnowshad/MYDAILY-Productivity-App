package com.example.previews

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.core.localization.AppLanguage
import com.example.core.localization.ProvideAppLanguage
import com.example.screens.tools.income_expense.IncomeExpenseScreen
import com.example.screens.tools.income_expense.IncomeExpenseUiState
import com.example.screens.tools.income_expense.TransactionType
import com.example.screens.tools.income_expense.components.TransactionFormContent
import com.example.screens.tools.income_expense.defaultPreviewTransactions
import com.example.theme.MydailyTheme

@Preview(showBackground = true, name = "Income & Expense List - English Light", locale = "en")
@Composable
fun IncomeExpenseEnglishLightPreview() {
    ProvideAppLanguage(AppLanguage.ENGLISH) {
        MydailyTheme(darkTheme = false) {
            IncomeExpenseScreen(
                uiState = IncomeExpenseUiState(transactions = defaultPreviewTransactions()),
                onSearchQueryChange = {},
                onSelectHistoryFilter = {},
                onSelectDateFilter = {},
                onSelectCustomDateRange = { _, _ -> },
                onSelectCategoryFilter = {},
                onAddTransaction = { _, _, _, _, _, _, _, _, _ -> },
                onUpdateTransaction = { _, _, _, _, _, _, _, _, _, _ -> },
                onDeleteTransaction = {},
                onBackClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Income & Expense List - English Dark", locale = "en")
@Composable
fun IncomeExpenseEnglishDarkPreview() {
    ProvideAppLanguage(AppLanguage.ENGLISH) {
        MydailyTheme(darkTheme = true) {
            IncomeExpenseScreen(
                uiState = IncomeExpenseUiState(transactions = defaultPreviewTransactions()),
                onSearchQueryChange = {},
                onSelectHistoryFilter = {},
                onSelectDateFilter = {},
                onSelectCustomDateRange = { _, _ -> },
                onSelectCategoryFilter = {},
                onAddTransaction = { _, _, _, _, _, _, _, _, _ -> },
                onUpdateTransaction = { _, _, _, _, _, _, _, _, _, _ -> },
                onDeleteTransaction = {},
                onBackClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Income & Expense List - Bangla Light", locale = "bn")
@Composable
fun IncomeExpenseBanglaLightPreview() {
    ProvideAppLanguage(AppLanguage.BANGLA) {
        MydailyTheme(darkTheme = false) {
            IncomeExpenseScreen(
                uiState = IncomeExpenseUiState(transactions = defaultPreviewTransactions()),
                onSearchQueryChange = {},
                onSelectHistoryFilter = {},
                onSelectDateFilter = {},
                onSelectCustomDateRange = { _, _ -> },
                onSelectCategoryFilter = {},
                onAddTransaction = { _, _, _, _, _, _, _, _, _ -> },
                onUpdateTransaction = { _, _, _, _, _, _, _, _, _, _ -> },
                onDeleteTransaction = {},
                onBackClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Income & Expense List - Bangla Dark", locale = "bn")
@Composable
fun IncomeExpenseBanglaDarkPreview() {
    ProvideAppLanguage(AppLanguage.BANGLA) {
        MydailyTheme(darkTheme = true) {
            IncomeExpenseScreen(
                uiState = IncomeExpenseUiState(transactions = defaultPreviewTransactions()),
                onSearchQueryChange = {},
                onSelectHistoryFilter = {},
                onSelectDateFilter = {},
                onSelectCustomDateRange = { _, _ -> },
                onSelectCategoryFilter = {},
                onAddTransaction = { _, _, _, _, _, _, _, _, _ -> },
                onUpdateTransaction = { _, _, _, _, _, _, _, _, _, _ -> },
                onDeleteTransaction = {},
                onBackClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Add Expense Form - English Light", locale = "en")
@Composable
fun TransactionFormEnglishLightPreview() {
    ProvideAppLanguage(AppLanguage.ENGLISH) {
        MydailyTheme(darkTheme = false) {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                TransactionFormContent(
                    editingItem = null,
                    initialType = TransactionType.EXPENSE,
                    onDismiss = {},
                    onSubmit = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Add Income Form - English Dark", locale = "en")
@Composable
fun TransactionFormEnglishDarkPreview() {
    ProvideAppLanguage(AppLanguage.ENGLISH) {
        MydailyTheme(darkTheme = true) {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                TransactionFormContent(
                    editingItem = null,
                    initialType = TransactionType.INCOME,
                    onDismiss = {},
                    onSubmit = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Add Expense Form - Bangla Light", locale = "bn")
@Composable
fun TransactionFormBanglaLightPreview() {
    ProvideAppLanguage(AppLanguage.BANGLA) {
        MydailyTheme(darkTheme = false) {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                TransactionFormContent(
                    editingItem = null,
                    initialType = TransactionType.EXPENSE,
                    onDismiss = {},
                    onSubmit = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Add Income Form - Bangla Dark", locale = "bn")
@Composable
fun TransactionFormBanglaDarkPreview() {
    ProvideAppLanguage(AppLanguage.BANGLA) {
        MydailyTheme(darkTheme = true) {
            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                TransactionFormContent(
                    editingItem = null,
                    initialType = TransactionType.INCOME,
                    onDismiss = {},
                    onSubmit = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
    }
}

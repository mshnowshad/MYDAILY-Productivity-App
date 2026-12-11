package com.example.screens.tools.task_manager.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.tools.task_manager.TaskUiItem
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun TaskDeleteDialog(
    task: TaskUiItem,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val language = LocalAppLanguage.current
    val semantic = MydailyTheme.semanticColors
    val formattedDate = remember(task.dueDateMillis, language) {
        SimpleDateFormat("dd MMM yyyy", language.locale).format(Date(task.dueDateMillis))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            WithActiveAppLanguage {
                Text(
                    text = stringResource(R.string.tm_delete_dialog_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        },
        text = {
            WithActiveAppLanguage {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.tm_delete_dialog_warning),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(MydailySpacing.md))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(MydailySpacing.md)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (task.note.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = task.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            WithActiveAppLanguage {
                Button(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.expense,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("tm_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.ie_delete_confirm_button))
                }
            }
        },
        dismissButton = {
            WithActiveAppLanguage {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tm_cancel_delete_button")
                ) {
                    Text(stringResource(R.string.ie_cancel_button))
                }
            }
        }
    )
}

@Composable
fun ClearCompletedTasksDialog(
    completedCount: Int,
    onConfirmClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = MydailyTheme.semanticColors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            WithActiveAppLanguage {
                Text(
                    text = stringResource(R.string.tm_clear_completed_dialog_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        },
        text = {
            WithActiveAppLanguage {
                Text(
                    text = stringResource(R.string.tm_clear_completed_dialog_body, completedCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            WithActiveAppLanguage {
                Button(
                    onClick = onConfirmClear,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.expense,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("tm_confirm_clear_completed_button")
                ) {
                    Text(stringResource(R.string.tm_clear_completed_confirm))
                }
            }
        },
        dismissButton = {
            WithActiveAppLanguage {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tm_cancel_clear_completed_button")
                ) {
                    Text(stringResource(R.string.ie_cancel_button))
                }
            }
        }
    )
}

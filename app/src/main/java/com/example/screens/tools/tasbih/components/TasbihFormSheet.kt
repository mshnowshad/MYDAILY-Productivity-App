package com.example.screens.tools.tasbih.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.tools.tasbih.data.TasbihEntity
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihFormSheet(
    editingItem: TasbihEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        arabicText: String?,
        pronunciation: String?,
        translation: String?,
        description: String?
    ) -> Unit,
    onResetPresetToDefault: ((TasbihEntity) -> Unit)? = null,
    onRequestDeleteCustom: ((TasbihEntity) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var nameText by remember(editingItem) { mutableStateOf(editingItem?.name.orEmpty()) }
    var arabicText by remember(editingItem) { mutableStateOf(editingItem?.arabicText.orEmpty()) }
    var pronunciationText by remember(editingItem) { mutableStateOf(editingItem?.pronunciation.orEmpty()) }
    var translationText by remember(editingItem) { mutableStateOf(editingItem?.translation.orEmpty()) }
    var descriptionText by remember(editingItem) { mutableStateOf(editingItem?.description.orEmpty()) }
    var nameError by remember(editingItem) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        WithActiveAppLanguage {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MydailySpacing.xl)
                    .padding(bottom = MydailySpacing.xl)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = stringResource(
                        if (editingItem == null) R.string.tasbih_form_create_title else R.string.tasbih_form_edit_title
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(MydailySpacing.lg))

                OutlinedTextField(
                    value = nameText,
                    onValueChange = {
                        nameText = it
                        nameError = false
                    },
                    label = { Text(stringResource(R.string.tasbih_form_name_label)) },
                    placeholder = { Text(stringResource(R.string.tasbih_form_name_placeholder)) },
                    isError = nameError,
                    supportingText = if (nameError) {
                        { Text(stringResource(R.string.tasbih_form_error_empty_name)) }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasbih_form_name_input")
                )

                Spacer(modifier = Modifier.height(MydailySpacing.md))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    OutlinedTextField(
                        value = arabicText,
                        onValueChange = { arabicText = it },
                        label = { Text(stringResource(R.string.tasbih_form_arabic_label)) },
                        placeholder = { Text(stringResource(R.string.tasbih_form_arabic_placeholder)) },
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            textDirection = TextDirection.Rtl
                        ),
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tasbih_form_arabic_input")
                    )
                }

                Spacer(modifier = Modifier.height(MydailySpacing.md))

                OutlinedTextField(
                    value = pronunciationText,
                    onValueChange = { pronunciationText = it },
                    label = { Text(stringResource(R.string.tasbih_form_pronunciation_label)) },
                    placeholder = { Text(stringResource(R.string.tasbih_form_pronunciation_placeholder)) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasbih_form_pronunciation_input")
                )

                Spacer(modifier = Modifier.height(MydailySpacing.md))

                OutlinedTextField(
                    value = translationText,
                    onValueChange = { translationText = it },
                    label = { Text(stringResource(R.string.tasbih_form_translation_label)) },
                    placeholder = { Text(stringResource(R.string.tasbih_form_translation_placeholder)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasbih_form_translation_input")
                )

                Spacer(modifier = Modifier.height(MydailySpacing.md))

                OutlinedTextField(
                    value = descriptionText,
                    onValueChange = { descriptionText = it },
                    label = { Text(stringResource(R.string.tasbih_form_description_label)) },
                    placeholder = { Text(stringResource(R.string.tasbih_form_description_placeholder)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasbih_form_description_input")
                )

                if (editingItem != null && editingItem.isPreset && onResetPresetToDefault != null) {
                    Spacer(modifier = Modifier.height(MydailySpacing.md))
                    OutlinedButton(
                        onClick = { onResetPresetToDefault(editingItem) },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MydailyDimensions.minTouchTarget)
                            .testTag("tasbih_form_reset_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(stringResource(R.string.tasbih_form_reset_default))
                    }
                }

                if (editingItem != null && !editingItem.isPreset && editingItem.isCustom && onRequestDeleteCustom != null) {
                    Spacer(modifier = Modifier.height(MydailySpacing.md))
                    OutlinedButton(
                        onClick = { onRequestDeleteCustom(editingItem) },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MydailyDimensions.minTouchTarget)
                            .testTag("tasbih_form_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(stringResource(R.string.tasbih_form_delete))
                    }
                }

                Spacer(modifier = Modifier.height(MydailySpacing.xl))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = MydailyDimensions.minTouchTarget)
                            .testTag("tasbih_form_cancel_button")
                    ) {
                        Text(stringResource(R.string.tasbih_form_cancel))
                    }
                    Button(
                        onClick = {
                            val trimmedName = nameText.trim()
                            if (trimmedName.isEmpty()) {
                                nameError = true
                            } else {
                                onSave(
                                    trimmedName,
                                    arabicText.trim().ifEmpty { null },
                                    pronunciationText.trim().ifEmpty { null },
                                    translationText.trim().ifEmpty { null },
                                    descriptionText.trim().ifEmpty { null }
                                )
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = MydailyDimensions.minTouchTarget)
                            .testTag("tasbih_form_save_button")
                    ) {
                        Text(stringResource(R.string.tasbih_form_save))
                    }
                }
            }
        }
    }
}

@Composable
fun TasbihDeleteDialog(
    target: TasbihEntity,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    WithActiveAppLanguage {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                    text = stringResource(R.string.tasbih_delete_dialog_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.tasbih_delete_dialog_body, target.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("tasbih_delete_confirm_button")
                ) {
                    Text(stringResource(R.string.tasbih_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tasbih_delete_cancel_button")
                ) {
                    Text(stringResource(R.string.tasbih_form_cancel))
                }
            }
        )
    }
}

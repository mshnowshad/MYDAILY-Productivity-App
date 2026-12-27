package com.example.screens.tools.tasbih.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.screens.tools.tasbih.CustomTargetValidationResult
import com.example.screens.tools.tasbih.CustomTargetValidator
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing

/**
 * Compact dialog shown when the user taps the "Custom" target chip on a Tasbih card.
 * Reuses [CustomTargetValidator] (whole numbers only, 1..100,000).
 */
@Composable
fun TasbihCustomTargetDialog(
    tasbihName: String,
    initialTarget: Int? = null,
    onConfirm: (target: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var input by rememberSaveable(tasbihName) {
        val prefill = initialTarget?.takeIf { it != 33 && it != 100 }?.toString().orEmpty()
        mutableStateOf(prefill)
    }
    var errorRes by remember(tasbihName) { mutableStateOf<Int?>(null) }

    fun submit() {
        when (val result = CustomTargetValidator.validate(input)) {
            is CustomTargetValidationResult.Valid -> {
                errorRes = null
                onConfirm(result.target)
            }
            is CustomTargetValidationResult.Invalid -> {
                errorRes = result.errorRes
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(R.string.tasbih_custom_target_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
            ) {
                Text(
                    text = tasbihName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { next ->
                        input = next
                        val validation = CustomTargetValidator.validate(next)
                        errorRes = (validation as? CustomTargetValidationResult.Invalid)?.errorRes
                    },
                    label = { Text(stringResource(R.string.tasbih_target_custom_label)) },
                    placeholder = { Text(stringResource(R.string.tasbih_target_custom_placeholder)) },
                    isError = errorRes != null,
                    supportingText = errorRes?.let { res ->
                        { Text(stringResource(res)) }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasbih_custom_target_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = ::submit,
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = MydailyDimensions.minTouchTarget)
                    .testTag("tasbih_custom_target_confirm")
            ) {
                Text(stringResource(R.string.tasbih_custom_target_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = MydailyDimensions.minTouchTarget)
                    .testTag("tasbih_custom_target_cancel")
            ) {
                Text(stringResource(R.string.tasbih_form_cancel))
            }
        }
    )
}

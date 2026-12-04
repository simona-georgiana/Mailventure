package com.mailventure.app.design

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/**
 * The shared text field style used by the letter composer and the account
 * screens, so forms feel like the rest of Mailventure.
 */
@Composable
fun MvTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    supporting: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(placeholder, color = MvColors.InkSoft) }
        } else {
            null
        },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(16.dp),
        supportingText = supporting,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MvColors.Terracotta,
            unfocusedBorderColor = MvColors.SandDeep,
            focusedLabelColor = MvColors.Terracotta,
            unfocusedLabelColor = MvColors.InkSoft,
            cursorColor = MvColors.Terracotta,
            focusedContainerColor = MvColors.Paper,
            unfocusedContainerColor = MvColors.Paper,
        ),
    )
}

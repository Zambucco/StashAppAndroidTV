package com.github.damontecres.stashapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextFieldDefaults.Container
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.ui.Material3AppTheme
import com.github.damontecres.stashapp.ui.PreviewTheme
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.ThemePreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTextBox(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    height: Dp = 40.dp,
    isInputValid: (String) -> Boolean = { true },
    supportingText: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tokens = LocalAppDesignTokens.current
    val inputShape =
        if (tokens.preset == ThemePreset.APPLE_TV) {
            CircleShape
        } else {
            RoundedCornerShape(tokens.buttonCornerRadius)
        }
    Material3AppTheme {
        // From ButtonDefaults
        val colors =
            TextFieldDefaults.colors(
                unfocusedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                focusedContainerColor = tokens.elevatedSurface,
                unfocusedContainerColor = tokens.cardContainer,
                disabledContainerColor = tokens.cardContainer.copy(alpha = 0.4f),
                errorContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                focusedIndicatorColor = tokens.focusBorder,
                unfocusedIndicatorColor = tokens.subtleBorder,
                unfocusedLabelColor = Color.Unspecified,
            )
        CompositionLocalProvider(LocalTextSelectionColors provides colors.textSelectionColors) {
            BasicTextField(
                value = value,
                modifier =
                    modifier
                        .defaultMinSize(
                            minWidth = TextFieldDefaults.MinWidth,
                            minHeight = height,
                        ).then(if (singleLine) Modifier.height(height) else Modifier),
                onValueChange = onValueChange,
                enabled = enabled,
                readOnly = readOnly,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(tokens.accent),
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                interactionSource = interactionSource,
                singleLine = singleLine,
                maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                minLines = 1,
                visualTransformation =
                    if (keyboardOptions.keyboardType == KeyboardType.Password ||
                        keyboardOptions.keyboardType == KeyboardType.NumberPassword
                    ) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                decorationBox =
                    @Composable { innerTextField ->
                        // places leading icon, text field with label and placeholder, trailing icon
                        TextFieldDefaults.DecorationBox(
                            value = value,
                            visualTransformation =
                                if (keyboardOptions.keyboardType == KeyboardType.Password ||
                                    keyboardOptions.keyboardType == KeyboardType.NumberPassword
                                ) {
                                    PasswordVisualTransformation()
                                } else {
                                    VisualTransformation.None
                                },
                            innerTextField = innerTextField,
                            placeholder = placeholder,
                            label = null,
                            leadingIcon = leadingIcon,
                            trailingIcon = null,
                            prefix = null,
                            suffix = null,
                            supportingText = supportingText,
                            shape = inputShape,
                            singleLine = singleLine,
                            enabled = enabled,
                            isError = false,
                            interactionSource = interactionSource,
                            colors = colors,
                            contentPadding =
                                PaddingValues(
                                    horizontal = 12.dp,
                                    vertical = 10.dp,
                                ),
                            container = {
                                Container(
                                    enabled = enabled,
                                    isError = !isInputValid.invoke(value),
                                    interactionSource = interactionSource,
                                    modifier = Modifier,
                                    colors = colors,
                                    shape = inputShape,
                                    focusedIndicatorLineThickness = tokens.focusBorderWidth,
                                    unfocusedIndicatorLineThickness = 1.dp,
                                )
                            },
                        )
                    },
            )
        }
    }
}

@Composable
fun SearchEditTextBox(
    value: String,
    onValueChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    height: Dp = 40.dp,
) {
    EditTextBox(
        value,
        onValueChange,
        modifier,
        keyboardOptions =
            KeyboardOptions(
                autoCorrectEnabled = false,
                imeAction = ImeAction.Search,
            ),
        keyboardActions =
            KeyboardActions(
                onSearch = {
                    onSearchClick.invoke()
                    this.defaultKeyboardAction(ImeAction.Done)
                },
            ),
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = stringResource(R.string.stashapp_actions_search),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
        enabled,
        readOnly,
        height,
    )
}

@Preview
@Composable
private fun EditTextBoxPreview() {
    PreviewTheme {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .background(Color.LightGray)
                    .padding(4.dp),
        ) {
            Button(onClick = {}) { Text(text = "Create Filter") }
            EditTextBox(
                value = "Sample query",
                onValueChange = {},
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = stringResource(R.string.stashapp_actions_search),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                },
            )
        }
    }
}

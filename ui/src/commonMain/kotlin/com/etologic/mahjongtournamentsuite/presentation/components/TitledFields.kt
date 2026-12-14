package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme

/**
 * True inside a form whose fields show their title above them, with the red star of a required field, in place of
 * the label inside the border (Ernesto, 30-nov-2026: the form of a tournament). The help text stays under the field.
 */
val LocalFieldTitlesAbove = staticCompositionLocalOf { false }

/** True when the titles above the fields are centred, as in a dialog whose other titles are centred. */
val LocalFieldTitlesCentered = staticCompositionLocalOf { false }

/**
 * Shows the fields of [content] with their titles above them. [centered] centres the titles, for a dialog whose other
 * titles are centred (Ernesto, 14-dic-2026: the dialog of a team).
 */
@Composable
fun FieldTitlesAbove(centered: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalFieldTitlesAbove provides true, LocalFieldTitlesCentered provides centered, content = content)
}

/**
 * The title of a field, above it. Screen readers and tests read it on the field itself, so the title here is only
 * drawn; the star stays readable, as the star of a label inside a field.
 */
@Composable
fun FieldTitle(text: String, required: Boolean = false, modifier: Modifier = Modifier, info: String? = null) {
    val centered = LocalFieldTitlesCentered.current
    Row(
        modifier = (if (centered) modifier.fillMaxWidth() else modifier)
            .padding(start = MtsTheme.spacing.xs, top = MtsTheme.spacing.xs, bottom = MtsTheme.spacing.sm),
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.clearAndSetSemantics { })
        if (required) Text(" *", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
        // The explanation of the field, in a tooltip (Ernesto, 14-dic-2026: no explanatory text on screen).
        if (info != null) InfoTip(info, Modifier.padding(start = MtsTheme.spacing.xs))
    }
}

/** The label of a field inside its border, with a red star when it is required. */
@Composable
private fun InsideLabel(text: String, required: Boolean) {
    Row {
        Text(text)
        if (required) Text(" *", color = MaterialTheme.colorScheme.error)
    }
}

/**
 * An outlined text field with a [title]. Inside [FieldTitlesAbove] the title goes above the field; elsewhere it is the
 * label inside the border, as in [OutlinedTextField]. Without a title it is an [OutlinedTextField] with [label].
 */
@Composable
fun MtsOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    title: String? = null,
    required: Boolean = false,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = OutlinedTextFieldDefaults.shape,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
    /** Modifiers of the field itself, such as a focus requester or a test tag, also when its title is above it. */
    fieldModifier: Modifier = Modifier,
    /**
     * What the field is for, in the tooltip of an info icon: after the title above, or at the end of the field when the
     * title is inside the border. Never write it under the field (Ernesto, 14-dic-2026).
     */
    info: String? = null,
) {
    val trailingIcon = if (info != null && !(title != null && LocalFieldTitlesAbove.current)) {
        trailingIcon?.let { icon ->
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    icon()
                    InfoTip(info, Modifier.padding(end = MtsTheme.spacing.sm))
                }
            }
        } ?: { InfoTip(info) }
    } else {
        trailingIcon
    }

    @Composable
    fun Field(fieldLayout: Modifier, fieldLabel: (@Composable () -> Unit)?) = OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        // A field of one line already moves the focus with Tab.
        modifier = if (singleLine) fieldLayout else fieldLayout.tabMovesFocus(),
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = fieldLabel,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        interactionSource = interactionSource,
        shape = shape,
        colors = colors,
    )
    when {
        title == null -> Field(modifier.then(fieldModifier), label)
        LocalFieldTitlesAbove.current -> Column(modifier) {
            FieldTitle(title, required, info = info)
            Field(Modifier.fillMaxWidth().semantics { text = AnnotatedString(title) }.then(fieldModifier), null)
        }
        else -> Field(modifier.then(fieldModifier)) { InsideLabel(title, required) }
    }
}

/**
 * [MtsOutlinedTextField] for a [TextFieldValue], which keeps the selection. Inside [FieldTitlesAbove] the title goes above the field; elsewhere it is the
 * label inside the border, as in [OutlinedTextField]. Without a title it is an [OutlinedTextField] with [label].
 */
@Composable
fun MtsOutlinedTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    title: String? = null,
    required: Boolean = false,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = OutlinedTextFieldDefaults.shape,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
    /** Modifiers of the field itself, such as a focus requester or a test tag, also when its title is above it. */
    fieldModifier: Modifier = Modifier,
    /**
     * What the field is for, in the tooltip of an info icon: after the title above, or at the end of the field when the
     * title is inside the border. Never write it under the field (Ernesto, 14-dic-2026).
     */
    info: String? = null,
) {
    val trailingIcon = if (info != null && !(title != null && LocalFieldTitlesAbove.current)) {
        trailingIcon?.let { icon ->
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    icon()
                    InfoTip(info, Modifier.padding(end = MtsTheme.spacing.sm))
                }
            }
        } ?: { InfoTip(info) }
    } else {
        trailingIcon
    }

    @Composable
    fun Field(fieldLayout: Modifier, fieldLabel: (@Composable () -> Unit)?) = OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        // A field of one line already moves the focus with Tab.
        modifier = if (singleLine) fieldLayout else fieldLayout.tabMovesFocus(),
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = fieldLabel,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        interactionSource = interactionSource,
        shape = shape,
        colors = colors,
    )
    when {
        title == null -> Field(modifier.then(fieldModifier), label)
        LocalFieldTitlesAbove.current -> Column(modifier) {
            FieldTitle(title, required, info = info)
            Field(Modifier.fillMaxWidth().semantics { text = AnnotatedString(title) }.then(fieldModifier), null)
        }
        else -> Field(modifier.then(fieldModifier)) { InsideLabel(title, required) }
    }
}

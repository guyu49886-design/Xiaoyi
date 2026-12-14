package io.github.mangi.eta.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun YiPanel(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close) {
        Column(Modifier.fillMaxWidth().background(MiuixTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MiuixTheme.textStyles.title2)
            body()
        }
    }
}

@Composable
internal fun YiInput(label: String, value: String, secret: Boolean = false, lines: Int = 1, change: (String) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, style = MiuixTheme.textStyles.footnote1, color = colors.onSurfaceVariantSummary)
        BasicTextField(value, change, singleLine = lines == 1, maxLines = lines,
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false,
                keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text),
            textStyle = MiuixTheme.textStyles.body1.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            modifier = Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(12.dp)).padding(12.dp))
    }
}

@Composable
internal fun YiAction(label: String, action: () -> Unit) {
    val color = MiuixTheme.colorScheme.primary
    Text(label, color = color, modifier = Modifier.background(color.copy(alpha = .1f), RoundedCornerShape(14.dp))
        .clickable(onClick = action).padding(horizontal = 14.dp, vertical = 12.dp))
}

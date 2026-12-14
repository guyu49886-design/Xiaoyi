package io.github.mangi.eta.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun YiPanel(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().imePadding().padding(14.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 500.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MiuixTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f), style = MiuixTheme.textStyles.title2)
                Text("关闭", color = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = close).padding(10.dp))
            }
            body()
        }
        }
    }
}

@Composable
internal fun YiInput(label: String, value: String, secret: Boolean = false, lines: Int = 1, code: Boolean = false, change: (String) -> Unit) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, style = MiuixTheme.textStyles.footnote1, color = colors.onSurfaceVariantSummary)
        BasicTextField(value, change, singleLine = lines == 1, maxLines = lines,
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false,
                keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text),
            textStyle = MiuixTheme.textStyles.body1.copy(color = colors.onSurface,
                fontFamily = if (code) FontFamily.Monospace else FontFamily.Default,
                fontSize = if (code) 14.sp else 16.sp),
            cursorBrush = SolidColor(colors.primary),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(if (code) colors.primary.copy(.065f) else colors.surfaceContainer)
                .border(1.dp, colors.primary.copy(.12f), RoundedCornerShape(14.dp))
                .padding(14.dp).heightIn(min = if (code) 96.dp else 20.dp))
    }
}

@Composable
internal fun YiAction(label: String, action: () -> Unit) {
    val color = MiuixTheme.colorScheme.primary
    Text(label, color = color, modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = .09f))
        .clickable(onClick = action).padding(horizontal = 14.dp, vertical = 12.dp))
}

@Composable
internal fun YiHero(title: String, detail: String, portrait: Boolean = false) {
    val c = MiuixTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
        .background(Brush.linearGradient(listOf(c.primary.copy(.18f), c.primary.copy(.04f))))
        .padding(16.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        if (portrait) Image(androidx.compose.ui.res.painterResource(io.github.mangi.eta.R.drawable.yi_peek),
            null, Modifier.size(54.dp).clip(RoundedCornerShape(18.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MiuixTheme.textStyles.title3, color = c.onSurface)
            YiNote(detail)
        }
    }
}

@Composable
internal fun YiNote(value: String) {
    Text(value, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
}

@Composable
internal fun YiPrimary(label: String, action: () -> Unit) {
    val c = MiuixTheme.colorScheme
    Text(label, color = c.onPrimary, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.primary)
            .clickable(onClick = action).padding(14.dp))
}

@Composable
internal fun YiTabs(labels: List<String>, selected: Int, change: (Int) -> Unit) {
    val c = MiuixTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surfaceContainer).padding(4.dp)) {
        labels.forEachIndexed { i, label ->
            Text(label, textAlign = TextAlign.Center, style = MiuixTheme.textStyles.footnote1,
                color = if (i == selected) c.onPrimary else c.onSurface,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                    .background(if (i == selected) c.primary else c.surfaceContainer)
                    .clickable { change(i) }.padding(vertical = 12.dp))
        }
    }
}

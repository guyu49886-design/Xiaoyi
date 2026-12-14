package io.github.mangi.eta.ui.screens.browser

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.mangi.eta.agent.browser.AgentBrowserSession
import io.github.mangi.eta.ui.components.*
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun BrowserTools(session: AgentBrowserSession, url: String, host: String, close: () -> Unit) {
    var source by remember { mutableStateOf("document.title") }
    var output by remember { mutableStateOf("") }
    DisposableEffect(session, url) {
        session.inspectPage { line ->
            if (line == null) close() else output = (line + "\n" + output).take(16000)
        }
        onDispose { session.inspectPage(null) }
    }
    YiPanel("开发者工具", close) {
        YiHero(host, "当前标签页   /   WebView")
        YiNote("脚本能读取并操作当前网页，请只运行可信代码。")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YiAction("DOM") { session.runPageScript(url, "document.documentElement.outerHTML.slice(0,7500)") }
            YiAction("资源耗时") { session.runPageScript(url,
                "performance.getEntriesByType('resource').slice(-40).map(r=>Math.round(r.duration)+' ms  '+r.name.split('?')[0]).join('\\n')") }
            YiAction("页面信息") { session.runPageScript(url,
                "({title:document.title,viewport:[innerWidth,innerHeight],nodes:document.querySelectorAll('*').length})") }
        }
        YiInput("JavaScript", source, lines = 6, code = true) { source = it.take(32768) }
        YiPrimary("运行 JavaScript") { if (source.isNotBlank()) session.runPageScript(url, source) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("控制台", style = top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.title3,
                modifier = Modifier.padding(vertical = 10.dp))
            YiAction("清空输出") { output = "" }
        }
        SelectionContainer {
            Text(output.ifEmpty { "› 等待脚本结果或页面日志" },
                color = androidx.compose.ui.graphics.Color(0xffb1f5dd), fontSize = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp), fontFamily = FontFamily.Monospace,
                modifier = Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color(0xff182233),
                    androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).padding(14.dp).heightIn(min = 90.dp, max = 260.dp).verticalScroll(rememberScrollState()))
        }
    }
}

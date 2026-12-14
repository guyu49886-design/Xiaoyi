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
    YiPanel("开发者工具 · $host", close) {
        Text("仅在当前页运行。脚本可以读取网页数据、代你操作，请只运行自己信任的代码。")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YiAction("DOM") { session.runPageScript(url, "document.documentElement.outerHTML.slice(0,7500)") }
            YiAction("资源耗时") { session.runPageScript(url,
                "performance.getEntriesByType('resource').slice(-40).map(r=>Math.round(r.duration)+' ms  '+r.name.split('?')[0]).join('\\n')") }
            YiAction("页面信息") { session.runPageScript(url,
                "({title:document.title,viewport:[innerWidth,innerHeight],nodes:document.querySelectorAll('*').length})") }
        }
        YiInput("JavaScript", source, lines = 6) { source = it.take(32768) }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            YiAction("运行") { session.runPageScript(url, source) }
            YiAction("清空") { output = "" }
            YiAction("关闭") { close() }
        }
        SelectionContainer {
            Text(output.ifEmpty { "控制台 · 等待输出" }, fontFamily = FontFamily.Monospace,
                modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()))
        }
    }
}

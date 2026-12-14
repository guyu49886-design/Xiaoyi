package io.github.mangi.eta.ui.screens.settings

import android.content.Intent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import io.github.mangi.eta.BuildConfig
import io.github.mangi.eta.data.update.AppUpdateChecker
import io.github.mangi.eta.ui.components.YiAction
import io.github.mangi.eta.ui.components.YiInput
import io.github.mangi.eta.ui.components.YiPanel
import kotlinx.coroutines.*
import top.yukonga.miuix.kmp.basic.Text

internal const val YI_QUARK = "https://pan.quark.cn/s/9705e3af06cf"

internal fun validQuarkShare(value: String): Boolean = runCatching {
    val uri = java.net.URI(value)
    uri.scheme == "https" && uri.rawAuthority == "pan.quark.cn" &&
        uri.rawPath.matches(Regex("/s/[A-Za-z0-9_-]+/?"))
}.getOrDefault(false)

@Composable
internal fun YiUpdates(close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("yi_updates", 0) }
    var savedLink by remember { mutableStateOf(prefs.getString("share", null)?.takeIf(::validQuarkShare) ?: YI_QUARK) }
    var link by remember { mutableStateOf(savedLink) }
    var editing by remember { mutableStateOf(false) }
    var token by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    fun open(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
            .onFailure { message = "无法打开链接，请检查浏览器设置" }
    }
    YiPanel("检查更新 · " + BuildConfig.VERSION_NAME, close) {
        YiAction("夸克更新") { open(savedLink) }
        Text("仅检查 Eta yi。登录有权限的 GitHub 账号即可在网页查看和下载。")
        YiAction("打开 GitHub 最新发布页") { open(AppUpdateChecker.RELEASES + "/latest") }
        if (!checking) {
            YiInput("应用内检查 · Xiaoyi 内容只读令牌（不保存）", token, true) { token = it.trim() }
            YiAction("检查 GitHub 版本") {
                if (token.isEmpty()) {
                    message = "私有仓库需要访问令牌，也可直接打开上方发布页。"
                } else {
                    val access = token
                    token = ""
                    checking = true
                    message = "正在检查…"
                    scope.launch {
                        try {
                            val latest = withContext(Dispatchers.IO) { AppUpdateChecker.fetchLatest(access) }
                            message = if (AppUpdateChecker.isNewer(latest.version, BuildConfig.VERSION_NAME))
                                "发现新版本 " + latest.version + "，可前往发布页下载"
                            else "当前已是最新版本或更高版本"
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            message = "检查失败，请确认网络、仓库读取权限及正式发布记录。"
                        } finally { checking = false }
                    }
                }
            }
        }
        if (message.isNotEmpty()) Text(message)
        YiAction(if (editing) "取消修改" else "修改夸克链接") {
            link = savedLink
            editing = !editing
        }
        if (editing) {
            YiInput("夸克分享链接", link) { link = it.trim() }
            YiAction("恢复默认地址") { link = YI_QUARK }
            YiAction("保存链接") {
                if (validQuarkShare(link)) {
                    prefs.edit().putString("share", link).apply()
                    savedLink = link
                    message = "已保存夸克更新链接"
                    editing = false
                } else message = "请填写完整的夸克 HTTPS 分享链接"
            }
        }
        YiAction("关闭", close)
    }
}

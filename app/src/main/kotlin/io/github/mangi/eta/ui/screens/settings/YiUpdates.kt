package io.github.mangi.eta.ui.screens.settings

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.mangi.eta.ui.components.*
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
    var auto by remember { mutableStateOf(prefs.getBoolean("auto", true)) }
    var advanced by remember { mutableStateOf(false) }
    var ignored by remember { mutableStateOf(prefs.getString("ignored", null)) }
    var checking by remember { mutableStateOf(false) }
    fun open(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
            .onFailure { message = "无法打开链接，请检查浏览器设置" }
    }
    YiPanel("版本更新", close) {
        YiHero("Eta yi   " + BuildConfig.VERSION_NAME, message.ifEmpty { "正式版  ·  " + BuildConfig.VERSION_CODE }, true)
        if (!checking) YiPrimary("立即检查更新") {
            checking = true
            message = "正在获取正式版本…"
            scope.launch {
                try {
                    val version = withContext(Dispatchers.IO) { AppUpdateChecker.fetchIndex() }
                    message = if (AppUpdateChecker.isNewer(version, BuildConfig.VERSION_NAME))
                        "发现 $version，可通过下方渠道下载" else "已是最新版本或更高版本"
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { message = "暂时无法获取版本，请稍后重试或直接查看下载渠道" }
                finally { checking = false }
            }
        }
        YiNote("自动检查  ·  打开应用及前台使用期间每小时检查一次")
        YiTabs(listOf("开启提醒", "仅手动检查"), if (auto) 0 else 1) {
            auto = it == 0
            prefs.edit().putBoolean("auto", auto).remove("checked").apply()
        }
        if (ignored != null) YiAction("恢复 $ignored 的更新提醒") {
            prefs.edit().remove("ignored").remove("checked").apply()
            ignored = null
        }
        YiNote("下载渠道  ·  GitHub 需要私库访问权限")
        YiTabs(listOf("夸克网盘", "GitHub"), -1) {
            open(if (it == 0) savedLink else AppUpdateChecker.RELEASES + "/latest")
        }
        YiAction(if (advanced) "收起高级选项" else "高级选项  ›") { advanced = !advanced; token = "" }
        if (advanced) {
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
        }
    }
}

@Composable
internal fun YiReleaseReminder() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yi_updates", 0) }
    val scope = rememberCoroutineScope()
    var release by remember { mutableStateOf<String?>(null) }
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        val job = scope.launch {
            while (isActive) {
                val elapsed = System.currentTimeMillis() - prefs.getLong("checked", 0)
                if (release == null && prefs.getBoolean("auto", true) && elapsed !in 0L until 3600000L) {
                    try {
                        val v = withContext(Dispatchers.IO) { AppUpdateChecker.fetchIndex() }
                        prefs.edit().putLong("checked", System.currentTimeMillis()).apply()
                        if (prefs.getBoolean("auto", true) &&
                            AppUpdateChecker.shouldPrompt(v, BuildConfig.VERSION_NAME, prefs.getString("ignored", null))) {
                            release = v
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { delay(240000) }
                }
                delay(60000)
            }
        }
        onPauseOrDispose { job.cancel() }
    }
    release?.let { version ->
        YiPanel("发现新版本", { release = null }) {
            YiHero("Eta yi   $version", "当前版本  " + BuildConfig.VERSION_NAME, true)
            YiPrimary("前往夸克下载") {
                val url = prefs.getString("share", null)?.takeIf(::validQuarkShare) ?: YI_QUARK
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
                    .onSuccess { release = null }
                    .onFailure { android.widget.Toast.makeText(context, "无法打开浏览器", 0).show() }
            }
            YiTabs(listOf("稍后提醒", "忽略此版本"), -1) {
                if (it == 1) prefs.edit().putString("ignored", version).apply()
                release = null
            }
        }
    }
}

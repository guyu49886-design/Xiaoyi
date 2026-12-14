package io.github.mangi.eta.ui.screens.terminal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import com.jcraft.jsch.*
import io.github.mangi.eta.agent.terminal.*
import io.github.mangi.eta.ui.components.*
import io.github.mangi.eta.ui.components.YiInput
import io.github.mangi.eta.ui.state.ConsoleFrame
import io.github.mangi.eta.ui.state.ConsoleUiState
import java.security.MessageDigest
import java.util.Base64
import kotlinx.coroutines.*
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun sshFingerprint(key: ByteArray) = "SHA256:" +
    Base64.getEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(key))

internal fun sshEndpoint(host: String, port: String): String? {
    val number = port.toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
    if (!host.matches(Regex("[a-zA-Z0-9_.:-]{1,253}"))) return null
    return "[${host.lowercase()}]:$number"
}

@Composable
internal fun SshWorkspace(tasks: Boolean = false, conversation: String? = null, close: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yi_ssh", 0) }
    var host by remember { mutableStateOf(prefs.getString("host", "").orEmpty()) }
    var user by remember { mutableStateOf(prefs.getString("user", "").orEmpty()) }
    var port by remember { mutableStateOf(prefs.getString("port", "22").orEmpty()) }
    var directory by remember { mutableStateOf(prefs.getString("directory", "/").orEmpty()) }
    var profiles by remember { mutableStateOf(prefs.getStringSet("profiles", emptySet()).orEmpty().sorted()) }
    val revision by YiConnections.revision.collectAsState()
    val bound = remember(revision, conversation) { YiConnections.get(context, conversation) }
    var retained by remember { mutableStateOf(false) }
    fun saveProfile() {
        val profile = org.json.JSONArray().put(user).put(host).put(port).put(directory).toString()
        profiles = (profiles + profile).distinct().sorted()
        prefs.edit().putStringSet("profiles", profiles.toSet()).putString("directory", directory).apply()
    }
    var password by remember { mutableStateOf("") }
    var key by remember { mutableStateOf("") }
    var useKey by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<Pair<String, String>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var terminal by remember { mutableStateOf<SshTerminal?>(null) }
    val scope = rememberCoroutineScope()
    BackHandler { close() }
    val active = terminal
    if (active != null) {
        SshGrid(active, "$user@$host", close)
        return
    }

    fun connect() {
        val endpoint = sshEndpoint(host, port)
        if (endpoint == null || user.isBlank() || (useKey && key.isBlank())) {
            status = "请检查地址、端口、用户名和认证信息"
            return
        }
        if (tasks && (conversation.isNullOrBlank() || !directory.startsWith("/") || directory.any { it.isISOControl() })) {
            status = "请先打开已有对话，并填写服务器上的绝对目录"
            return
        }
        val trusted = prefs.getString(endpoint, null)
        val client = JSch()
        val session = client.getSession(user, host, port.toInt())
        val privateKey = if (useKey) key.trim().toByteArray() else null
        val secret = password.toByteArray()
        busy = true
        status = "正在连接 $endpoint …"
        scope.launch {
            var fingerprint: String? = null
            try {
                val remote = withContext(Dispatchers.IO) {
                    val known = client.hostKeyRepository
                    session.hostKeyRepository = object : HostKeyRepository by known {
                        override fun check(name: String, bytes: ByteArray): Int {
                            fingerprint = sshFingerprint(bytes)
                            return if (fingerprint == trusted) HostKeyRepository.OK else HostKeyRepository.NOT_INCLUDED
                        }
                    }
                    session.setConfig("StrictHostKeyChecking", "yes")
                    if (privateKey != null) {
                        client.addIdentity("Eta yi", privateKey, null, secret.takeIf { it.isNotEmpty() })
                        session.setConfig("PreferredAuthentications", "publickey")
                    } else {
                        session.setPassword(secret)
                        session.setConfig("PreferredAuthentications", "password")
                    }
                    session.connect(15000)
                    session.serverAliveInterval = 30000
                    if (tasks) {
                        val result = yiRunChannel(session, yiRemoteCommand(directory, "pwd"), 10000) {}
                        require(org.json.JSONObject(result).optBoolean("ok")) { "directory" }
                        null
                    } else SshTerminal(session)
                }
                prefs.edit().putString("host", host).putString("user", user).putString("port", port).apply()
                password = ""
                key = ""
                if (tasks) {
                    saveProfile()
                    YiConnections.bind(context, requireNotNull(conversation),
                        YiRemote("$user@$host:$port", directory, session))
                    retained = true
                    close()
                } else terminal = remote
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val seen = fingerprint
                status = when {
                    seen != null && trusted == null -> {
                        pending = endpoint to seen
                        "请通过可信渠道核对 $endpoint 的主机指纹\n$seen"
                    }
                    seen != null && seen != trusted -> "主机指纹已更改，已阻止连接。请联系服务器管理员。"
                    e.message == "directory" -> "无法进入远程目录，请核对路径和权限"
                    e is java.net.UnknownHostException -> "无法解析服务器地址"
                    else -> "连接失败，请检查网络、服务器算法和认证信息"
                }
            } finally {
                secret.fill(0)
                privateKey?.fill(0)
                if (!retained && terminal == null) withContext(NonCancellable + Dispatchers.IO) { session.disconnect() }
                busy = false
            }
        }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        YiHero(if (tasks) "SSH 工作区" else "SSH 终端",
            if (tasks) "将当前对话的终端任务交给服务器" else "交互式命令行  ·  退出即断开")
        if (!busy && pending == null) {
            if (tasks) {
                if (bound != null && conversation != null) {
                    YiNote((if (bound.connected) "当前连接  " else "等待重连  ") + bound.target + "  " + bound.directory)
                    YiAction("断开并切回内置工作区") { YiConnections.bind(context, conversation, null); close() }
                }
                if (profiles.isNotEmpty()) YiNote("已保存的服务器  ·  点选后填写凭据")
                for (profile in profiles) {
                    val p = org.json.JSONArray(profile)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable {
                            user = p.getString(0); host = p.getString(1); port = p.getString(2)
                            directory = p.getString(3); password = ""; key = ""; status = ""
                        }.padding(10.dp)) {
                            Text(p.getString(0) + "@" + p.getString(1) + ":" + p.getString(2))
                            YiNote(p.getString(3))
                        }
                        YiAction("移除") {
                            profiles = profiles - profile
                            prefs.edit().putStringSet("profiles", profiles.toSet()).apply()
                        }
                    }
                }
                YiNote("添加工作区")
            }
            YiInput("服务器地址", host) { host = it.trim() }
            YiInput("端口", port) { port = it.trim() }
            YiInput("用户名", user) { user = it.trim() }
            if (tasks) {
                YiInput("起始目录  ·  例如 /home/dev", directory) { directory = it }
                YiAction("保存为工作区") {
                    if (sshEndpoint(host, port) != null && user.isNotBlank() && directory.startsWith("/") &&
                        directory.none { it.isISOControl() }) {
                        saveProfile()
                        status = "工作区已保存，连接后才会启用"
                    } else status = "请核对地址、用户名、端口和绝对目录"
                }
            }
            YiTabs(listOf("密码", "私钥"), if (useKey) 1 else 0) { useKey = it == 1; password = ""; key = "" }
            if (useKey) YiInput("OpenSSH / PEM 私钥", key, true, 4) { key = it }
            YiInput(if (useKey) "私钥口令（可选）" else "密码", password, true) { password = it }
            YiNote(if (tasks) "请开启终端工具。绑定后仅影响本对话的新任务，逐条确认命令，输出会发送给模型。起始目录不限制账户权限。密码和私钥不保存。"
                else "仅保存连接信息与已确认的指纹。退出终端即断开。")
            if (tasks && conversation.isNullOrBlank()) YiNote("已可保存配置。请先打开一条已有对话，再回来绑定。")
            else YiPrimary(if (tasks) "连接并绑定当前对话" else "连接终端") { connect() }
        }
        if (status.isNotEmpty()) Text(status)
        pending?.let { (endpoint, fingerprint) ->
            YiAction("指纹一致，信任并连接") {
                prefs.edit().putString(endpoint, fingerprint).apply()
                pending = null
                connect()
            }
            YiAction("取消") { pending = null; status = "" }
        }
        YiAction(if (tasks) "返回工作区" else "返回终端") { close() }
    }
}

private class SshTerminal(val session: Session) {
    private val shell = session.openChannel("shell") as ChannelShell
    private val input = shell.inputStream
    private val output = shell.outputStream
    val buffer = TerminalScreenBuffer(80, 24, 1000)
    var frame by mutableStateOf(ConsoleFrame())
    var ready by mutableStateOf(false)
    var ended by mutableStateOf(false)
    private val writer = Dispatchers.IO.limitedParallelism(1)
    private var cols = 80
    private var rows = 24

    fun send(scope: CoroutineScope, value: String) {
        if (!ready) return
        scope.launch(writer) {
            runCatching { output.write(value.toByteArray()); output.flush() }.onFailure { session.disconnect() }
        }
    }

    fun resize(scope: CoroutineScope, width: Int, height: Int) {
        cols = width
        rows = height
        buffer.resize(width, height)
        render()
        if (ready) scope.launch(writer) { shell.setPtySize(width, height, 0, 0) }
    }

    private fun render() {
        frame = with(buffer) { ConsoleFrame(renderLines(), rows, cursorRow, cursorCol, cursorVisible) }
    }

    suspend fun run(scope: CoroutineScope) {
        try {
            shell.setPtyType("xterm-256color", cols, rows, 0, 0)
            withContext(Dispatchers.IO) { shell.connect(15000) }
            ready = true
            resize(scope, cols, rows)
            val data = ByteArray(8192)
            while (currentCoroutineContext().isActive) {
                val n = withContext(Dispatchers.IO) { input.read(data) }
                if (n < 0) break
                buffer.feed(data.copyOf(n))
                buffer.drainResponses()?.let { send(scope, it) }
                render()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            ended = true
        } finally {
            ready = false
            ended = true
            withContext(NonCancellable + Dispatchers.IO) { session.disconnect() }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SshGrid(remote: SshTerminal, title: String, close: () -> Unit) {
    val scope = rememberCoroutineScope()
    val keyboard = remember { ConsoleKeyboardController() }
    val keys = remember { ConsoleModifierKeys() }
    val visible = WindowInsets.isImeVisible
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    var composing by remember { mutableStateOf("") }
    val sink = remember {
        object : ConsoleInputSink {
            override fun onText(text: String, modifiers: TerminalModifiers) =
                remote.send(scope, TerminalKeyEncoder.text(text, keys.consume(modifiers)))
            override fun onKey(key: TerminalKey, modifiers: TerminalModifiers) =
                remote.send(scope, TerminalKeyEncoder.key(key, keys.consume(modifiers), remote.buffer.applicationCursorKeys))
            override fun onComposingChange(text: String) { composing = text }
        }
    }
    DisposableEffect(remote) {
        onDispose { java.lang.Thread { remote.session.disconnect() }.start() }
    }
    LaunchedEffect(remote) { remote.run(scope) }
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(8.dp)) {
            Text(if (remote.ended) "已断开 · $title" else title, modifier = Modifier.weight(1f), maxLines = 1)
            YiAction(if (remote.ended) "返回" else "断开") { close() }
        }
        ConsoleGrid(ConsoleUiState(connected = remote.ready, frame = remote.frame), composing,
            { cols, rows -> remote.resize(scope, cols, rows) }, close, close,
            Modifier.weight(1f).consoleTextInput(sink, keyboard)
                .pointerInput(keyboard) { detectTapGestures { keyboard.show() } })
        ConsoleKeyBar(modifierKeys = keys, keyboardVisible = visible,
            onKey = { sink.onKey(it, TerminalModifiers.NONE) },
            onText = { sink.onText(it, TerminalModifiers.NONE) },
            onPaste = { scope.launch {
                val clip = clipboard.getClipEntry()?.clipData ?: return@launch
                if (clip.itemCount > 0) remote.send(scope, TerminalKeyEncoder.paste(
                    clip.getItemAt(0).coerceToText(context).toString(), remote.buffer.bracketedPaste))
            } },
            onToggleKeyboard = { if (visible) keyboard.hide() else keyboard.show() })
    }
}

internal val LocalYiConversation = compositionLocalOf<String?> { null }

@Composable
internal fun YiRemoteStatus() {
    val context = LocalContext.current
    val revision by YiConnections.revision.collectAsState()
    val id = LocalYiConversation.current
    val remote = remember(revision, id) { YiConnections.get(context, id) } ?: return
    var online by remember(remote) { mutableStateOf(remote.connected) }
    LaunchedEffect(remote) {
        while (online) { delay(3000); online = remote.connected }
    }
    YiNote(if (online) "SSH  ·  " + remote.target + "   " + remote.directory else "SSH 已离线  ·  请到工作区重连或切回本地")
}

@Composable
internal fun YiApprovalDialog() {
    val request by YiConnections.pending.collectAsState()
    request?.let { item ->
        key(item) {
            YiPanel("确认远程命令", { item.answer.offer(false) }) {
                YiHero(item.target, "仅授权本条命令  ·  输出将返回模型")
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(item.script, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                }
                YiAction("拒绝执行") { item.answer.offer(false) }
                YiPrimary("在这台服务器上执行") { item.answer.offer(true) }
            }
        }
    }
}

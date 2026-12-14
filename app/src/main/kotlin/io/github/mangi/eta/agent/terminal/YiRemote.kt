package io.github.mangi.eta.agent.terminal

import android.content.Context
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.Session
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject

internal fun yiRemoteCommand(directory: String, command: String): String {
    require(directory.startsWith("/") && directory.none { it.isISOControl() })
    require(command.isNotBlank() && command.length <= 16384 &&
        command.none { (it.isISOControl() && it != '\n' && it != '\t') || it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069' })
    return "cd '" + directory.replace("'", "'\\''") + "' || exit 125\n" + command
}

internal class YiApproval(val target: String, val script: String) {
    val answer = ArrayBlockingQueue<Boolean>(1)
}

internal object YiConnections {
    private val live = ConcurrentHashMap<String, YiRemote>()
    val pending = MutableStateFlow<YiApproval?>(null)
    val revision = MutableStateFlow(0)
    private fun prefs(context: Context) = context.getSharedPreferences("yi_ssh", 0)

    @Synchronized fun get(context: Context, id: String?): YiRemote? {
        if (id.isNullOrEmpty()) return null
        return live[id] ?: prefs(context).getString("bound:$id", null)?.let { YiRemote(it, "", null) }
    }

    @Synchronized fun bind(context: Context, id: String, value: YiRemote?) {
        require(id.isNotBlank())
        val previous = live.remove(id)
        previous?.disconnect()
        if (value != null) live[id] = value
        prefs(context).edit().putString("bound:$id", value?.target).apply()
        revision.value++
    }
}

internal class YiRemote(val target: String, val directory: String, private val session: Session?) {
    val connected get() = session?.isConnected == true
    @Volatile private var released = false

    fun disconnect() {
        released = true
        Thread { session?.disconnect() }.start()
    }

    fun execute(tool: String, args: JSONObject, check: () -> Unit): String {
        fun failure(message: String) = JSONObject().put("ok", false).put("code", "SSH_WORKSPACE")
            .put("message", message).toString()
        if (tool != "terminal" || !args.optString("action", "exec").equals("exec", true))
            return failure("SSH 工作区只支持 terminal exec，每次使用独立 shell。")
        if (session == null || !connected || released) return failure("SSH 已断开，请在工作区重连。未在本机执行。")
        val command = args.optString("command")
        val script = runCatching { yiRemoteCommand(directory, command) }.getOrNull()
            ?: return failure("无效目录或命令")
        val approval = YiApproval(target, script)
        if (!YiConnections.pending.compareAndSet(null, approval)) return failure("另有命令等待确认，请逐条提交")
        try {
            val deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(2)
            while (true) {
                check()
                if (released || !connected || System.nanoTime() >= deadline) return failure("连接已关闭或确认超时")
                val answer = approval.answer.poll(120, TimeUnit.MILLISECONDS) ?: continue
                if (!answer) return failure("用户拒绝执行，请停止任务")
                break
            }
        } finally {
            YiConnections.pending.compareAndSet(approval, null)
        }
        check()
        if (released || !connected) return failure("连接已关闭")
        return runCatching {
            yiRunChannel(requireNotNull(session), script, args.optInt("timeout_ms", 30000).coerceIn(1000, 300000), check)
        }.getOrElse {
            check()
            failure("SSH 通道异常或超时，请核实远端状态后再试")
        }
    }
}

internal fun yiRunChannel(session: Session, script: String, timeout: Int, check: () -> Unit): String {
    val channel = session.openChannel("exec") as ChannelExec
    val buffer = ByteArrayOutputStream()
    val sink = object : OutputStream() {
        override fun write(b: Int) { if (buffer.size() < 65537) buffer.write(b) }
        override fun write(b: ByteArray, off: Int, len: Int) {
            buffer.write(b, off, minOf(len, 65537 - buffer.size()))
        }
    }
    try {
        channel.setCommand(script)
        channel.setInputStream(ByteArray(0).inputStream())
        channel.setOutputStream(sink)
        channel.setErrStream(sink)
        val end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeout.toLong())
        check()
        channel.connect(minOf(timeout, 15000))
        while (!channel.isClosed) {
            check()
            if (System.nanoTime() >= end) throw java.io.IOException("SSH timeout")
            Thread.sleep(60)
        }
        val bytes = buffer.toByteArray()
        return JSONObject().put("ok", channel.exitStatus == 0).put("exit_code", channel.exitStatus)
            .put("stdout", String(bytes, 0, minOf(65536, bytes.size), Charsets.UTF_8))
            .put("merged_stderr", true).put("truncated", bytes.size > 65536).put("environment", "ssh").toString()
    } finally {
        channel.disconnect()
    }
}

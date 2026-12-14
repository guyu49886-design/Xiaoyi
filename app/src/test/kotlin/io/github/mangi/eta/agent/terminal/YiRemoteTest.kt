package io.github.mangi.eta.agent.terminal

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import com.jcraft.jsch.JSch
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

class YiRemoteTest {
    @Test fun directoryIsQuotedAndFailureStopsExecution() {
        assertEquals("cd '/a'\\''b' || exit 125\npwd", yiRemoteCommand("/a'b", "pwd"))
        assertTrue(runCatching { yiRemoteCommand("a", "x") }.isFailure)
        assertTrue(runCatching { yiRemoteCommand("/a", "x\u202e") }.isFailure)
    }
    @Test fun offlineDoesNotExecuteOnDevice() {
        val remote = YiRemote("example", "/", null)
        val reply = remote.execute("terminal", JSONObject().put("command", "pwd")) {}
        assertFalse(JSONObject(reply).getBoolean("ok"))
        assertTrue(reply.contains("已断开"))
    }
    @Test fun localFixtureWithConsent() {
        val port = System.getenv("YI_TEST_SSH_PORT")?.toIntOrNull()
        org.junit.Assume.assumeTrue(port != null)
        val client = JSch()
        client.setKnownHosts(System.getenv("YI_TEST_SSH_HOSTS"))
        val session = client.getSession("fixture", "127.0.0.1", port!!)
        session.setConfig("StrictHostKeyChecking", "yes")
        session.setPassword("fixture")
        session.connect(5000)
        try {
            val remote = YiRemote("fixture", "/project", session)
            for (accept in listOf(false, true)) {
                val result = CompletableFuture.supplyAsync {
                    remote.execute("terminal", JSONObject().put("command", "pwd")) {}
                }
                for (i in 1..100) {
                    if (YiConnections.pending.value != null) break
                    Thread.sleep(20)
                }
                val req = requireNotNull(YiConnections.pending.value)
                assertEquals("cd '/project' || exit 125\npwd", req.script)
                req.answer.offer(accept)
                val json = JSONObject(result.get(6, TimeUnit.SECONDS))
                assertEquals(accept, json.getBoolean("ok"))
                if (accept) assertEquals("/project", json.getString("stdout").trim())
            }
        } finally { session.disconnect() }
    }
}

package io.github.mangi.eta.agent.browser

import org.junit.Assert.*
import org.junit.Test

class YiBrowserTest {
    @Test fun inspectOnlyWebPages() {
        assertTrue(canInspectPage("https://example.org/path?q=1"))
        assertTrue(canInspectPage("http://localhost:8080/"))
        listOf("file:///sdcard", "content://test", "javascript:1", "about:blank",
            "https://user@example.org", "https:bad").forEach { assertFalse(canInspectPage(it)) }
    }
}

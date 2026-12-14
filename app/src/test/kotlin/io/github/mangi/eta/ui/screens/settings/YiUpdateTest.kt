package io.github.mangi.eta.ui.screens.settings

import io.github.mangi.eta.data.update.AppUpdateChecker
import org.junit.Assert.*
import org.junit.Test

class YiUpdateTest {
    @Test fun links() {
        assertEquals("https://pan.quark.cn/s/9705e3af06cf", YI_QUARK)
        assertTrue(validQuarkShare(YI_QUARK))
        assertTrue(validQuarkShare("https://pan.quark.cn/s/abc123?pwd=1234"))
        assertFalse(validQuarkShare("http://pan.quark.cn/s/abc123"))
        assertFalse(validQuarkShare("https://pan.quark.cn@fake.org/s/abc123"))
        assertFalse(validQuarkShare("https://pan.quark.cn/s/../x"))
        assertEquals("https://github.com/guyu49886-design/Xiaoyi/releases", AppUpdateChecker.RELEASES)
        assertTrue(AppUpdateChecker.isNewer("v4.0.10", "4.0.3"))
    }
}

package io.github.mangi.eta.ui.screens.terminal

import org.junit.Assert.*
import org.junit.Test

class YiSshTest {
    @Test fun addresses() {
        assertEquals("[::1]:22", sshEndpoint("::1", "22"))
        assertEquals("[demo.example]:2200", sshEndpoint("Demo.Example", "2200"))
        assertNull(sshEndpoint("host", "65536"))
        assertNull(sshEndpoint("host", "0"))
        assertNull(sshEndpoint("host/path", "22"))
    }

    @Test fun fingerprintIsOpenSshFormat() {
        assertEquals("SHA256:ungWv48Bz+pBQUDeXa4iI7ADYaOWF3qctBD/YfIAFa0", sshFingerprint("abc".toByteArray()))
    }
}

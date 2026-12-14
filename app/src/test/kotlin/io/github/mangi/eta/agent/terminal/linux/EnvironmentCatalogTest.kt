package io.github.mangi.eta.agent.terminal.linux

import io.github.mangi.eta.agent.terminal.LinuxDistribution
import org.junit.Assert.*
import org.junit.Test

class EnvironmentCatalogTest {
    @Test fun supportedToolsHaveUniqueMarkersAndRealChecks() {
        val kits = EnvironmentCatalog.kits
        assertEquals(kits.size, kits.distinctBy { it.id }.size)
        assertEquals(kits.size, kits.distinctBy { it.profile.markerName }.size)
        LinuxDistribution.entries.forEach { distribution ->
            val supported = EnvironmentCatalog.available(distribution)
            assertTrue(supported.isNotEmpty())
            val script = EnvironmentCatalog.scanScript(distribution)
            supported.forEach { kit ->
                val spec = kit.profile.spec(distribution)
                assertTrue(spec.packages.isNotEmpty() || !spec.setupScript.isNullOrBlank())
                assertTrue(spec.packages.all { it.matches(Regex("[a-z0-9.+-]+")) })
                assertTrue(script.contains(kit.check(distribution)))
                assertTrue(script.contains("ETA_OK_" + kit.id))
            }
            assertFalse(script.contains(" install "))
        }
    }

    @Test fun incompleteProbeDoesNotEraseState() {
        assertNull(EnvironmentCatalog.parse("ETA_OK_go"))
        assertEquals(setOf("go", "rust"), EnvironmentCatalog.parse("noise\nETA_OK_go\nETA_OK_rust\nETA_SCAN_DONE\n"))
    }

    @Test fun systemPythonIsSeparateFromUv() {
        val debian = EnvironmentCatalog.available(LinuxDistribution.DEBIAN)
        assertTrue(debian.single { it.id == "data" }.check(LinuxDistribution.DEBIAN).startsWith("/usr/bin/python3 -I"))
        assertFalse(EnvironmentCatalog.available(LinuxDistribution.ALPINE).any { it.id == "data" })
    }
}

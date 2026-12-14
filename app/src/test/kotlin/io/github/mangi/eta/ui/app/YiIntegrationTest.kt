package io.github.mangi.eta.ui.app

import android.app.Application
import androidx.compose.ui.graphics.luminance
import io.github.mangi.eta.BuildConfig
import io.github.mangi.eta.agent.runtime.ipc.AgentRuntimeWire
import io.github.mangi.eta.data.model.AppearanceThemePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class YiIntegrationTest {
    @Test fun coexistingAppUsesPrivateIdentity() {
        val id = BuildConfig.APPLICATION_ID
        assertEquals("app.xiaoyi.etayi", id)
        assertEquals(id, io.github.mangi.eta.core.ModuleConfig.ETA_PACKAGE)
        assertEquals("$id.accessibility.health", io.github.mangi.eta.agent.accessibility.AccessibilityProtectionProtocol.HEALTH_AUTHORITY)
        assertEquals("$id.permission.CONTROL_ACCESSIBILITY_PROTECTION", io.github.mangi.eta.agent.accessibility.AccessibilityProtectionProtocol.PERMISSION)
        assertEquals("/data/local/tmp/eta-yi", io.github.mangi.eta.agent.terminal.TerminalRuntime.ROOT_WORKSPACE_PATH)
        assertEquals("Eta yi", RuntimeEnvironment.getApplication().getString(io.github.mangi.eta.R.string.app_name))
    }

    @Test fun runtimeBindsToCurrentApplication() {
        val target = requireNotNull(AgentRuntimeWire.serviceIntent().component)
        assertEquals(BuildConfig.APPLICATION_ID, target.packageName)
        assertEquals("io.github.mangi.eta.agent.runtime.AgentRuntimeService", target.className)
    }

    @Test fun sceneArtworkAndDarkLightPairs() {
        val resources = RuntimeEnvironment.getApplication().resources
        val names = "gpt claude gemini grok deepseek glm qwen kimi wenxin yi".split(" ")
        val ids = names.map { name ->
            val key = "scene_$name"
            val preset = AppearanceThemePreset.fromPersistedValue(key)
            assertEquals(key, preset.persistedValue)
            val colors = requireNotNull(preset.definition())
            assertTrue(colors.lightBackground.luminance() > 0.70f)
            assertTrue(colors.darkBackground.luminance() < 0.09f)
            assertEquals(key, resources.getResourceEntryName(colors.artwork))
            assertTrue(resources.getString(colors.name).isNotBlank())
            colors.artwork
        }
        assertEquals(10, ids.distinct().size)
    }
}

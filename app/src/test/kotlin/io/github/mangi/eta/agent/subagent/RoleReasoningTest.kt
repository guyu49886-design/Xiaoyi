package io.github.mangi.eta.agent.subagent

import io.github.mangi.eta.agent.model.provider.AgentModelClient
import io.github.mangi.eta.data.model.ModelReasoningCapabilities
import io.github.mangi.eta.data.model.ReasoningEffort
import io.github.mangi.eta.data.model.SubagentRole
import io.github.mangi.eta.data.model.SubagentRoleModel
import io.github.mangi.eta.data.model.SubagentSettings
import io.github.mangi.eta.data.repository.RuntimeConfigRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class RoleReasoningTest {
    private val settings = SubagentSettings(reasoningEffort = "low")
    private val developer = SubagentRole.DEVELOPMENT.defaults
    private val caps = ModelReasoningCapabilities(
        supportedEfforts = listOf(ReasoningEffort.LOW, ReasoningEffort.HIGH), canDisable = true,
    )
    private val primary = AgentModelClient.ModelConfig(
        baseUrl = "https://example.invalid", apiKey = "", model = "main", systemPrompt = "",
        reasoningCapabilities = caps, reasoningEffort = ReasoningEffort.HIGH, thinkingEnabled = true,
    )

    @Test fun legacyAndPerRoleRoundTrip() {
        val old = Json.decodeFromString<SubagentSettings>(
            """{"roles":{"development":{"readonly":false,"name":"Dev"}}}"""
        )
        val role = old.roleSettings(SubagentRole.DEVELOPMENT)
        assertNull(role.resolvedReasoningEffort)
        val saved = old.copy(roles = mapOf("development" to role.copy(reasoningEffort = "high")))
        val restored = Json.decodeFromString<SubagentSettings>(Json.encodeToString(saved))
        assertEquals(saved, restored)
        assertNull(restored.roleSettings(SubagentRole.RESEARCH).resolvedReasoningEffort)
    }

    @Test fun explicitAutoOffAndUnknown() {
        fun resolve(value: String?) = RuntimeConfigRepository.resolveSubagentModelConfig(
            primary, settings, role = developer.copy(reasoningEffort = value),
        ) { null }
        assertEquals(ReasoningEffort.LOW, resolve(null).reasoningEffort)
        assertEquals(ReasoningEffort.LOW, resolve("future").reasoningEffort)
        assertEquals(ReasoningEffort.HIGH, resolve("high").reasoningEffort)
        assertEquals(ReasoningEffort.DEFAULT, resolve("default").reasoningEffort)
        assertFalse(resolve("off").thinkingEnabled)
    }

    @Test fun parentOverrideAndForkIsolation() {
        val parent = developer.copy(model = SubagentRoleModel.PARENT)
        fun resolve(value: String?, fork: Boolean = false) = RuntimeConfigRepository.resolveSubagentModelConfig(
            primary, settings.copy(modelId = "worker"), fork, parent.copy(reasoningEffort = value),
        ) { error("Must stay on parent") }
        assertSame(primary, resolve(null))
        assertFalse(resolve("off").thinkingEnabled)
        assertSame(primary, resolve("off", true))
        assertTrue(primary.thinkingEnabled)
    }

    @Test fun unavailablePreferredModelUsesFallbackCapabilities() {
        val role = developer.copy(model = SubagentRoleModel.PREFERRED, modelId = "missing")
        val ids = mutableListOf<String>()
        fun resolve(value: String) = RuntimeConfigRepository.resolveSubagentModelConfig(
            primary.copy(reasoningCapabilities = caps.copy(mandatory = true)),
            settings.copy(modelId = "worker"), role = role.copy(reasoningEffort = value),
        ) { ids.add(it); null }
        assertEquals(ReasoningEffort.HIGH, resolve("max").reasoningEffort)
        assertEquals(listOf("missing", "worker"), ids)
        assertTrue(resolve("off").thinkingEnabled)
    }
}

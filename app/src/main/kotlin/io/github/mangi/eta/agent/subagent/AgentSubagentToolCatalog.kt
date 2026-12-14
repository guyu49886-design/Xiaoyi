package io.github.mangi.eta.agent.subagent

import io.github.mangi.eta.agent.model.catalog.AgentToolSchema
import io.github.mangi.eta.data.model.SubagentRole
import io.github.mangi.eta.data.model.SubagentSettings
import org.json.JSONArray
import org.json.JSONObject

/**
 * 声明给主 Agent 的同构 `subagent` 委派工具 Schema。
 *
 * 角色用于新建独立任务；普通子分身通过 `readonly` 和 `fork` 控制权限与上下文继承。
 */
internal object AgentSubagentToolCatalog {
    const val TOOL_NAME = "subagent"
    /** 保留历史工具名常量仅用于旧会话日志摘要兼容渲染，不再向模型发布该工具。 */
    const val LEGACY_PROFILE_TOOL_NAME = "subagent_profile"

    val names = setOf(TOOL_NAME)

    fun appendSchemas(tools: JSONArray, settings: SubagentSettings) {
        tools.put(schema(settings))
    }

    fun schema(settings: SubagentSettings = SubagentSettings()): JSONObject {
        val description = "派发独立子智能体执行聚焦子任务并返回汇总结果，将冗长的中间工具输出隔离在子上下文之外。" +
            "互不依赖的多个子任务可在同一轮并行调用。readonly=true 启用只读沙箱，适合多源检索与取证；" +
            "fork=true 继承当前会话已完成轮次并复用前缀缓存，fork=false 以干净上下文启动。"
        val properties = JSONObject()
            .put(
                "description",
                JSONObject()
                    .put("type", "string")
                    .put("minLength", 1)
                    .put("maxLength", 120)
                    .put("description", "展示在时间线上的简短任务标题（3–8 字，使用用户语言）。"),
            )
            .put(
                "name",
                JSONObject()
                    .put("type", "string")
                    .put("maxLength", 32)
                    .put(
                        "description",
                        "可选的语义化短名，在当前会话内唯一：1–32 位小写字母、数字或连字符，以小写字母开头（如 \"crash-log\"、\"ui-fixer\"），不能为 \"lead\"；省略时默认 \"agent-1\"、\"agent-2\"。",
                    ),
            )
            .put(
                "prompt",
                JSONObject()
                    .put("type", "string")
                    .put("minLength", 1)
                    .put("maxLength", 24_000)
                    .put("description", "交给子智能体的任务指令：fork=false 时写清目标、路径、范围与验收标准；fork=true 或使用 resume 时只写增量指令。"),
            )
            .put(
                "readonly",
                JSONObject()
                    .put("type", "boolean")
                    .put(
                        "description",
                        "可选（默认 false）。设为 true 启用执行器级只读沙箱，阻止文件写入、终端执行、设备修改与屏幕手势，适合纯调研与取证。",
                    ),
            )
            .put(
                "fork",
                JSONObject()
                    .put("type", "boolean")
                    .put(
                        "description",
                        "可选（默认 false）。设为 true 时继承当前会话截至本轮前已完成的全部轮次并复用缓存；不可与 resume 同时使用。",
                    ),
            )
            .put(
                "resume",
                JSONObject()
                    .put("type", "string")
                    .put("maxLength", 64)
                    .put(
                        "description",
                        "可选，传入当前会话先前返回的 subagent_id（如 \"crash-log\" 或 \"agent-1\"）以续接其上下文。",
                    ),
            )
        val roles = SubagentRole.entries.mapNotNull { role ->
            val configured = settings.roleSettings(role)
            if (configured.enabled) role to configured else null
        }
        if (roles.isNotEmpty()) {
            val roleDescriptions = roles.joinToString("\n") { (role, configured) ->
                "${role.id} — ${configured.name ?: role.title}: ${configured.mission ?: role.mission}"
            }
            properties.put(
                "role",
                JSONObject()
                    .put("type", "string")
                    .put("enum", JSONArray(roles.map { (role, _) -> role.id }))
                    .put("description", "Optional role for a new independent task. Omit with fork or resume.\n$roleDescriptions"),
            )
        }
        val parameters = JSONObject()
            .put("type", "object")
            .put("properties", properties)
            .put("required", JSONArray(listOf("description", "prompt")))
            .put("additionalProperties", false)
        return AgentToolSchema.function(
            name = TOOL_NAME,
            description = description,
            parameters = parameters,
        )
    }
}

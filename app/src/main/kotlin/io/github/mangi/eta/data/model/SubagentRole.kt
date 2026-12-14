package io.github.mangi.eta.data.model

import androidx.annotation.StringRes
import io.github.mangi.eta.R
import io.github.mangi.eta.core.AppStrings
import kotlinx.serialization.Serializable

@Serializable
internal data class SubagentRoleSettings(
    val name: String? = null,
    val mission: String? = null,
    val enabled: Boolean = true,
    val readonly: Boolean,
    val model: SubagentRoleModel = SubagentRoleModel.DEFAULT,
    val modelId: String? = null,
    // null inherits the route, "default" explicitly delegates to the model.
    val reasoningEffort: String? = null,
) {
    val resolvedReasoningEffort: ReasoningEffort?
        get() = ReasoningEffort.fromWireValue(reasoningEffort)

    companion object {
        const val MAX_NAME_LENGTH = 48
        const val MAX_MISSION_LENGTH = 1000
    }
}

@Serializable
internal enum class SubagentRoleModel {
    DEFAULT,
    PARENT,
    PREFERRED,
}

internal enum class SubagentRole(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val missionRes: Int,
    private val fallbackTitle: String,
    private val fallbackMission: String,
    readonly: Boolean = true,
) {
    DESIGN(
        "design", R.string.subagent_role_design, R.string.subagent_role_design_mission,
        "Designer", "Work through interactions, accessibility, and the visual direction.",
    ),
    PRODUCT(
        "product", R.string.subagent_role_product, R.string.subagent_role_product_mission,
        "Product manager", "Define scope, priorities, acceptance criteria, and handoffs.",
    ),
    DEVELOPMENT(
        "development", R.string.subagent_role_development, R.string.subagent_role_development_mission,
        "Developer", "Implement the requested change and verify the result.", readonly = false,
    ),
    RESEARCH(
        "research", R.string.subagent_role_research, R.string.subagent_role_research_mission,
        "Researcher", "Investigate facts, compare options, and cite evidence.",
    ),
    OPERATIONS(
        "operations", R.string.subagent_role_operations, R.string.subagent_role_operations_mission,
        "Operations", "Inspect service health, configurations, and diagnostics.",
    ),
    PLANNING(
        "planning", R.string.subagent_role_planning, R.string.subagent_role_planning_mission,
        "Planner", "Break work into actionable steps and identify dependencies.",
    ),
    REVIEW(
        "review", R.string.subagent_role_review, R.string.subagent_role_review_mission,
        "Reviewer", "Check the deliverable against the acceptance criteria and report gaps.",
    );

    val defaults = SubagentRoleSettings(readonly = readonly)
    val title: String get() = AppStrings.get(titleRes, fallbackTitle)
    val mission: String get() = AppStrings.get(missionRes, fallbackMission)
}

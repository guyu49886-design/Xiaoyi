package io.github.mangi.eta.ui.screens.subagent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mangi.eta.R
import io.github.mangi.eta.data.model.ReasoningEffort
import io.github.mangi.eta.data.model.SubagentSettings
import io.github.mangi.eta.data.model.ProviderSetting
import io.github.mangi.eta.data.model.enabledModel
import io.github.mangi.eta.data.model.SubagentRole
import io.github.mangi.eta.data.model.SubagentRoleModel
import io.github.mangi.eta.data.model.SubagentRoleSettings
import io.github.mangi.eta.data.repository.ProviderRepository
import io.github.mangi.eta.data.repository.RuntimeConfigRepository
import io.github.mangi.eta.ui.components.FooterHint
import io.github.mangi.eta.ui.components.OptionalModelPickerContent
import io.github.mangi.eta.ui.components.ScaffoldPage
import io.github.mangi.eta.ui.components.SettingsTextField
import io.github.mangi.eta.ui.components.TopBarActionButton
import io.github.mangi.eta.ui.components.currentGlassOverlayBackdrop
import io.github.mangi.eta.ui.model.AgentModelPickerUiState
import io.github.mangi.eta.ui.model.AgentModelPickerProjector
import java.io.IOException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
internal fun SubagentRoleEditorScreen(roleId: String, onBack: () -> Unit) {
    val role = SubagentRole.entries.firstOrNull { it.id == roleId }
    val settings by RuntimeConfigRepository.subagentSettingsFlow().collectAsStateWithLifecycle(initialValue = null)
    val saved = role?.let { settings?.roleSettings(it) }
    if (role == null || saved == null) {
        ScaffoldPage(title = stringResource(R.string.subagent_roles_title), onBack = onBack) {}
        return
    }
    val providers by ProviderRepository.providersFlow().collectAsStateWithLifecycle(initialValue = emptyList())
    val pickerState = remember(providers) { AgentModelPickerProjector.project(providers, null, null) }
    val primaryId by RuntimeConfigRepository.selectedModelIdFlow().collectAsStateWithLifecycle(initialValue = null)
    SubagentRoleEditor(role, saved, pickerState, providers, primaryId, settings ?: return, onBack)
}

@Composable
private fun SubagentRoleEditor(
    role: SubagentRole,
    saved: SubagentRoleSettings,
    pickerState: AgentModelPickerUiState,
    providers: List<ProviderSetting>,
    primaryId: String?,
    settings: SubagentSettings,
    onBack: () -> Unit,
) {
    val defaultName = stringResource(role.titleRes)
    val defaultMission = stringResource(role.missionRes)
    var editedName by rememberSaveable(role.id) { mutableStateOf(saved.name) }
    var editedMission by rememberSaveable(role.id) { mutableStateOf(saved.mission) }
    val name = editedName ?: defaultName
    val mission = editedMission ?: defaultMission
    var enabled by rememberSaveable(role.id) { mutableStateOf(saved.enabled) }
    var readonly by rememberSaveable(role.id) { mutableStateOf(saved.readonly) }
    var model by rememberSaveable(role.id) { mutableStateOf(saved.model) }
    var modelId by rememberSaveable(role.id) { mutableStateOf(saved.modelId) }
    var effortValue by rememberSaveable(role.id) { mutableStateOf(saved.reasoningEffort) }
    val selected = ReasoningEffort.fromWireValue(effortValue)
    val parent = model == SubagentRoleModel.PARENT
    val target = remember(providers, model, modelId, settings.modelId, primaryId) {
        val preferred = if (model == SubagentRoleModel.PREFERRED) providers.enabledModel(modelId) else null
        val secondary = if (parent) null else providers.enabledModel(settings.modelId)
        preferred ?: secondary ?: providers.enabledModel(primaryId)
    }
    val capabilities = remember(target) {
        target?.let { RuntimeConfigRepository.reasoningCapabilities(it.provider, it.model) }
    }
    // Keep preferences across temporary model outages, and allow clearing them.
    val options = (listOf<ReasoningEffort?>(null) + capabilities?.selectableEfforts.orEmpty() +
        listOfNotNull(selected)).distinct()
    val inherited = if (parent) null else settings.resolvedReasoningEffort
    val requested = selected ?: inherited
    val effective = requested?.let { capabilities?.normalize(it) }
    var showModelPicker by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val canSave = !saving && name.isNotBlank() && mission.isNotBlank() &&
        name.trim().length <= SubagentRoleSettings.MAX_NAME_LENGTH &&
        mission.trim().length <= SubagentRoleSettings.MAX_MISSION_LENGTH &&
        (model != SubagentRoleModel.PREFERRED || !modelId.isNullOrBlank())
    val modelName = pickerState.providerGroups.asSequence().flatMap { it.models.asSequence() }
        .firstOrNull { it.id == modelId }?.displayName
    val inheritLabel = stringResource(R.string.subagent_role_inherit_default)

    ScaffoldPage(
        title = defaultName,
        onBack = { if (!saving) onBack() },
        modifier = Modifier.imePadding(),
        actions = {
            TopBarActionButton(
                icon = MiuixIcons.Symbol.Ok,
                contentDescription = stringResource(R.string.action_save),
                enabled = canSave,
                onClick = {
                    val edited = SubagentRoleSettings(
                        name = name.trim().takeUnless { it == defaultName },
                        mission = mission.trim().takeUnless { it == defaultMission },
                        enabled = enabled,
                        readonly = readonly,
                        model = model,
                        reasoningEffort = selected?.wireValue,
                        modelId = modelId.takeIf { model == SubagentRoleModel.PREFERRED },
                    )
                    saving = true
                    saveFailed = false
                    scope.launch {
                        try {
                            RuntimeConfigRepository.updateSubagentSettings { settings ->
                                val roles = if (edited == role.defaults) settings.roles - role.id
                                else settings.roles + (role.id to edited)
                                settings.copy(roles = roles)
                            }
                            onBack()
                        } catch (_: IOException) {
                            saveFailed = true
                        } finally {
                            saving = false
                        }
                    }
                },
            )
        },
        overlay = {
            GlassBottomSheet(
                show = showModelPicker,
                backdrop = currentGlassOverlayBackdrop(),
                progressiveBlur = false,
                title = stringResource(R.string.subagent_role_model_preferred),
                onDismissRequest = { showModelPicker = false },
                insideMargin = DpSize(0.dp, 0.dp),
            ) { _ ->
                OptionalModelPickerContent(
                    pickerState = pickerState,
                    selectedSecondaryModelId = modelId,
                    followTitle = inheritLabel,
                    followSubtitle = stringResource(R.string.subagent_role_model_hint),
                    onSelectModel = {
                        modelId = it
                        model = if (it == null) SubagentRoleModel.DEFAULT else SubagentRoleModel.PREFERRED
                        showModelPicker = false
                    },
                )
            }
        },
    ) {
        item(key = "identity") {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsTextField(
                    label = stringResource(R.string.subagent_role_name),
                    value = name,
                    enabled = !saving,
                    inputTransformation = null,
                    onChange = { editedName = it.takeUnless { value -> value == defaultName } },
                )
                SettingsTextField(
                    label = stringResource(R.string.subagent_role_mission),
                    value = mission,
                    singleLine = false,
                    enabled = !saving,
                    onChange = { editedMission = it.takeUnless { value -> value == defaultMission } },
                )
            }
            if (name.trim().length > SubagentRoleSettings.MAX_NAME_LENGTH ||
                mission.trim().length > SubagentRoleSettings.MAX_MISSION_LENGTH
            ) {
                FooterHint(text = stringResource(
                    R.string.subagent_role_length_hint,
                    SubagentRoleSettings.MAX_NAME_LENGTH,
                    SubagentRoleSettings.MAX_MISSION_LENGTH,
                ))
            }
        }
        item(key = "routing") {
            Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                SwitchPreference(
                    title = stringResource(R.string.subagent_role_routing),
                    summary = stringResource(R.string.subagent_role_routing_hint),
                    checked = enabled,
                    enabled = !saving,
                    onCheckedChange = { enabled = it },
                )
                GlassDropdownPreference(
                    title = stringResource(R.string.subagent_role_mode),
                    items = listOf(
                        stringResource(R.string.subagent_role_mode_readonly),
                        stringResource(R.string.subagent_role_mode_execute),
                    ),
                    selectedIndex = if (readonly) 0 else 1,
                    backdrop = currentGlassOverlayBackdrop(),
                    enabled = !saving,
                    onSelectedIndexChange = { readonly = it == 0 },
                )
            }
        }
        item(key = "model") {
            Card(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                GlassDropdownPreference(
                    title = stringResource(R.string.subagent_settings_model),
                    items = listOf(
                        inheritLabel,
                        stringResource(R.string.subagent_settings_follow_primary),
                        stringResource(R.string.subagent_role_model_preferred),
                    ),
                    selectedIndex = model.ordinal,
                    backdrop = currentGlassOverlayBackdrop(),
                    enabled = !saving,
                    onSelectedIndexChange = { index ->
                        val next = SubagentRoleModel.entries.getOrNull(index) ?: return@GlassDropdownPreference
                        if (next == SubagentRoleModel.PREFERRED && modelId == null) showModelPicker = true
                        else model = next
                    },
                )
                if (model == SubagentRoleModel.PREFERRED) {
                    ArrowPreference(
                        title = stringResource(R.string.subagent_role_model_preferred),
                        summary = modelName ?: stringResource(R.string.subagent_role_model_unavailable),
                        enabled = !saving,
                        onClick = { showModelPicker = true },
                    )
                }
                val follow = stringResource(
                    if (parent) R.string.subagent_settings_follow_primary else R.string.role_effort_follow
                )
                GlassDropdownPreference(
                    title = stringResource(R.string.subagent_settings_reasoning),
                    items = options.map { it?.let { value -> roleEffortLabel(value) } ?: follow },
                    selectedIndex = options.indexOf(selected),
                    enabled = !saving && options.size > 1,
                    backdrop = currentGlassOverlayBackdrop(),
                    onSelectedIndexChange = { effortValue = options[it]?.wireValue },
                )
            }
            val preview = when {
                capabilities == null -> stringResource(R.string.role_effort_unavailable)
                effective != null && effective != requested ->
                    stringResource(R.string.role_effort_adjusted, roleEffortLabel(effective))
                effective != null -> roleEffortLabel(effective)
                else -> stringResource(R.string.role_effort_inherited)
            }
            FooterHint(text = listOfNotNull(target?.model?.displayName, preview).joinToString(" · "))
            if (model == SubagentRoleModel.PREFERRED) {
                FooterHint(text = stringResource(R.string.subagent_role_model_hint))
            }
        }
        item(key = "reset") {
            TextButton(
                text = stringResource(R.string.subagent_role_reset),
                enabled = !saving,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                onClick = {
                    editedName = null
                    editedMission = null
                    enabled = role.defaults.enabled
                    readonly = role.defaults.readonly
                    model = role.defaults.model
                    modelId = null
                    effortValue = null
                },
            )
            if (saveFailed) FooterHint(text = stringResource(R.string.subagent_role_save_failed))
        }
    }
}

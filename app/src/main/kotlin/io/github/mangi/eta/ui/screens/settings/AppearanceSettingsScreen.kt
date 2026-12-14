package io.github.mangi.eta.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.mangi.eta.R
import io.github.mangi.eta.data.model.AppearanceAccentColor
import io.github.mangi.eta.data.model.AppearancePaletteStyle
import io.github.mangi.eta.data.model.AppearanceSettings
import io.github.mangi.eta.data.model.AppearanceThemePreset
import io.github.mangi.eta.data.model.AppearanceThemeMode
import io.github.mangi.eta.data.model.MAX_APPEARANCE_DENSITY_SCALE
import io.github.mangi.eta.data.model.MIN_APPEARANCE_DENSITY_SCALE
import io.github.mangi.eta.data.model.normalizeAppearanceDensityScale
import io.github.mangi.eta.data.repository.AppearanceSettingsRepository
import io.github.mangi.eta.ui.app.definition
import io.github.mangi.eta.ui.app.LocalAppearanceSettings
import io.github.mangi.eta.ui.app.LocalResolvedDarkMode
import io.github.mangi.eta.ui.app.rememberAppearanceThemeColors
import io.github.mangi.eta.ui.components.DialogActions
import io.github.mangi.eta.ui.components.ScaffoldPage
import io.github.mangi.eta.ui.components.currentGlassOverlayBackdrop
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val MIN_DENSITY_PERCENT = (MIN_APPEARANCE_DENSITY_SCALE * 100f)
private const val MAX_DENSITY_PERCENT = (MAX_APPEARANCE_DENSITY_SCALE * 100f)
private val DENSITY_KEY_POINTS = listOf(80f, 90f, 100f, 110f)
private val DEFAULT_ILLUSTRATION_GRADIENT = listOf(Color(0xFF406EFF), Color(0xFF55B9FA))
private val PREVIEW_WIDE_MIN_WIDTH = 560.dp

@Composable
internal fun AppearanceSettingsScreen(onBack: () -> Unit) {
    val appearance = LocalAppearanceSettings.current
    val isDark = LocalResolvedDarkMode.current
    val isBlurSupported = isRuntimeShaderSupported()
    val coroutineScope = rememberCoroutineScope()

    var densityScaleDraft by remember {
        mutableFloatStateOf((appearance.densityScale * 100f).roundToInt().toFloat())
    }
    var showDensityScaleDialog by remember { mutableStateOf(false) }
    val densityScaleTextState = rememberTextFieldState()

    LaunchedEffect(appearance.densityScale) {
        densityScaleDraft = (appearance.densityScale * 100f).roundToInt().toFloat()
    }

    fun update(transform: (AppearanceSettings) -> AppearanceSettings) {
        coroutineScope.launch {
            AppearanceSettingsRepository.update(transform)
        }
    }

    fun commitDensityScale(percent: Float) {
        val clampedPercent = percent.roundToInt().coerceIn(
            MIN_DENSITY_PERCENT.roundToInt(),
            MAX_DENSITY_PERCENT.roundToInt(),
        )
        val normalizedScale = normalizeAppearanceDensityScale(clampedPercent / 100f)
        densityScaleDraft = (normalizedScale * 100f).roundToInt().toFloat()
        update { current -> current.copy(densityScale = normalizedScale) }
    }

    fun openDensityScaleDialog() {
        densityScaleTextState.setTextAndPlaceCursorAtEnd(densityScaleDraft.roundToInt().toString())
        showDensityScaleDialog = true
    }

    val paletteStyles = AppearancePaletteStyle.entries
    val paletteLabels = listOf(
        stringResource(R.string.appearance_palette_tonal_spot),
        stringResource(R.string.appearance_palette_neutral),
        stringResource(R.string.appearance_palette_vibrant),
        stringResource(R.string.appearance_palette_expressive),
        stringResource(R.string.appearance_palette_rainbow),
        stringResource(R.string.appearance_palette_fruit_salad),
        stringResource(R.string.appearance_palette_monochrome),
        stringResource(R.string.appearance_palette_fidelity),
        stringResource(R.string.appearance_palette_content),
        stringResource(R.string.appearance_palette_cmf),
    )
    val accentColors = AppearanceAccentColor.entries
    val accentLabels = listOf(
        stringResource(R.string.appearance_accent_system),
        stringResource(R.string.appearance_accent_blue),
        stringResource(R.string.appearance_accent_purple),
        stringResource(R.string.appearance_accent_pink),
        stringResource(R.string.appearance_accent_red),
        stringResource(R.string.appearance_accent_orange),
        stringResource(R.string.appearance_accent_yellow),
        stringResource(R.string.appearance_accent_green),
        stringResource(R.string.appearance_accent_teal),
    )

    ScaffoldPage(
        title = stringResource(R.string.appearance_title),
        onBack = onBack,
        overlay = {
            DensityScaleDialog(
                show = showDensityScaleDialog,
                textState = densityScaleTextState,
                currentPercent = { densityScaleDraft },
                onDismiss = { showDensityScaleDialog = false },
                onConfirm = { percent ->
                    commitDensityScale(percent)
                    showDensityScaleDialog = false
                },
            )
        },
    ) {
        item(key = "appearance_preset") {
            SmallTitle(text = stringResource(R.string.appearance_preset_title))
            Column(Modifier.padding(horizontal = 12.dp).selectableGroup()) {
                PresetCard(
                    preset = AppearanceThemePreset.DEFAULT,
                    selected = appearance.themePreset == AppearanceThemePreset.DEFAULT,
                    onClick = { update { it.copy(themePreset = AppearanceThemePreset.DEFAULT) } },
                )
                Spacer(Modifier.height(8.dp))
                AppearanceThemePreset.entries.drop(1).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { preset ->
                            PresetCard(
                                preset = preset,
                                selected = appearance.themePreset == preset,
                                onClick = { update { it.copy(themePreset = preset) } },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        item(key = "appearance_preview") {
            // 双栏设置右侧详情窗格在中等平板上可能窄于 560.dp，按实际容器宽度决定插画比例而非全局窗口宽度。
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWideContainer = maxWidth >= PREVIEW_WIDE_MIN_WIDTH
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 12.dp)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ThemeModePreview(
                        title = stringResource(R.string.appearance_theme_light),
                        appearance = appearance,
                        dark = false,
                        wide = isWideContainer,
                        isSelected = !isDark,
                        onClick = { update { current -> current.copy(themeMode = AppearanceThemeMode.LIGHT) } },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeModePreview(
                        title = stringResource(R.string.appearance_theme_dark),
                        appearance = appearance,
                        dark = true,
                        wide = isWideContainer,
                        isSelected = isDark,
                        onClick = { update { current -> current.copy(themeMode = AppearanceThemeMode.DARK) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "appearance_color") {
            val backdrop = currentGlassOverlayBackdrop()
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                SwitchPreference(
                    title = stringResource(R.string.appearance_theme_system),
                    checked = appearance.themeMode == AppearanceThemeMode.SYSTEM,
                    onCheckedChange = { followSystem ->
                        val nextMode = when {
                            followSystem -> AppearanceThemeMode.SYSTEM
                            isDark -> AppearanceThemeMode.DARK
                            else -> AppearanceThemeMode.LIGHT
                        }
                        update { current -> current.copy(themeMode = nextMode) }
                    },
                )
                SwitchPreference(
                    title = stringResource(R.string.appearance_monet),
                    summary = if (appearance.themePreset != AppearanceThemePreset.DEFAULT) stringResource(R.string.appearance_preset_active) else null,
                    enabled = appearance.themePreset == AppearanceThemePreset.DEFAULT,
                    checked = appearance.monetEnabled,
                    onCheckedChange = { enabled ->
                        update { current -> current.copy(monetEnabled = enabled) }
                    },
                )
                AnimatedVisibility(
                    visible = appearance.monetEnabled || appearance.themePreset != AppearanceThemePreset.DEFAULT,
                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                ) {
                    Column {
                        GlassDropdownPreference(
                            enabled = appearance.themePreset == AppearanceThemePreset.DEFAULT,
                            title = stringResource(R.string.appearance_palette_style),
                            items = paletteLabels,
                            selectedIndex = appearance.paletteStyle.ordinal,
                            backdrop = backdrop,
                            onSelectedIndexChange = { index ->
                                paletteStyles.getOrNull(index)?.let { style ->
                                    update { current -> current.copy(paletteStyle = style) }
                                }
                            },
                        )
                        GlassDropdownPreference(
                            enabled = appearance.themePreset == AppearanceThemePreset.DEFAULT,
                            title = stringResource(R.string.appearance_accent_color),
                            items = accentLabels,
                            selectedIndex = appearance.accentColor.ordinal,
                            backdrop = backdrop,
                            onSelectedIndexChange = { index ->
                                accentColors.getOrNull(index)?.let { accent ->
                                    update { current -> current.copy(accentColor = accent) }
                                }
                            },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.appearance_pure_black),
                            summary = stringResource(R.string.appearance_pure_black_summary),
                            checked = appearance.pureBlackEnabled,
                            onCheckedChange = { enabled ->
                                update { current -> current.copy(pureBlackEnabled = enabled) }
                            },
                        )
                    }
                }
            }
        }

        item(key = "appearance_interface") {
            SmallTitle(text = stringResource(R.string.appearance_group_interface))
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                SwitchPreference(
                    title = stringResource(R.string.appearance_blur),
                    summary = stringResource(R.string.appearance_blur_summary),
                    checked = appearance.progressiveBlurEnabled && isBlurSupported,
                    enabled = isBlurSupported,
                    onCheckedChange = { enabled ->
                        update { current -> current.copy(progressiveBlurEnabled = enabled) }
                    },
                )
                ArrowPreference(
                    title = stringResource(R.string.appearance_density_scale),
                    summary = stringResource(R.string.appearance_density_scale_summary),
                    endActions = {
                        Text(
                            text = formatDensityScalePercent(densityScaleDraft),
                            fontSize = MiuixTheme.textStyles.body2.fontSize,
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        )
                    },
                    bottomAction = {
                        // 拖动中只更新页内草稿，松手后再提交持久化，避免滑动期间高频触发全局密度重组。
                        Slider(
                            value = densityScaleDraft.coerceIn(MIN_DENSITY_PERCENT, MAX_DENSITY_PERCENT),
                            onValueChange = { value -> densityScaleDraft = value },
                            modifier = Modifier.fillMaxWidth(),
                            valueRange = MIN_DENSITY_PERCENT..MAX_DENSITY_PERCENT,
                            onValueChangeFinished = { commitDensityScale(densityScaleDraft) },
                            showKeyPoints = true,
                            keyPoints = DENSITY_KEY_POINTS,
                            magnetThreshold = 0.01f,
                            hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                        )
                    },
                    onClick = ::openDensityScaleDialog,
                    holdDownState = showDensityScaleDialog,
                )
            }
        }

        item(key = "appearance_navigation") {
            SmallTitle(text = stringResource(R.string.appearance_group_navigation))
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                SwitchPreference(
                    title = stringResource(R.string.appearance_swipe_dismiss),
                    summary = stringResource(R.string.appearance_swipe_dismiss_summary),
                    checked = appearance.swipeDismissEnabled,
                    onCheckedChange = { enabled ->
                        update { current -> current.copy(swipeDismissEnabled = enabled) }
                    },
                )
                SwitchPreference(
                    title = stringResource(R.string.appearance_predictive_back),
                    summary = stringResource(R.string.appearance_predictive_back_summary),
                    checked = appearance.predictiveBackEnabled,
                    onCheckedChange = { enabled ->
                        update { current -> current.copy(predictiveBackEnabled = enabled) }
                    },
                )
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: AppearanceThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    painter: Painter? = null,
) {
    val definition = preset.definition()
    val name = stringResource(definition?.name ?: R.string.appearance_preset_default)
    val night = io.github.mangi.eta.ui.app.LocalResolvedDarkMode.current
    val c = MiuixTheme.colorScheme
    val edge = if (selected) c.primary else c.outline.copy(alpha=.36f)
    val shape=RoundedCornerShape(20.dp)
    Box(modifier.fillMaxWidth().clip(shape).background(c.surface)
        .border(if(selected) 2.dp else 1.dp,edge,shape)
        .selectable(selected=selected,role=Role.RadioButton,onClick=onClick)) {
        if(definition==null) {
            Text(name,color=c.onSurface,modifier=Modifier.padding(15.dp))
        } else {
            Box(Modifier.fillMaxWidth().height(176.dp)) {
                io.github.mangi.eta.ui.app.SceneSky(definition,night,Modifier.matchParentSize())
                Image(painter ?: androidx.compose.ui.res.painterResource(definition.artwork),null,
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().height(139.dp))
                val tint=if(night) definition.darkBackground else definition.lightBackground
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(tint.copy(alpha=0f),tint,tint))).padding(start=12.dp,top=18.dp,bottom=10.dp)) {
                    Text(name.substringBefore(" · "),fontWeight=FontWeight.Bold,
                        color=if(night) Color.White else definition.darkBackground,style=MiuixTheme.textStyles.body2)
                    if(name.contains(" · ")) Text(name.substringAfter(" · "),
                        color=if(night) definition.previewAccent else definition.seed, style=MiuixTheme.textStyles.footnote1)
                }
            }
        }
        if(selected) Text("✓",color=c.onPrimary,modifier=Modifier.align(Alignment.TopEnd).padding(8.dp)
            .background(c.primary,RoundedCornerShape(15.dp)).padding(horizontal=7.dp,vertical=2.dp))
    }
}

@Composable
private fun DensityScaleDialog(
    show: Boolean,
    textState: TextFieldState,
    currentPercent: () -> Float,
    onDismiss: () -> Unit,
    onConfirm: (Float) -> Unit,
) {
    GlassDialog(
        show = show,
        backdrop = currentGlassOverlayBackdrop(),
        title = stringResource(R.string.appearance_density_scale),
        summary = stringResource(R.string.appearance_density_scale_summary),
        onDismissRequest = onDismiss,
    ) {
        GlassTextField(
            state = textState,
            modifier = Modifier.fillMaxWidth(),
            inputTransformation = DigitsOnlyTransformation.maxLengthReject(3),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            trailingIcon = {
                Text(
                    text = "%",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                )
            },
        )
        Spacer(Modifier.height(12.dp))
        DialogActions(
            confirmText = stringResource(R.string.action_confirm),
            onCancel = onDismiss,
            onConfirm = {
                val percent = textState.text.toString().toIntOrNull()?.toFloat() ?: currentPercent()
                onConfirm(percent)
            },
        )
    }
}

@Composable
private fun ThemeModePreview(
    title: String,
    appearance: AppearanceSettings,
    dark: Boolean,
    wide: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MiuixTheme.colorScheme.primary
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) primaryColor else primaryColor.copy(alpha = 0f),
        animationSpec = tween(durationMillis = 180),
        label = "themePreviewBorder",
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) primaryColor else MiuixTheme.colorScheme.onSurfaceSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "themePreviewLabel",
    )
    Card(
        modifier = modifier.semantics(mergeDescendants = true) {
            role = Role.RadioButton
            selected = isSelected
        },
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(vertical = 6.dp),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .squircleBorder(
                    width = 3.dp,
                    color = borderColor,
                    cornerRadius = 26.dp,
                )
                .padding(6.dp),
        ) {
            val monetColors = if (appearance.monetEnabled || appearance.themePreset.definition() != null) {
                rememberAppearanceThemeColors(appearance = appearance, isDark = dark)
            } else {
                null
            }
            val selectedScene = appearance.themePreset.definition()
            if (selectedScene != null) {
                Box(Modifier.fillMaxWidth().aspectRatio(if(wide) 2f else 1f).squircleClip(20.dp)) {
                    io.github.mangi.eta.ui.app.SceneSky(selectedScene,dark,Modifier.matchParentSize())
                    Image(androidx.compose.ui.res.painterResource(selectedScene.artwork),null,
                        Modifier.align(Alignment.BottomEnd).fillMaxSize(.94f))
                }
            } else ThemeModeIllustration(
                dark = dark,
                wide = wide,
                monetColors = monetColors,
            )
        }
        Text(
            text = title,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            color = labelColor,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ThemeModeIllustration(
    dark: Boolean,
    wide: Boolean,
    monetColors: Colors?,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(if (wide) 2f else 1f)
            .squircleClip(20.dp),
    ) {
        if (monetColors != null) {
            drawRect(color = monetColors.background)
        } else {
            drawRect(brush = Brush.verticalGradient(DEFAULT_ILLUSTRATION_GRADIENT))
        }
        val illustrationWidth = size.width * if (wide) 0.7f else 1f
        val start = (size.width - illustrationWidth) / 2f
        val unitX = illustrationWidth / 680f
        val unitY = size.height / 680f
        val cornerUnit = minOf(unitX, unitY)
        val defaultPanelColor = if (dark) Color.Black.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.2f)
        val defaultLineColor = if (dark) Color.White.copy(alpha = 0.35f) else Color(0xFF285ABC).copy(alpha = 0.6f)
        for (index in 0..1) {
            val top = 148f + 208f * index
            val containerColor = when {
                monetColors == null -> defaultPanelColor
                index == 0 -> monetColors.secondaryContainerVariant
                else -> monetColors.surfaceContainer
            }
            val contentColor = when {
                monetColors == null -> defaultLineColor
                index == 0 -> monetColors.onSecondaryContainerVariant
                else -> monetColors.onSurfaceContainer
            }
            drawRoundRect(
                color = containerColor,
                topLeft = Offset(start + 48f * unitX, top * unitY),
                size = Size(584f * unitX, 176f * unitY),
                cornerRadius = CornerRadius(44f * cornerUnit),
            )
            for ((offset, width) in listOf(52f to 460f, 100f to 312f)) {
                drawRoundRect(
                    color = contentColor,
                    topLeft = Offset(start + 112f * unitX, (top + offset) * unitY),
                    size = Size(width * unitX, 24f * unitY),
                    cornerRadius = CornerRadius(12f * cornerUnit),
                )
            }
        }
    }
}

private val DigitsOnlyTransformation = InputTransformation {
    if (!asCharSequence().all { it.isDigit() }) revertAllChanges()
}

private fun formatDensityScalePercent(value: Float): String = "${value.roundToInt()}%"

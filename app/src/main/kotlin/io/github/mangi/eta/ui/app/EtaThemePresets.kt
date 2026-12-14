package io.github.mangi.eta.ui.app

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import io.github.mangi.eta.R
import io.github.mangi.eta.data.model.AppearanceThemePreset
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

internal data class EtaThemePreset(
    @StringRes val name: Int,
    val seed: Color,
    val palette: ThemePaletteStyle,
    val lightBackground: Color,
    val lightSurface: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val previewAccent: Color,
    @DrawableRes val artwork: Int,
)

internal fun AppearanceThemePreset.definition(): EtaThemePreset? = when (this) {
    AppearanceThemePreset.SCENE_GPT -> EtaThemePreset(
        R.string.scene_gpt, Color(0xFF704996), ThemePaletteStyle.Fidelity,
        Color(0xFFF5EFFC), Color.White, Color(0xFF171329), Color(0xFF231f35),
        Color(0xFFCCC0FC), R.drawable.scene_gpt,
    )
    AppearanceThemePreset.SCENE_CLAUDE -> EtaThemePreset(
        R.string.scene_claude, Color(0xFFA03B24), ThemePaletteStyle.Fidelity,
        Color(0xFFFFF3EA), Color.White, Color(0xFF231410), Color(0xFF2f201c),
        Color(0xFFFFBA88), R.drawable.scene_claude,
    )
    AppearanceThemePreset.SCENE_GEMINI -> EtaThemePreset(
        R.string.scene_gemini, Color(0xFF5442C9), ThemePaletteStyle.Fidelity,
        Color(0xFFEFEFFF), Color.White, Color(0xFF10102B), Color(0xFF1c1c37),
        Color(0xFFA6BCFF), R.drawable.scene_gemini,
    )
    AppearanceThemePreset.SCENE_GROK -> EtaThemePreset(
        R.string.scene_grok, Color(0xFF854D21), ThemePaletteStyle.Fidelity,
        Color(0xFFFCF2E6), Color.White, Color(0xFF22141C), Color(0xFF2e2028),
        Color(0xFFF3BF72), R.drawable.scene_grok,
    )
    AppearanceThemePreset.SCENE_DEEPSEEK -> EtaThemePreset(
        R.string.scene_deepseek, Color(0xFF006898), ThemePaletteStyle.Fidelity,
        Color(0xFFE6F8FC), Color.White, Color(0xFF061C30), Color(0xFF12283c),
        Color(0xFF68DCE7), R.drawable.scene_deepseek,
    )
    AppearanceThemePreset.SCENE_GLM -> EtaThemePreset(
        R.string.scene_glm, Color(0xFF932B50), ThemePaletteStyle.Fidelity,
        Color(0xFFF8EFF2), Color.White, Color(0xFF1F131D), Color(0xFF2b1f29),
        Color(0xFFDBA1B9), R.drawable.scene_glm,
    )
    AppearanceThemePreset.SCENE_QWEN -> EtaThemePreset(
        R.string.scene_qwen, Color(0xFF2157AB), ThemePaletteStyle.Fidelity,
        Color(0xFFEAF4FF), Color.White, Color(0xFF0A1931), Color(0xFF16253d),
        Color(0xFF81BCFF), R.drawable.scene_qwen,
    )
    AppearanceThemePreset.SCENE_KIMI -> EtaThemePreset(
        R.string.scene_kimi, Color(0xFF824494), ThemePaletteStyle.Fidelity,
        Color(0xFFF9EEFF), Color.White, Color(0xFF21142F), Color(0xFF2d203b),
        Color(0xFFEBA6FF), R.drawable.scene_kimi,
    )
    AppearanceThemePreset.SCENE_WENXIN -> EtaThemePreset(
        R.string.scene_wenxin, Color(0xFF096355), ThemePaletteStyle.Fidelity,
        Color(0xFFE8F6F2), Color.White, Color(0xFF06221F), Color(0xFF122e2b),
        Color(0xFF72DCC1), R.drawable.scene_wenxin,
    )
    AppearanceThemePreset.SCENE_YI -> EtaThemePreset(
        R.string.scene_yi, Color(0xFF354FB4), ThemePaletteStyle.Fidelity,
        Color(0xFFE9F1FF), Color.White, Color(0xFF0A1231), Color(0xFF161e3d),
        Color(0xFF6FDCEB), R.drawable.scene_yi,
    )
    AppearanceThemePreset.DEFAULT -> null
    AppearanceThemePreset.DEEPSEEK -> EtaThemePreset(
        R.string.appearance_preset_deepseek,
        Color(0xFF4D6BFE),
        ThemePaletteStyle.Fidelity,
        Color(0xFFF6F8FF),
        Color.White,
        Color(0xFF0B0E14),
        Color(0xFF151A23),
        Color(0xFF8B6BFF),
        R.drawable.theme_art_deepseek,
    )
    AppearanceThemePreset.CLAUDE -> EtaThemePreset(
        R.string.appearance_preset_claude,
        Color(0xFFD97757),
        ThemePaletteStyle.TonalSpot,
        Color(0xFFFBF6F0),
        Color.White,
        Color(0xFF14100E),
        Color(0xFF1E1814),
        Color(0xFFF0CBB7),
        R.drawable.theme_art_claude,
    )
    AppearanceThemePreset.CODEX -> EtaThemePreset(
        R.string.appearance_preset_codex,
        Color(0xFF8B7ED8),
        ThemePaletteStyle.Expressive,
        Color(0xFFF7F6FF),
        Color.White,
        Color(0xFF100F17),
        Color(0xFF191826),
        Color(0xFFC6BFF0),
        R.drawable.theme_art_codex,
    )
    AppearanceThemePreset.LAUNCHPAD -> EtaThemePreset(
        R.string.appearance_preset_launchpad,
        Color(0xFF2B5CE6),
        ThemePaletteStyle.Fidelity,
        Color(0xFFF3F7FF),
        Color.White,
        Color(0xFF060C1A),
        Color(0xFF0E1526),
        Color(0xFFFFC24B),
        R.drawable.theme_art_launchpad,
    )
}
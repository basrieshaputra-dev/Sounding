package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromStored(raw: String?): AppThemeMode {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LIGHT
        }
    }
}

enum class AccentColorScheme {
    EMERALD_LUXURY,
    HIGH_CONTRAST_FIELD,
    DIM_NIGHT_SHIFT,
    ROYAL_SAPPHIRE_PLATINUM,
    OBSIDIAN_GOLD,
    BURGUNDY_VELVET_ROSE_GOLD,
    IMPERIAL_JADE_BRONZE;

    companion object {
        fun fromStored(raw: String?): AccentColorScheme {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EMERALD_LUXURY
        }
    }
}

enum class NavGradientSpeed(val durationMs: Int) {
    SLOW(9800),
    NORMAL(5200),
    STATIC(0);

    companion object {
        fun fromStored(raw: String?): NavGradientSpeed {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NORMAL
        }
    }
}

enum class AppTextScale(val scaleFactor: Float, val percentLabel: String) {
    SMALL(0.90f, "90%"),
    NORMAL(1.00f, "100%"),
    LARGE(1.15f, "115%"),
    EXTRA_LARGE(1.30f, "130%");

    companion object {
        fun fromStored(raw: String?): AppTextScale {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NORMAL
        }

        fun fromIndex(index: Int): AppTextScale {
            return entries.getOrElse(index.coerceIn(0, entries.lastIndex)) { NORMAL }
        }
    }
}

enum class LayoutDensity(
    val cardPaddingDp: Int,
    val sectionSpacingDp: Int,
    val screenHorizontalPaddingDp: Int,
    val screenVerticalPaddingDp: Int,
    val itemSpacingDp: Int
) {
    COMFORTABLE(
        cardPaddingDp = 16,
        sectionSpacingDp = 14,
        screenHorizontalPaddingDp = 16,
        screenVerticalPaddingDp = 14,
        itemSpacingDp = 12
    ),
    COMPACT(
        cardPaddingDp = 11,
        sectionSpacingDp = 8,
        screenHorizontalPaddingDp = 12,
        screenVerticalPaddingDp = 8,
        itemSpacingDp = 8
    );

    companion object {
        fun fromStored(raw: String?): LayoutDensity {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMFORTABLE
        }
    }
}

enum class JpgReportFontSize(val bodyPx: Float, val scaleFactor: Float) {
    STANDARD(bodyPx = 28f, scaleFactor = 1.0f),
    LARGE(bodyPx = 32f, scaleFactor = 32f / 28f);

    companion object {
        fun fromStored(raw: String?): JpgReportFontSize {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STANDARD
        }
    }
}

@Immutable
data class DisplaySettingsState(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val accentScheme: AccentColorScheme = AccentColorScheme.EMERALD_LUXURY,
    val navGradientEnabled: Boolean = true,
    val navGradientSpeed: NavGradientSpeed = NavGradientSpeed.NORMAL,
    val textScale: AppTextScale = AppTextScale.NORMAL,
    val boldPrimaryNumbers: Boolean = false,
    val layoutDensity: LayoutDensity = LayoutDensity.COMFORTABLE,
    val showTankVisual: Boolean = true,
    val showQuickTempChips: Boolean = true,
    val jpgFontSize: JpgReportFontSize = JpgReportFontSize.STANDARD,
    val showJpgLogoAndIdentity: Boolean = true
) {
    fun resolveIsDark(isSystemDark: Boolean): Boolean {
        return when (themeMode) {
            AppThemeMode.SYSTEM -> isSystemDark
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK -> true
        }
    }
}

/**
 * Persistent SharedPreferences store backed by StateFlow for real-time display customization
 * across all Compose screens and 1080px JPG report generators without requiring an app restart.
 */
object DisplayPreferences {
    private const val TAG = "DisplayPreferences"
    private const val PREFS_NAME = "etxt_display_preferences"

    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ACCENT_SCHEME = "accent_color_scheme"
    private const val KEY_NAV_GRADIENT_ENABLED = "nav_gradient_enabled"
    private const val KEY_NAV_GRADIENT_SPEED = "nav_gradient_speed"
    private const val KEY_TEXT_SCALE = "text_scale"
    private const val KEY_BOLD_PRIMARY_NUMBERS = "bold_primary_numbers"
    private const val KEY_LAYOUT_DENSITY = "layout_density"
    private const val KEY_SHOW_TANK_VISUAL = "show_tank_visual"
    private const val KEY_SHOW_QUICK_TEMP_CHIPS = "show_quick_temp_chips"
    private const val KEY_JPG_FONT_SIZE = "jpg_font_size"
    private const val KEY_SHOW_JPG_LOGO_IDENTITY = "show_jpg_logo_identity"

    private val lock = Any()

    @Volatile
    private var isLoaded = false

    private val _state = MutableStateFlow(DisplaySettingsState())
    val state: StateFlow<DisplaySettingsState> = _state.asStateFlow()

    private fun openPrefs(context: Context): SharedPreferences? {
        return runCatching {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.onFailure { err ->
            Log.e(TAG, "Failed opening display SharedPreferences", err)
        }.getOrNull()
    }

    fun ensureLoaded(context: Context): DisplaySettingsState {
        if (isLoaded) return _state.value
        synchronized(lock) {
            if (isLoaded) return _state.value
            val loaded = readFromDisk(context)
            _state.value = loaded
            isLoaded = true
            return loaded
        }
    }

    fun current(context: Context): DisplaySettingsState = ensureLoaded(context)

    fun update(
        context: Context,
        transform: (DisplaySettingsState) -> DisplaySettingsState
    ): DisplaySettingsState {
        synchronized(lock) {
            if (!isLoaded) {
                _state.value = readFromDisk(context)
                isLoaded = true
            }
            val next = transform(_state.value)
            _state.value = next
            writeToDisk(context, next)
            syncLegacyDarkTheme(context, next)
            return next
        }
    }

    fun toggleQuickTheme(context: Context, currentlyDark: Boolean): DisplaySettingsState {
        val targetMode = if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK
        return update(context) { it.copy(themeMode = targetMode) }
    }

    fun resetToDefaults(context: Context): DisplaySettingsState {
        synchronized(lock) {
            val defaults = DisplaySettingsState()
            _state.value = defaults
            isLoaded = true
            writeToDisk(context, defaults)
            syncLegacyDarkTheme(context, defaults)
            return defaults
        }
    }

    private fun readFromDisk(context: Context): DisplaySettingsState {
        val prefs = openPrefs(context) ?: return DisplaySettingsState()
        return runCatching {
            val themeMode = if (prefs.contains(KEY_THEME_MODE)) {
                AppThemeMode.fromStored(prefs.getString(KEY_THEME_MODE, null))
            } else {
                // Migrate legacy dark theme toggle seamlessly on first upgrade
                val legacyDark = ProductPreferences(context).loadDarkTheme(defaultValue = false)
                if (legacyDark) AppThemeMode.DARK else AppThemeMode.LIGHT
            }
            DisplaySettingsState(
                themeMode = themeMode,
                accentScheme = AccentColorScheme.fromStored(prefs.getString(KEY_ACCENT_SCHEME, null)),
                navGradientEnabled = prefs.getBoolean(KEY_NAV_GRADIENT_ENABLED, true),
                navGradientSpeed = NavGradientSpeed.fromStored(prefs.getString(KEY_NAV_GRADIENT_SPEED, null)),
                textScale = AppTextScale.fromStored(prefs.getString(KEY_TEXT_SCALE, null)),
                boldPrimaryNumbers = prefs.getBoolean(KEY_BOLD_PRIMARY_NUMBERS, false),
                layoutDensity = LayoutDensity.fromStored(prefs.getString(KEY_LAYOUT_DENSITY, null)),
                showTankVisual = prefs.getBoolean(KEY_SHOW_TANK_VISUAL, true),
                showQuickTempChips = prefs.getBoolean(KEY_SHOW_QUICK_TEMP_CHIPS, true),
                jpgFontSize = JpgReportFontSize.fromStored(prefs.getString(KEY_JPG_FONT_SIZE, null)),
                showJpgLogoAndIdentity = prefs.getBoolean(KEY_SHOW_JPG_LOGO_IDENTITY, true)
            )
        }.onFailure { err ->
            Log.w(TAG, "Corrupted display preferences; falling back to defaults", err)
        }.getOrDefault(DisplaySettingsState())
    }

    private fun writeToDisk(context: Context, state: DisplaySettingsState) {
        runCatching {
            openPrefs(context)?.edit()
                ?.putString(KEY_THEME_MODE, state.themeMode.name)
                ?.putString(KEY_ACCENT_SCHEME, state.accentScheme.name)
                ?.putBoolean(KEY_NAV_GRADIENT_ENABLED, state.navGradientEnabled)
                ?.putString(KEY_NAV_GRADIENT_SPEED, state.navGradientSpeed.name)
                ?.putString(KEY_TEXT_SCALE, state.textScale.name)
                ?.putBoolean(KEY_BOLD_PRIMARY_NUMBERS, state.boldPrimaryNumbers)
                ?.putString(KEY_LAYOUT_DENSITY, state.layoutDensity.name)
                ?.putBoolean(KEY_SHOW_TANK_VISUAL, state.showTankVisual)
                ?.putBoolean(KEY_SHOW_QUICK_TEMP_CHIPS, state.showQuickTempChips)
                ?.putString(KEY_JPG_FONT_SIZE, state.jpgFontSize.name)
                ?.putBoolean(KEY_SHOW_JPG_LOGO_IDENTITY, state.showJpgLogoAndIdentity)
                ?.apply()
        }.onFailure { err ->
            Log.w(TAG, "Failed saving display preferences", err)
        }
    }

    private fun syncLegacyDarkTheme(context: Context, state: DisplaySettingsState) {
        if (state.themeMode == AppThemeMode.DARK || state.themeMode == AppThemeMode.LIGHT) {
            ProductPreferences(context).saveDarkTheme(state.themeMode == AppThemeMode.DARK)
        }
    }
}

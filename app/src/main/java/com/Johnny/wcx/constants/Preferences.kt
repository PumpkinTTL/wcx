package com.Johnny.wcx.constants

import com.Johnny.wcx.preferences.WePrefs.Companion.prefOption

object Preferences {

    const val VERBOSE_LOG = "verbose_log"
    const val NO_DEX_RESOLVE = "no_dex_resolve"
    const val SHOW_STARTUP_TOAST = "toast_startup"
    const val RESET_DEX_ON_HOT_UPDATE = "reset_dex_on_hot_upd"
    const val MATCH_GENERIC_WXID_EXP = "match_generic_wxid"
    const val DEFAULT_SETTINGS_CHAT_COMMAND = "wcx"

    internal const val HIDDEN_CONTACT_ADD = "#add"
    internal const val HIDDEN_CONTACT_DELETE = "#del"
    internal const val HIDDEN_CONTACT_SHOW = "#show"
    internal const val HIDDEN_CONTACT_HIDE = "#hide"
    private val hiddenContactCommands = listOf(
        HIDDEN_CONTACT_ADD, HIDDEN_CONTACT_DELETE, HIDDEN_CONTACT_SHOW, HIDDEN_CONTACT_HIDE,
    )

    internal fun conflictingSettingsChatCommand(command: String): String? {
        val trigger = "#$command"
        return hiddenContactCommands.firstOrNull { it.startsWith(trigger) || trigger.startsWith(it) }
    }

    /** 「密友功能」分类总开关：关闭时该分类下所有功能都不加载（各功能自身开关状态保留）。 */
    const val HIDDEN_CONTACTS_MASTER_ENABLED = "hidden_contacts_master_enabled"

    // Settings UI theming
    const val THEME_MODE = "settings_theme_mode"
    const val THEME_CUSTOM_COLOR = "settings_theme_custom_color"
    const val THEME_DYNAMIC_WALLPAPER = "settings_theme_dynamic_wallpaper"
    const val THEME_PALETTE_STYLE = "settings_theme_palette_style"
    const val THEME_COLOR_SPEC = "settings_theme_color_spec"
    const val THEME_SEED_COLOR = "settings_theme_seed_color"
    const val THEME_APPLY_TO_WECHAT = "settings_theme_apply_to_wechat"

    // Cross-process cached device info (written by main app, read by WeChat process)
    const val CACHED_LSP_ENVIRONMENT = "cached_lsp_environment"
    const val CACHED_LSP_API_VERSION = "cached_lsp_api_version"

    var verboseLog by prefOption(VERBOSE_LOG, false)
    var noDexResolve by prefOption(NO_DEX_RESOLVE, false)
    var showStartupToast by prefOption(SHOW_STARTUP_TOAST, false)
    private var storedSettingsChatCommand by prefOption("settings_chat_command", DEFAULT_SETTINGS_CHAT_COMMAND)
    var settingsChatCommand
        get() = storedSettingsChatCommand.takeUnless { conflictingSettingsChatCommand(it) != null }
            ?: DEFAULT_SETTINGS_CHAT_COMMAND
        set(value) { storedSettingsChatCommand = value }
    var resetDexCacheOnHotUpdate by prefOption(RESET_DEX_ON_HOT_UPDATE, false)
    var showHomeGroupDigestButton by prefOption("show_home_group_digest_button", false)

    // ALWAYS check whether sender is group chat!!!
    var matchGenericWxIdExp by prefOption(MATCH_GENERIC_WXID_EXP, true)

    // 「密友功能」分类总开关（默认开启）
    var hiddenContactsMasterEnabled by prefOption(HIDDEN_CONTACTS_MASTER_ENABLED, true)

    // use this when Google fucked up itself again
//    var useActivityInsteadOfDialog: Boolean
//        get() = false
//        set(value) { WePrefs.putBool(USE_ACTIVITY_INSTEAD_OF_DIALOG, value) }
}

package com.Johnny.wcx.features.api.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.tencent.mm.pluginsdk.ui.chat.ChatFooter
import com.tencent.mm.ui.LauncherUI
import dev.ujhhgtg.reflekt.reflekt
import com.Johnny.wcx.BuildConfig
import com.Johnny.wcx.activity.settings.SettingsActivity
import com.Johnny.wcx.constants.Preferences
import com.Johnny.wcx.features.core.ApiFeature
import com.Johnny.wcx.features.core.Feature
import com.Johnny.wcx.utils.WeLogger

@Feature(name = "设置模块入口", categories = ["API"])
object WeSettingsInjector : ApiFeature(), WeChatInputBarApi.IInputBarListener {

    private const val TAG = "WeSettingsInjector"

    override fun onEnable() {
        WeChatInputBarApi.addListener(this)

        runCatching {
            hookLauncherUi()
        }.onFailure { WeLogger.w(TAG, "failed to hook LauncherUI") }
    }

    override fun onDisable() {
        WeChatInputBarApi.removeListener(this)
    }

    override fun onTextChanged(chatFooter: ChatFooter, text: String) {
        if (!text.startsWith('#') || text != "#${Preferences.settingsChatCommand}") return
        chatFooter.lastText = ""
        openSettingsDialog(chatFooter.context)
    }

    private fun hookLauncherUi() {
        LauncherUI::class.reflekt().apply {
            firstMethod { name = "onCreate" }
                .hookBefore {
                    val activity = thisObject as Activity
                    val intent = activity.intent ?: return@hookBefore
                    intent.getStringExtra(BuildConfig.TAG) ?: return@hookBefore
                    // wait for resources & theme to init
                    Handler(Looper.getMainLooper()).postDelayed({
                        openSettingsDialog(activity)
                    }, 500)
                }

            firstMethod { name = "onNewIntent" }
                .hookBefore {
                    val intent = args.firstOrNull() as? Intent ?: return@hookBefore
                    intent.getStringExtra(BuildConfig.TAG) ?: return@hookBefore
                    openSettingsDialog(thisObject as Activity)
                }
        }
    }

    @Suppress("NOTHING_TO_INLINE")
    fun openSettingsDialog(context: Context) {
        // Bug Fix (v201): 对齐上游 WeKit 的最简 Intent 启动方式。
        // 配合 WeLauncher.init() 中 ActivityProxy.init() 注入的 IActivityManager /
        // Instrumentation / Handler.Callback 钩子，模块 Activity 会被代理到
        // WeChatSplashActivity 中转并最终通过 setClassName 启动真实 Activity。
        // ActivityProxy.ActProxyMgr.isModuleProxyActivity() 通过
        //   className.startsWith(PackageNames.MODULE)
        // 判定模块 Activity 并走代理路由；manifest 中 SettingsActivity
        // 已声明 exported="true"，因此经代理路由后能正常拉起。
        try {
            context.startActivity(Intent(context, SettingsActivity::class.java))
        } catch (e: Throwable) {
            WeLogger.e(TAG, "openSettingsDialog 启动失败", e)
        }
    }
}

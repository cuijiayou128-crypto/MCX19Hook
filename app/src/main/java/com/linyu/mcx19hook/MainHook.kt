package com.linyu.mcx19hook

import android.app.Application
import android.content.Context
import android.os.Build
import com.linyu.mcx19hook.config.ConfigManager
import com.linyu.mcx19hook.hook.AntiAntiCheat
import com.linyu.mcx19hook.hook.HookParam
import com.linyu.mcx19hook.hook.JavaHooks
import com.linyu.mcx19hook.hook.NativeHooks
import com.linyu.mcx19hook.ui.FloatingWindowService
import com.linyu.mcx19hook.util.AntiDetect
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean

class HookApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.IS_DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
    }
}

class MainHook : IXposedHookLoadPackage {

    companion object {
        private const val TAG = "MCX19Hook-Main"
        private val isHooked = AtomicBoolean(false)
    }

    override fun handleLoadPackage(param: XC_LoadPackage.LoadPackageParam) {
        if (param.packageName != "com.netease.x19") return

        val attach = Application::class.java.getDeclaredMethod("attach", Context::class.java)
        XposedBridge.hookMethod(attach, object : XC_MethodHook() {
            override fun afterHookedMethod(hookParam: MethodHookParam) {
                val context = hookParam.args[0] as Context
                if (!isHooked.compareAndSet(false, true)) return
                installHooks(context.applicationContext, param.classLoader)
            }
        })
    }

    private fun installHooks(context: Context, classLoader: ClassLoader) {
        Timber.tag(TAG).i("Loading hooks for com.netease.x19")

        try {
            ConfigManager.init(context)
            NativeHooks.init(context)
            AntiDetect.startProtection()

            val hookParam = HookParam.forApplication(classLoader, context)
            JavaHooks.hookAll(hookParam)
            AntiAntiCheat.hookAll(hookParam)
        } catch (e: Throwable) {
            Timber.tag(TAG).e(e, "Hook failed")
        }

        FloatingWindowService.startIfEnabled(context)
        Timber.tag(TAG).i("All hooks installed")
    }
}
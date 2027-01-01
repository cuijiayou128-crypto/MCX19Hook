package com.linyu.mcx19hook.hook

import android.content.Context
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import java.lang.reflect.Method

class HookParam private constructor(
    val classLoader: ClassLoader,
    val applicationContext: Context,
    private val methodParam: XC_MethodHook.MethodHookParam?
) {
    val thisObject: Any
        get() = requireMethodParam().thisObject

    fun getArgument(index: Int): Any? = requireMethodParam().args[index]

    fun setResult(result: Any?) {
        requireMethodParam().result = if (result === Unit) null else result
    }

    fun callOrigin(vararg arguments: Any?): Any? {
        val param = requireMethodParam()
        if (arguments.isNotEmpty()) {
            param.args = arrayOf(*arguments)
        }
        val result = XposedBridge.invokeOriginalMethod(param.method, param.thisObject, param.args)
        param.result = result
        return result
    }

    private fun requireMethodParam(): XC_MethodHook.MethodHookParam =
        checkNotNull(methodParam) { "This operation is only available inside a method hook" }

    companion object {
        @Volatile
        private var appContext: Context? = null

        fun forApplication(classLoader: ClassLoader, context: Context): HookParam {
            appContext = context.applicationContext
            return HookParam(classLoader, context.applicationContext, null)
        }

        fun forMethod(methodParam: XC_MethodHook.MethodHookParam): HookParam {
            val context = checkNotNull(appContext) { "Application context is not initialized" }
            val loader = methodParam.method.declaringClass.classLoader ?: context.classLoader
            return HookParam(loader, context, methodParam)
        }
    }
}

internal fun hookMethod(method: Method, before: (HookParam) -> Unit) {
    XposedBridge.hookMethod(method, object : XC_MethodHook() {
        override fun beforeHookedMethod(param: MethodHookParam) {
            before(HookParam.forMethod(param))
        }
    })
}

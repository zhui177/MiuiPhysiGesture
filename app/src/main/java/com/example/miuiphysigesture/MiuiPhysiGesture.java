package com.example.miuiphysigesture;

import android.view.View;

import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MiuiPhysiGesture implements IXposedHookLoadPackage {
    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        // 取消对实体按键的屏蔽
        if (lpparam.packageName.equals("android")) {
            // Hook shouldInterceptKey 方法
            // 源码签名：private boolean shouldInterceptKey(int keyCode, boolean isVirtual, boolean isScreenOn)
            XposedHelpers.findAndHookMethod(
                    "com.android.server.policy.BaseMiuiPhoneWindowManager",
                    lpparam.classLoader,
                    "shouldInterceptKey",
                    int.class,
                    boolean.class,
                    boolean.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            param.args[1] = true;
                        }
                    });
            return;
        }

        // 修复最近任务的任务列表不显示但可以正常触摸的情况
        if (lpparam.packageName.equals("com.android.systemui")) {
            // 动画完成后强制把alpha设置为1.0
            XposedHelpers.findAndHookMethod(
                    "com.android.systemui.recents.RecentsActivity",
                    lpparam.classLoader,
                    "onBusEvent",
                    "com.android.systemui.recents.events.activity.EnterRecentsWindowAnimationCompletedEvent",
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            ((View) XposedHelpers.getObjectField(param.thisObject, "mRecentsView")).setAlpha(1.0f);
                        }
                    }
            );
        }
    }
}
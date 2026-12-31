package com.example.miuiphysigesture;

import android.content.Context;
import android.view.View;

import de.robv.android.xposed.*;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MiuiPhysiGesture implements IXposedHookLoadPackage {
    private static final ThreadLocal<Integer> INIT_DEPTH = new ThreadLocal<>();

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

        // 修复小米卡包的“双击桌面键唤起卡片”开关不显示的问题
        hookTsmSettings(lpparam.classLoader);
    }

    private static void hookTsmSettings(ClassLoader loader) {
        XposedHelpers.findAndHookMethod(
                "com.miui.tsmclient.util.UiUtils",
                loader,
                "isGestureNavBar",
                Context.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        Integer depth = INIT_DEPTH.get();

                        // 仅在刷卡设置页初始化期间，返回“未开启全面屏手势”
                        if (depth != null && depth > 0) {
                            param.setResult(false);
                        }
                    }
                }
        );

        XposedHelpers.findAndHookMethod(
                "com.miui.tsmclient.ui.settings.SwipingCardSettingsFragment",
                loader,
                "initView",
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        Integer depth = INIT_DEPTH.get();
                        INIT_DEPTH.set(depth == null ? 1 : depth + 1);
                    }

                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        Integer depth = INIT_DEPTH.get();
                        if (depth == null || depth <= 1) {
                            INIT_DEPTH.remove();
                        } else {
                            INIT_DEPTH.set(depth - 1);
                        }
                    }
                }
        );
    }
}
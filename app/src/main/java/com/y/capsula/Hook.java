package com.y.capsula;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Hook implements IXposedHookLoadPackage {
    private static final int COR = 0x33FFFFFF;   // transparência da cápsula
    private static final int BLUR = 40;          // força do blur

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!p.packageName.equals("com.android.systemui")) return;

        XposedHelpers.findAndHookMethod(
            "com.android.systemui.statusbar.phone.PhoneStatusBarView", p.classLoader,
            "onFinishInflate", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    View bar = (View) param.thisObject;
                    int id = bar.getResources().getIdentifier(
                            "system_icons", "id", "com.android.systemui");
                    View icons = id == 0 ? null : bar.findViewById(id);
                    if (icons == null) {
                        XposedBridge.log("Capsula: system_icons nao encontrado");
                        return;
                    }
                    icons.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                        public void onViewAttachedToWindow(View v) { aplicar(v); }
                        public void onViewDetachedFromWindow(View v) { }
                    });
                    if (icons.isAttachedToWindow()) aplicar(icons);
                }
            });
    }

    private static void aplicar(View v) {
        float d = v.getResources().getDisplayMetrics().density;
        Drawable fundo;
        try {
            Object root = XposedHelpers.callMethod(v, "getViewRootImpl");
            fundo = (Drawable) XposedHelpers.callMethod(root, "createBackgroundBlurDrawable");
            XposedHelpers.callMethod(fundo, "setBlurRadius", BLUR);
            XposedHelpers.callMethod(fundo, "setCornerRadius", 50 * d);
            XposedHelpers.callMethod(fundo, "setColor", COR);
        } catch (Throwable t) {
            XposedBridge.log("Capsula: sem blur, " + t);
            GradientDrawable g = new GradientDrawable();
            g.setColor(0x55808080);
            g.setCornerRadius(50 * d);
            fundo = g;
        }
        v.setBackground(fundo);
        v.setPadding((int) (8 * d), (int) (2 * d), (int) (8 * d), (int) (2 * d));
    }
}

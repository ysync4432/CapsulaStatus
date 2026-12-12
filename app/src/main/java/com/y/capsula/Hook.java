package com.y.capsula;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class Hook implements IXposedHookLoadPackage {

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam p) {
        if (!p.packageName.equals("com.android.systemui")) return;

        try {
            segurarBarra(p.classLoader);
        } catch (Throwable t) {
            XposedBridge.log("Capsula: toque na barra falhou, " + t);
        }

        try {
            telaDeBloqueio(p.classLoader);
        } catch (Throwable t) {
            XposedBridge.log("Capsula: relogio falhou, " + t);
        }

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

    private static View capsula;
    private static View relogio;

    static void atualizar() {
        if (capsula != null) aplicar(capsula);
        if (relogio != null) {
            relogio.requestLayout();
            relogio.invalidate();
        }
    }

    private static void segurarBarra(ClassLoader cl) {
        Class<?> barra = XposedHelpers.findClass(
                "com.android.systemui.statusbar.phone.PhoneStatusBarView", cl);
        XposedBridge.hookAllMethods(barra, "onTouchEvent", new XC_MethodHook() {
            private GestureDetector g;

            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                final View v = (View) param.thisObject;
                if (g == null) {
                    g = new GestureDetector(v.getContext(),
                            new GestureDetector.SimpleOnGestureListener() {
                        @Override
                        public void onLongPress(MotionEvent e) {
                            if (e.getX() > v.getWidth() * 0.65f) Painel.abrir(v.getContext());
                        }
                    });
                }
                g.onTouchEvent((MotionEvent) param.args[0]);
            }
        });
    }

    private static void telaDeBloqueio(ClassLoader cl) {
        Class<?> raiz = XposedHelpers.findClass(
                "com.android.systemui.keyguard.ui.view.KeyguardRootView", cl);
        XposedBridge.hookAllConstructors(raiz, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                final ViewGroup root = (ViewGroup) param.thisObject;
                root.post(() -> {
                    try {
                        float d = root.getResources().getDisplayMetrics().density;
                        Relogio r = new Relogio(root.getContext());
                        r.setId(View.generateViewId());
                        relogio = r;
                        root.addView(r, new ViewGroup.LayoutParams(
                                root.getResources().getDisplayMetrics().widthPixels,
                                (int) (root.getResources().getDisplayMetrics().widthPixels * 1.15f)));
                        root.getViewTreeObserver().addOnPreDrawListener(() -> {
                            esconderOriginais(root);
                            return true;
                        });
                        XposedBridge.log("Capsula: relogio adicionado");
                    } catch (Throwable t) {
                        XposedBridge.log("Capsula: relogio falhou, " + t);
                    }
                });
            }
        });
    }

    private static void esconderOriginais(ViewGroup root) {
        String[] nomes = {"lockscreen_clock_view", "lockscreen_clock_view_large",
                "keyguard_slice_view", "date_smartspace_view", "bc_smartspace_view"};
        for (String n : nomes) {
            int id = root.getResources().getIdentifier(n, "id", "com.android.systemui");
            View v = id == 0 ? null : root.findViewById(id);
            if (v != null && v.getAlpha() != 0f) v.setAlpha(0f);
        }
    }

    private static void aplicar(View v) {
        capsula = v;
        float d = v.getResources().getDisplayMetrics().density;
        int cor = (Config.vidro(v.getContext()) << 24) | 0xFFFFFF;
        Drawable fundo;
        try {
            Object root = XposedHelpers.callMethod(v, "getViewRootImpl");
            fundo = (Drawable) XposedHelpers.callMethod(root, "createBackgroundBlurDrawable");
            XposedHelpers.callMethod(fundo, "setBlurRadius", Config.blur(v.getContext()));
            XposedHelpers.callMethod(fundo, "setCornerRadius", 50 * d);
            XposedHelpers.callMethod(fundo, "setColor", cor);
        } catch (Throwable t) {
            XposedBridge.log("Capsula: sem blur, " + t);
            GradientDrawable g = new GradientDrawable();
            g.setColor(cor);
            g.setCornerRadius(50 * d);
            fundo = g;
        }
        v.setBackground(fundo);
        v.setPadding((int) (8 * d), (int) (2 * d), (int) (8 * d), (int) (2 * d));
    }
}

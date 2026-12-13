package com.cc.brpcheat;

import android.app.Activity;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.Locale;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final String TARGET_PACKAGE = "com.brp.game";
    private static final String TARGET_CLASS = "com.nvidia.devtech.NvEventQueueActivity";

    private static volatile boolean flyOn = false;
    private static volatile boolean noDamageOn = false;
    private static volatile boolean moneyToggleOn = false;
    private static Activity hostActivity = null;

    @Override
    public void handleLoadPackage(final XC_LoadPackage.LoadPackageParam lpparam) {
        if (!TARGET_PACKAGE.equals(lpparam.packageName)) return;

        XposedBridge.log("[BRPCheat] carregado dentro de " + lpparam.packageName);

        XposedHelpers.findAndHookMethod(TARGET_CLASS, lpparam.classLoader, "onCreate",
                android.os.Bundle.class, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                hostActivity = (Activity) param.thisObject;
                new Handler(Looper.getMainLooper()).postDelayed(() -> buildMenu(hostActivity), 1500);
            }
        });
    }

    private static void call(String name, Object... args) {
        if (hostActivity == null) return;
        try {
            Class<?>[] types = new Class<?>[args.length];
            for (int i = 0; i < args.length; i++) {
                types[i] = (args[i] instanceof Boolean) ? boolean.class
                        : (args[i] instanceof Float) ? float.class
                        : (args[i] instanceof Integer) ? int.class
                        : args[i].getClass();
            }
            Method m = hostActivity.getClass().getMethod(name, types);
            m.setAccessible(true);
            m.invoke(hostActivity, args);
        } catch (Throwable t) {
            XposedBridge.log("[BRPCheat] falhou chamando " + name + ": " + t);
        }
    }

    private static Object callGet(String name) {
        if (hostActivity == null) return null;
        try {
            Method m = hostActivity.getClass().getMethod(name);
            m.setAccessible(true);
            return m.invoke(hostActivity);
        } catch (Throwable t) {
            XposedBridge.log("[BRPCheat] falhou lendo " + name + ": " + t);
            return null;
        }
    }

    private static void buildMenu(final Activity act) {
        try {
            LinearLayout panel = new LinearLayout(act);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setBackgroundColor(Color.argb(200, 20, 20, 20));
            panel.setPadding(24, 24, 24, 24);

            TextView title = new TextView(act);
            title.setText("C.C. — BRP Cheat");
            title.setTextColor(Color.WHITE);
            title.setTextSize(16);
            panel.addView(title);

            panel.addView(makeToggle(act, "Fly", flyOn, (btn, on) -> {
                flyOn = on;
                call("FlyControles", on);
            }));

            panel.addView(makeToggle(act, "Sem dano de bala (debug)", noDamageOn, (btn, on) -> {
                noDamageOn = on;
                call("setBulletTracesNoDamage", on);
            }));

            panel.addView(makeToggle(act, "Toggle dinheiro (EXPERIMENTAL)", moneyToggleOn, (btn, on) -> {
                moneyToggleOn = on;
                call("setNativePcMoney", on);
                Toast.makeText(act, "setNativePcMoney(" + on + ") chamado — olha seu saldo e me diz o que mudou",
                        Toast.LENGTH_LONG).show();
            }));

            Button logRadar = new Button(act);
            logRadar.setText("Logar radar (descobrir formato p/ ESP)");
            logRadar.setOnClickListener(v -> logRadarOnce(act));
            panel.addView(logRadar);

            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.gravity = Gravity.TOP | Gravity.START;
            flp.topMargin = 80;
            flp.leftMargin = 20;

            act.addContentView(panel, flp);
        } catch (Throwable t) {
            XposedBridge.log("[BRPCheat] erro montando o menu: " + t);
        }
    }

    private interface ToggleAction {
        void onToggle(Button btn, boolean newState);
    }

    private static Button makeToggle(Activity act, String label, boolean initial, ToggleAction action) {
        Button b = new Button(act);
        final boolean[] state = { initial };
        b.setText(label + (state[0] ? " [ON]" : " [OFF]"));
        b.setOnClickListener(v -> {
            state[0] = !state[0];
            b.setText(label + (state[0] ? " [ON]" : " [OFF]"));
            action.onToggle(b, state[0]);
        });
        return b;
    }

    private static void logRadarOnce(Activity act) {
        dumpFloatArray("getRadarPlayers");
        dumpFloatArray("getRadarPlayerInfo");
        dumpFloatArray("getRadarVehicles");
        Toast.makeText(act, "Dump no logcat, filtra por tag BRPCheat", Toast.LENGTH_LONG).show();
    }

    private static void dumpFloatArray(String method) {
        Object r = callGet(method);
        if (r instanceof float[]) {
            float[] f = (float[]) r;
            StringBuilder sb = new StringBuilder();
            sb.append(method).append(" len=").append(f.length).append(" -> [");
            for (int i = 0; i < Math.min(f.length, 60); i++) {
                sb.append(String.format(Locale.US, "%.2f", f[i]));
                if (i < f.length - 1) sb.append(", ");
            }
            if (f.length > 60) sb.append(", ...");
            sb.append("]");
            XposedBridge.log("[BRPCheat] " + sb.toString());
            Log.d("BRPCheat", sb.toString());
        } else {
            XposedBridge.log("[BRPCheat] " + method + " retornou " + r);
        }
    }
}

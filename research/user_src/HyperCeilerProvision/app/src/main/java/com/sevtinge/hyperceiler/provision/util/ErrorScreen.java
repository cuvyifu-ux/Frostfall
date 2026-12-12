package com.sevtinge.hyperceiler.provision.util;

import android.app.Activity;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

/** 启动期异常时，把堆栈直接显示在屏幕上，避免只剩一句“已停止运行”。 */
public final class ErrorScreen {

    private ErrorScreen() {
    }

    public static void show(Activity activity, Throwable t) {
        CrashLog.write(activity, t);
        try {
            ScrollView scroll = new ScrollView(activity);
            scroll.setBackgroundColor(Color.BLACK);
            TextView text = new TextView(activity);
            text.setText("启动失败\n\n" + CrashLog.stack(t));
            text.setTextColor(Color.parseColor("#FFFF9A9A"));
            text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            text.setTextIsSelectable(true);
            text.setPadding(dp(activity, 20), dp(activity, 96), dp(activity, 20), dp(activity, 40));
            text.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            scroll.addView(text);
            activity.setContentView(scroll);
        } catch (Throwable ignored) {
        }
    }

    private static int dp(Activity activity, float value) {
        return (int) (value * activity.getResources().getDisplayMetrics().density + 0.5f);
    }
}

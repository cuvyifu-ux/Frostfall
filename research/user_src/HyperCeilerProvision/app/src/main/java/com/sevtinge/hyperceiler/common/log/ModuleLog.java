package com.sevtinge.hyperceiler.common.log;

import android.util.Log;

/**
 * 上游 library/common 的 ModuleLog 会拉起 LogConfigManager / LoggerUtils 等一整套日志设施，
 * 本预览工程只需要“能打日志”，故保留同名 API（i/d/w/e）的极简实现，
 * 以便 GlowPainter 等上游源码可以原样编译。
 */
public final class ModuleLog {

    public static final String TAG = "HyperCeiler";

    private ModuleLog() {
    }

    public static void d(String msg) {
        Log.d(TAG, msg);
    }

    public static void d(String tag, String msg) {
        Log.d(TAG, tag + ": " + msg);
    }

    public static void i(String msg) {
        Log.i(TAG, msg);
    }

    public static void i(String tag, String msg) {
        Log.i(TAG, tag + ": " + msg);
    }

    public static void w(String msg) {
        Log.w(TAG, msg);
    }

    public static void w(String tag, String msg) {
        Log.w(TAG, tag + ": " + msg);
    }

    public static void e(String msg) {
        Log.e(TAG, msg);
    }

    public static void e(String tag, String msg) {
        Log.e(TAG, tag + ": " + msg);
    }
}

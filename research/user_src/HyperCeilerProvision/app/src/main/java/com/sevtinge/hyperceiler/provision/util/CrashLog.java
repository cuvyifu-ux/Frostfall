package com.sevtinge.hyperceiler.provision.util;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class CrashLog {

    private static final String TAG = "HCSplash";

    private CrashLog() {
    }

    public static void install(final Context context) {
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            write(context, throwable);
            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
    }

    public static String stack(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    /** 写入 logcat 与 Android/data/<pkg>/files/crash-*.txt，便于导出排查。 */
    public static void write(Context context, Throwable t) {
        String text = stack(t);
        Log.e(TAG, text);
        try {
            File dir = context.getExternalFilesDir(null);
            if (dir == null) {
                dir = new File(Environment.getExternalStorageDirectory(),
                        "Android/data/" + context.getPackageName() + "/files");
            }
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
            File out = new File(dir, "crash-" + stamp + ".txt");
            try (PrintWriter pw = new PrintWriter(out)) {
                pw.println("package: " + context.getPackageName());
                pw.println("sdk: " + android.os.Build.VERSION.SDK_INT + " / " + android.os.Build.MODEL);
                pw.println();
                pw.println(text);
            }
        } catch (Throwable ignored) {
        }
    }
}

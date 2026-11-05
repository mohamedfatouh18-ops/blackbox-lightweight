package top.niunaijun.blackbox.core;

import android.os.Process;
import android.util.Log;

import androidx.annotation.Keep;

import java.io.File;
import java.util.List;

import dalvik.system.DexFile;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.core.system.JarManager;
import top.niunaijun.blackbox.utils.compat.DexFileCompat;


public class NativeCore {
    public static final String TAG = "NativeCore";

    static {
        System.loadLibrary("blackbox");
    }

    public static native void init(int apiLevel);

    public static native void enableIO();

    public static native void addIORule(String targetPath, String relocatePath);

    public static native void hideXposed();

    public static native boolean disableHiddenApi();

    public static native boolean disableResourceLoading();

    @Keep
    public static int getCallingUid(int origCallingUid) {
        try {
            if (origCallingUid > 0 && origCallingUid < Process.FIRST_APPLICATION_UID)
                return origCallingUid;
            if (origCallingUid > Process.LAST_APPLICATION_UID)
                return origCallingUid;

            if (origCallingUid == BlackBoxCore.getHostUid()) {
                String appPackageName = BlackBoxCore.getAppPackageName();
                if (appPackageName != null && appPackageName.equals("com.google.android.webview")) {
                    return Process.myUid();
                }

                // When Android framework classes (AttributionSource, Settings, ContentResolver,
                // AppOpsManager, PermissionManager) query Binder.getCallingUid(), always return
                // the real host UID so AttributionSource validation in system_server succeeds.
                try {
                    StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
                    for (StackTraceElement element : stackTrace) {
                        String className = element.getClassName();
                        if (className.startsWith("android.content.AttributionSource")
                                || className.startsWith("android.provider.Settings")
                                || className.startsWith("android.content.ContentResolver")
                                || className.startsWith("android.content.ContentProvider")
                                || className.startsWith("android.app.AppOpsManager")
                                || className.startsWith("android.permission.")
                                || className.contains("FeatureFlag")) {
                            return BlackBoxCore.getHostUid();
                        }
                    }
                } catch (Throwable ignored) {
                }

                try {
                    int callingBUid = BlackBoxCore.getCallingBUid();
                    if (callingBUid > 0 && callingBUid < Process.LAST_APPLICATION_UID) {
                        return callingBUid;
                    }
                } catch (Exception e) {
                    Log.w(TAG, "Error getting calling BUid: " + e.getMessage());
                }

                return BlackBoxCore.getHostUid();
            }
            return origCallingUid;
        } catch (Exception e) {
            return Process.myUid();
        }
    }

    @Keep
    public static String redirectPath(String path) {
        return IOCore.get().redirectPath(path);
    }

    @Keep
    public static File redirectPath(File path) {
        return IOCore.get().redirectPath(path);
    }

    @Keep
    public static long[] loadEmptyDex() {
        try {
            File emptyJar = JarManager.getInstance().getEmptyJar();
            if (emptyJar == null) {
                JarManager.getInstance().initializeSync();
                emptyJar = JarManager.getInstance().getEmptyJar();
            }

            if (emptyJar == null || !emptyJar.exists()) {
                return new long[]{};
            }

            DexFile dexFile = new DexFile(emptyJar);
            List<Long> cookies = DexFileCompat.getCookies(dexFile);
            long[] longs = new long[cookies.size()];
            for (int i = 0; i < cookies.size(); i++) {
                longs[i] = cookies.get(i);
            }
            return longs;
        } catch (Exception e) {
            Log.e(TAG, "Failed to load empty DEX", e);
        }
        return new long[]{};
    }
}

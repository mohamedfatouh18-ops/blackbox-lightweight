package top.niunaijun.blackbox.core;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Process;
import android.text.TextUtils;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.BActivityThread;
import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.utils.FileUtils;
import top.niunaijun.blackbox.utils.TrieTree;


@SuppressLint("SdCardPath")
public class IOCore {
    public static final String TAG = "IOCore";

    private static final IOCore sIOCore = new IOCore();
    private static final TrieTree mTrieTree = new TrieTree();
    private static final TrieTree sBlackTree = new TrieTree();
    private final Map<String, String> mRedirectMap = new LinkedHashMap<>();

    private static final ThreadLocal<Boolean> sInProcSanitize = new ThreadLocal<Boolean>() {
        @Override
        protected Boolean initialValue() {
            return Boolean.FALSE;
        }
    };

    private static final String[] BLOCKED_PATHS = new String[]{
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/data/local/tmp/su",
            "/data/local/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/system/bin/.ext/.su",
            "/system/usr/we-need-root/su-backup",
            "/system/xbin/mu",
            "/system/xbin/daemonsu",
            "/system/xbin/sugote",
            "/system/bin/sugote-mksh",
            "/system/xbin/sugote-mksh",
            "/system/app/Superuser.apk",
            "/system/app/SuperSU.apk",
            "/system/etc/init.d/99SuperSUDaemon",
            "/system/bin/magisk",
            "/system/xbin/magisk",
            "/sbin/magisk",
            "/data/adb/magisk",
            "/data/adb/ksu",
            "/data/adb/ap",
            "/data/adb/modules",
            "/dev/socket/magisk",
            "/system/xposed.prop",
            "/system/framework/XposedBridge.jar",
            "/dev/vboxguest",
            "/dev/vboxuser",
            "/dev/qemu_pipe",
            "/dev/goldfish_pipe",
            "/dev/socket/qemud",
            "/dev/socket/baseband_genyd",
            "/dev/socket/genyd",
            "/sys/qemu_trace",
            "/system/bin/qemu-props",
            "/system/bin/nox-prop",
            "/system/lib/libc_malloc_debug_qemu.so",
            "/data/data/de.robv.android.xposed.installer",
            "/data/data/org.meowcat.edxposed.manager",
            "/data/data/org.lsposed.manager",
            "/data/data/com.topjohnwu.magisk",
            "/data/data/eu.chainfire.supersu",
            "/data/data/io.va.exposed",
            "/data/data/com.lody.virtual",
            "/data/data/com.excelliance.dualaid"
    };

    public static IOCore get() {
        return sIOCore;
    }

    public static boolean isBlockedPath(String path) {
        if (TextUtils.isEmpty(path)) {
            return false;
        }
        if (path.contains("/blackbox/")) {
            return false;
        }
        for (String blocked : BLOCKED_PATHS) {
            if (path.equals(blocked) || path.startsWith(blocked + "/")) {
                return true;
            }
        }
        return false;
    }

    private static boolean shouldCreateDirectory(String origPath, String redirectPath) {
        if (origPath == null || redirectPath == null) {
            return false;
        }
        if (redirectPath.endsWith("-fake")
                || origPath.startsWith("/proc/")
                || origPath.endsWith("/cmdline")
                || origPath.endsWith("/maps")
                || origPath.endsWith("/mounts")
                || origPath.endsWith("/mountinfo")
                || origPath.endsWith("/status")
                || origPath.endsWith(".apk")
                || origPath.endsWith(".so")
                || origPath.endsWith(".jar")
                || origPath.endsWith(".dex")
                || origPath.endsWith(".conf")) {
            return false;
        }
        return true;
    }

    public void addRedirect(String origPath, String redirectPath) {
        if (TextUtils.isEmpty(origPath) || TextUtils.isEmpty(redirectPath) || mRedirectMap.get(origPath) != null)
            return;

        mTrieTree.add(origPath);
        mRedirectMap.put(origPath, redirectPath);
        if (shouldCreateDirectory(origPath, redirectPath)) {
            File redirectFile = new File(redirectPath);
            if (!redirectFile.exists()) {
                FileUtils.mkdirs(redirectPath);
            }
        }
        NativeCore.addIORule(origPath, redirectPath);
    }

    public void addBlackRedirect(String path) {
        if (TextUtils.isEmpty(path))
            return;
        sBlackTree.add(path);
    }

    public String redirectPath(String path) {
        if (TextUtils.isEmpty(path))
            return path;
        if (Boolean.TRUE.equals(sInProcSanitize.get())) {
            return path;
        }
        if (path.contains("/blackbox/")) {
            return path;
        }
        if (isBlockedPath(path)) {
            return "/system/bin/__non_existent_blackbox_file__";
        }
        String search = sBlackTree.search(path);
        if (!TextUtils.isEmpty(search))
            return search;

        String key = mTrieTree.search(path);
        if (!TextUtils.isEmpty(key))
            path = path.replace(key, Objects.requireNonNull(mRedirectMap.get(key)));

        return path;
    }

    public File redirectPath(File path) {
        if (path == null)
            return null;
        String pathStr = path.getAbsolutePath();
        return new File(redirectPath(pathStr));
    }

    public String redirectPath(String path, Map<String, String> rule) {
        if (TextUtils.isEmpty(path))
            return path;

        String key = mTrieTree.search(path);
        if (!TextUtils.isEmpty(key))
            path = path.replace(key, Objects.requireNonNull(rule.get(key)));

        return path;
    }

    public File redirectPath(File path, Map<String, String> rule) {
        if (path == null)
            return null;
        String pathStr = path.getAbsolutePath();
        return new File(redirectPath(pathStr, rule));
    }

    public void enableRedirect(Context context) {
        Map<String, String> rule = new LinkedHashMap<>();
        Set<String> blackRule = new HashSet<>();
        String packageName = context.getPackageName();

        try {
            ApplicationInfo packageInfo = BlackBoxCore.getBPackageManager().getApplicationInfo(packageName, PackageManager.GET_META_DATA, BlackBoxCore.getUserId());
            int systemUserId = BlackBoxCore.getHostUserId();
            rule.put(String.format("/data/data/%s/lib", packageName), packageInfo.nativeLibraryDir);
            rule.put(String.format("/data/user/%d/%s/lib", systemUserId, packageName), packageInfo.nativeLibraryDir);

            String deDataDir = BEnvironment.getDeDataDir(packageName, BlackBoxCore.getUserId()).getAbsolutePath();
            FileUtils.mkdirs(deDataDir);
            FileUtils.mkdirs(new File(deDataDir, "cache").getAbsolutePath());
            FileUtils.mkdirs(new File(deDataDir, "code_cache").getAbsolutePath());
            FileUtils.mkdirs(new File(packageInfo.dataDir, "cache").getAbsolutePath());
            FileUtils.mkdirs(new File(packageInfo.dataDir, "code_cache").getAbsolutePath());
            FileUtils.mkdirs(new File(packageInfo.dataDir, "files").getAbsolutePath());
            FileUtils.mkdirs(new File(packageInfo.dataDir, "databases").getAbsolutePath());
            FileUtils.mkdirs(new File(packageInfo.dataDir, "shared_prefs").getAbsolutePath());

            rule.put(String.format("/data/data/%s", packageName), packageInfo.dataDir);
            rule.put(String.format("/data/user/%d/%s", systemUserId, packageName), packageInfo.dataDir);
            rule.put(String.format("/data/user/0/%s", packageName), packageInfo.dataDir);
            rule.put(String.format("/data/user_de/%d/%s", systemUserId, packageName), deDataDir);
            rule.put(String.format("/data/user_de/0/%s", packageName), deDataDir);

            File profilesRoot = new File(BEnvironment.getVirtualRoot(), "profiles");
            FileUtils.mkdirs(profilesRoot.getAbsolutePath());
            rule.put("/data/misc/profiles", profilesRoot.getAbsolutePath());

            File profilesCurDir = new File(profilesRoot, String.format("cur/%d/%s", BlackBoxCore.getUserId(), packageName));
            File profilesRefDir = new File(profilesRoot, String.format("ref/%d/%s", BlackBoxCore.getUserId(), packageName));
            FileUtils.mkdirs(profilesCurDir.getAbsolutePath());
            FileUtils.mkdirs(profilesRefDir.getAbsolutePath());
            rule.put(String.format("/data/misc/profiles/cur/%d/%s", BlackBoxCore.getUserId(), packageName), profilesCurDir.getAbsolutePath());
            rule.put(String.format("/data/misc/profiles/ref/%d/%s", BlackBoxCore.getUserId(), packageName), profilesRefDir.getAbsolutePath());

            if (BlackBoxCore.getContext().getExternalCacheDir() != null && context.getExternalCacheDir() != null) {
                File external = BEnvironment.getExternalUserDir(BlackBoxCore.getUserId());
                rule.put("/sdcard", external.getAbsolutePath());
                rule.put(String.format("/storage/emulated/%d", systemUserId), external.getAbsolutePath());

                blackRule.add("/sdcard/Pictures");
                blackRule.add(String.format("/storage/emulated/%d/Pictures", systemUserId));
            }
            if (BlackBoxCore.get().isHideRoot()) {
                hideRoot(rule);
            }
            proc(rule, packageName);
        } catch (Exception e) {
            e.printStackTrace();
        }
        for (String key : rule.keySet()) {
            get().addRedirect(key, rule.get(key));
        }
        for (String s : blackRule) {
            get().addBlackRedirect(s);
        }
        NativeCore.enableIO();
    }

    private void hideRoot(Map<String, String> rule) {
        for (String blocked : BLOCKED_PATHS) {
            rule.put(blocked, blocked + "-fake");
        }
    }

    private static boolean isSuspiciousMapsLine(String line) {
        return line.contains("libblackbox.so")
                || line.contains("libdobby")
                || line.contains("XposedBridge.jar")
                || line.contains("edxposed")
                || line.contains("lsposed")
                || line.contains("riru")
                || line.contains("zygisk")
                || line.contains("frida")
                || line.contains("gum-js-loop")
                || line.contains("magisk")
                || line.contains("substrate");
    }

    private static boolean isSuspiciousMountLine(String line) {
        return line.contains("magisk")
                || line.contains("/ksu")
                || line.contains("apatch")
                || line.contains("riru")
                || line.contains("zygisk")
                || line.contains("xposed")
                || line.contains("lsposed")
                || line.contains("/debug_ramdisk");
    }

    private static void writeSanitizedProcFiles(File procDir, String hostPkg, String appPkg) {
        sInProcSanitize.set(Boolean.TRUE);
        try {
            // 1. Sanitize /proc/self/maps
            File mapsOut = new File(procDir, "maps");
            try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream("/proc/self/maps"), StandardCharsets.UTF_8));
                 BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(mapsOut), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (isSuspiciousMapsLine(line)) {
                        continue;
                    }
                    if (hostPkg != null && line.contains(hostPkg)) {
                        line = line.replace(hostPkg, appPkg != null ? appPkg : hostPkg);
                    }
                    bw.write(line);
                    bw.newLine();
                }
            } catch (Throwable ignored) {
            }

            // 2. Sanitize /proc/self/status
            File statusOut = new File(procDir, "status");
            try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream("/proc/self/status"), StandardCharsets.UTF_8));
                 BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(statusOut), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (line.startsWith("TracerPid:")) {
                        bw.write("TracerPid:\t0");
                    } else if (line.startsWith("Name:") && appPkg != null) {
                        String shortName = appPkg.length() > 15 ? appPkg.substring(appPkg.length() - 15) : appPkg;
                        bw.write("Name:\t" + shortName);
                    } else {
                        bw.write(line);
                    }
                    bw.newLine();
                }
            } catch (Throwable ignored) {
            }

            // 3. Sanitize /proc/self/mounts
            File mountsOut = new File(procDir, "mounts");
            try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream("/proc/self/mounts"), StandardCharsets.UTF_8));
                 BufferedWriter bw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(mountsOut), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    if (isSuspiciousMountLine(line)) {
                        continue;
                    }
                    bw.write(line);
                    bw.newLine();
                }
            } catch (Throwable ignored) {
            }
        } finally {
            sInProcSanitize.set(Boolean.FALSE);
        }
    }

    private void proc(Map<String, String> rule, String fallbackPkgName) {
        int appPid = BlackBoxCore.getAppPid();
        int pid = Process.myPid();
        String selfProc = "/proc/self/";
        String proc = "/proc/" + pid + "/";

        File procDir = BEnvironment.getProcDir(appPid);
        FileUtils.mkdirs(procDir.getAbsolutePath());
        File cmdlineFile = new File(procDir, "cmdline");
        if (cmdlineFile.isDirectory()) {
            FileUtils.deleteDir(cmdlineFile);
        }
        String procName = BActivityThread.getAppProcessName();
        if (TextUtils.isEmpty(procName)) {
            procName = fallbackPkgName;
        }
        try {
            if (!TextUtils.isEmpty(procName)) {
                byte[] nameBytes = procName.getBytes(StandardCharsets.UTF_8);
                byte[] cmdBytes = new byte[Math.max(nameBytes.length + 1, 64)];
                System.arraycopy(nameBytes, 0, cmdBytes, 0, nameBytes.length);
                FileUtils.writeToFile(cmdBytes, cmdlineFile);
            }
        } catch (Throwable ignored) {
        }

        String cmdline = cmdlineFile.getAbsolutePath();
        rule.put(proc + "cmdline", cmdline);
        rule.put(selfProc + "cmdline", cmdline);


    }
}

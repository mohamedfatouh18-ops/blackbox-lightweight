package top.niunaijun.blackbox.core.system.pm.installer;

import java.io.File;
import java.io.IOException;

import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.core.system.pm.BPackageSettings;
import top.niunaijun.blackbox.entity.pm.InstallOption;
import top.niunaijun.blackbox.utils.FileUtils;
import top.niunaijun.blackbox.utils.NativeUtils;


public class CopyExecutor implements Executor {

    @Override
    public int exec(BPackageSettings ps, InstallOption option, int userId) {
        try {
            File baseApk = new File(ps.pkg.baseCodePath);
            File appLibDir = BEnvironment.getAppLibDir(ps.pkg.packageName);
            NativeUtils.copyNativeLib(baseApk, appLibDir);

            // Also extract native libraries from any sibling Split APKs (e.g. split_config.arm64_v8a.apk)
            File parentDir = baseApk.getParentFile();
            if (parentDir != null && parentDir.exists() && parentDir.isDirectory()) {
                File[] siblings = parentDir.listFiles();
                if (siblings != null) {
                    for (File sibling : siblings) {
                        String name = sibling.getName();
                        if (sibling.isFile() && name.endsWith(".apk") && !sibling.equals(baseApk)
                                && (name.startsWith("split") || name.contains("config"))) {
                            try {
                                NativeUtils.copyNativeLib(sibling, appLibDir);
                            } catch (Throwable ignored) {
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (!option.isFlag(InstallOption.FLAG_SYSTEM)) {
                return -1;
            }
        }
        if (option.isFlag(InstallOption.FLAG_STORAGE)) {
            File origFile = new File(ps.pkg.baseCodePath);
            File newFile = BEnvironment.getBaseApkDir(ps.pkg.packageName);
            try {
                if (option.isFlag(InstallOption.FLAG_URI_FILE)) {
                    boolean b = FileUtils.renameTo(origFile, newFile);
                    if (!b) {
                        FileUtils.copyFile(origFile, newFile);
                    }
                } else {
                    FileUtils.copyFile(origFile, newFile);
                }
                newFile.setReadOnly();
                ps.pkg.baseCodePath = newFile.getAbsolutePath();
            } catch (IOException e) {
                e.printStackTrace();
                return -1;
            }
        }
        return 0;
    }
}

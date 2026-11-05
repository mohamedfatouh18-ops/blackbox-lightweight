package top.niunaijun.blackbox.core.system.pm.installer;

import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.core.system.pm.BPackageSettings;
import top.niunaijun.blackbox.entity.pm.InstallOption;
import top.niunaijun.blackbox.utils.FileUtils;


public class CreatePackageExecutor implements Executor {

    @Override
    public int exec(BPackageSettings ps, InstallOption option, int userId) {
        java.io.File appDir = BEnvironment.getAppDir(ps.pkg.packageName);
        java.io.File baseApk = BEnvironment.getBaseApkDir(ps.pkg.packageName);
        if (ps.pkg.baseCodePath == null || !ps.pkg.baseCodePath.equals(baseApk.getAbsolutePath())) {
            FileUtils.deleteDir(appDir);
        }
        FileUtils.mkdirs(appDir);
        FileUtils.mkdirs(BEnvironment.getAppLibDir(ps.pkg.packageName));
        return 0;
    }
}

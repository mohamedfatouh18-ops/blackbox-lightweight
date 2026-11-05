package top.niunaijun.blackbox.core.env;

import android.content.ComponentName;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import top.niunaijun.blackbox.BlackBoxCore;


public class AppSystemEnv {
    private static final List<String> sSystemPackages = new ArrayList<>();
    private static final Set<String> sSuPackages = new HashSet<>();
    private static final List<String> sPreInstallPackages = new ArrayList<>();

    static {
        sSystemPackages.add("android");
        sSystemPackages.add("com.google.android.webview");
        sSystemPackages.add("com.google.android.webview.dev");
        sSystemPackages.add("com.google.android.webview.beta");
        sSystemPackages.add("com.google.android.webview.canary");
        sSystemPackages.add("com.android.webview");
        sSystemPackages.add("com.android.camera");
        sSystemPackages.add("com.android.talkback");
        sSystemPackages.add("com.miui.gallery");
        sSystemPackages.add("com.google.android.inputmethod.latin");
        sSystemPackages.add("com.huawei.webview");
        sSystemPackages.add("com.coloros.safecenter");

        // Root, Magisk, KernelSU, APatch, Xposed, LSPosed, Frida, and Cloner packages to hide from virtual apps
        String[] hiddenPkgs = new String[]{
                "com.noshufou.android.su",
                "com.noshufou.android.su.elite",
                "eu.chainfire.supersu",
                "eu.chainfire.supersu.pro",
                "com.koushikdutta.superuser",
                "com.thirdparty.superuser",
                "com.yellowes.su",
                "com.koushikdutta.rommanager",
                "com.koushikdutta.rommanager.license",
                "com.dimonvideo.luckypatcher",
                "com.chelpus.lackypatch",
                "com.ramdroid.appquarantine",
                "com.ramdroid.appquarantinepro",
                "com.devadvance.rootcloak",
                "com.devadvance.rootcloakplus",
                "de.robv.android.xposed.installer",
                "org.meowcat.edxposed.manager",
                "org.lsposed.manager",
                "top.canyie.dreamland.manager",
                "me.weishu.exp",
                "me.weishu.kernelsu",
                "me.bmax.apatch",
                "com.saurik.substrate",
                "com.zachspong.temprootremovejb",
                "com.amphoras.hidemyroot",
                "com.amphoras.hidemyrootadfree",
                "com.formyhm.hiderootPremium",
                "com.formyhm.hideroot",
                "me.phh.superuser",
                "com.kingouser.com",
                "com.topjohnwu.magisk",
                "io.github.vvb2060.magisk",
                "io.github.huskydg.magisk",
                "rikka.sui",
                "moe.shizuku.privileged.api",
                "com.lody.virtual",
                "io.va.exposed",
                "io.va.exposed64",
                "com.excelliance.dualaid",
                "com.lbe.parallel",
                "com.dual.dualspace",
                "com.ludashi.superboost",
                "top.niunaijun.blackboxa",
                "top.niunaijun.blackboxa32",
                "top.niunaijun.blackboxa64"
        };
        for (String pkg : hiddenPkgs) {
            sSuPackages.add(pkg);
        }
    }

    public static boolean isOpenPackage(String packageName) {
        if (packageName == null) return false;
        if (packageName.equals(BlackBoxCore.getHostPkg())) return true;
        return sSystemPackages.contains(packageName)
                || packageName.equals("com.android.chrome")
                || packageName.equals("com.google.android.apps.chrome")
                || packageName.equals("org.chromium.webview_shell")
                || packageName.equals("com.android.htmlviewer");
    }

    public static boolean isOpenPackage(ComponentName componentName) {
        return componentName != null && isOpenPackage(componentName.getPackageName());
    }

    public static boolean isBlackPackage(String packageName) {
        if (packageName == null) return false;
        return sSuPackages.contains(packageName);
    }

    public static List<String> getPreInstallPackages() {
        return sPreInstallPackages;
    }
}

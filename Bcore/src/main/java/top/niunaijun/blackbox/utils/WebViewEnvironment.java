package top.niunaijun.blackbox.utils;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.os.Build;
import android.webkit.WebView;

import java.util.Arrays;
import java.util.List;

/**
 * Read-only diagnostics for the WebView provider available to the host Android
 * process. This does not install, replace, or claim to virtualize a provider.
 */
public final class WebViewEnvironment {
    private static final List<String> KNOWN_PROVIDERS = Arrays.asList(
            "com.google.android.webview",
            "com.android.webview",
            "com.huawei.webview",
            "com.google.android.webview.beta",
            "com.google.android.webview.dev",
            "com.google.android.webview.canary"
    );

    private WebViewEnvironment() {
    }

    public static Report inspect(Context context) {
        if (context == null) {
            return new Report(false, null, null, "Context unavailable");
        }

        String providerPackage = null;
        String versionName = null;
        String error = null;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                PackageInfo provider = WebView.getCurrentWebViewPackage();
                if (provider != null) {
                    providerPackage = provider.packageName;
                    versionName = provider.versionName;
                }
            } catch (Throwable t) {
                error = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage());
            }
        }

        if (providerPackage == null) {
            for (String candidate : KNOWN_PROVIDERS) {
                try {
                    PackageInfo info = context.getPackageManager().getPackageInfo(candidate, 0);
                    if (info.applicationInfo != null
                            && (info.applicationInfo.flags & ApplicationInfo.FLAG_ENABLED) != 0
                            && info.applicationInfo.enabled) {
                        providerPackage = candidate;
                        versionName = info.versionName;
                        break;
                    }
                } catch (Exception ignored) {
                    // Candidate is not installed or not visible to this process.
                }
            }
        }

        boolean available = providerPackage != null;
        String message = available
                ? "Host WebView provider detected; virtual-process loading still requires runtime testing."
                : (error == null
                    ? "No visible WebView provider was detected."
                    : "WebView provider lookup failed: " + error);

        return new Report(available, providerPackage, versionName, message);
    }

    public static final class Report {
        public final boolean available;
        public final String packageName;
        public final String versionName;
        public final String message;

        public Report(boolean available, String packageName, String versionName, String message) {
            this.available = available;
            this.packageName = packageName;
            this.versionName = versionName;
            this.message = message;
        }
    }
}

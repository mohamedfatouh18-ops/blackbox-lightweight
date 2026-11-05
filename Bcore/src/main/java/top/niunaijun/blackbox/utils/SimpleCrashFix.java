package top.niunaijun.blackbox.utils;

import android.os.Looper;

import top.niunaijun.blackbox.BlackBoxCore;


public class SimpleCrashFix {
    private static final String TAG = "SimpleCrashFix";
    private static boolean sIsInstalled = false;

    public static void installSimpleFix() {
        if (sIsInstalled) {
            return;
        }

        try {
            installGlobalExceptionHandler();
            installContextWrapperHook();
            sIsInstalled = true;
            Slog.d(TAG, "Essential crash fix installed successfully");
        } catch (Exception e) {
            Slog.e(TAG, "Failed to install essential crash fix: " + e.getMessage(), e);
        }
    }

    private static boolean isRecoverableException(Throwable throwable) {
        return isGooglePlayServicesCrash(throwable)
                || isWebViewCrash(throwable)
                || isAttributionSourceCrash(throwable);
    }

    private static void keepMainLooperAlive(Thread thread, Thread.UncaughtExceptionHandler fallbackHandler) {
        Looper mainLooper = Looper.getMainLooper();
        if (mainLooper != null && thread == mainLooper.getThread()) {
            while (true) {
                try {
                    Looper.loop();
                } catch (Throwable t) {
                    if (isRecoverableException(t)) {
                        Slog.w(TAG, "Recovered subsequent main-thread exception: " + t.getMessage());
                        continue;
                    }
                    if (fallbackHandler != null) {
                        fallbackHandler.uncaughtException(thread, t);
                    }
                    return;
                }
            }
        }
    }

    private static void installGlobalExceptionHandler() {
        try {
            final Thread.UncaughtExceptionHandler currentHandler = Thread.getDefaultUncaughtExceptionHandler();

            Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
                @Override
                public void uncaughtException(Thread thread, Throwable throwable) {
                    if (isRecoverableException(throwable)) {
                        Slog.w(TAG, "Caught recoverable crash in thread " + thread.getName() + ": " + throwable.getMessage());
                        try {
                            BlackBoxCore.get().sendLogs("CRASH DETECTED (Recovered): " + throwable.getMessage(), true);
                        } catch (Throwable ignored) {
                        }
                        keepMainLooperAlive(thread, currentHandler);
                        return;
                    }

                    Slog.e(TAG, "Uncaught exception in thread " + thread.getName() + ": " + throwable.getMessage(), throwable);
                    try {
                        BlackBoxCore.get().sendLogs("FATAL CRASH (Uncaught): " + throwable.getMessage(), false);
                    } catch (Throwable ignored) {
                    }

                    if (currentHandler != null) {
                        currentHandler.uncaughtException(thread, throwable);
                    }
                }
            });

            Slog.d(TAG, "Global exception handler installed successfully");
        } catch (Exception e) {
            Slog.e(TAG, "Failed to install global exception handler: " + e.getMessage(), e);
        }
    }

    private static void installContextWrapperHook() {
        try {
            ContextWrapperHook.installHook();
        } catch (Exception e) {
            Slog.e(TAG, "Failed to install context wrapper hook: " + e.getMessage(), e);
        }
    }

    private static boolean isGooglePlayServicesCrash(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        String message = throwable.getMessage();
        if (message != null) {
            if (message.contains("Google Play Services")
                    || message.contains("GooglePlayServicesUtil")
                    || message.contains("GoogleApiAvailability")) {
                return true;
            }
        }
        StackTraceElement[] stackTrace = throwable.getStackTrace();
        if (stackTrace != null) {
            for (StackTraceElement element : stackTrace) {
                String className = element.getClassName();
                if (className.contains("GooglePlayServicesUtil")
                        || className.contains("GoogleApiAvailability")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isWebViewCrash(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        String message = throwable.getMessage();
        if (message != null && (message.contains("Using WebView from more than one process")
                || message.contains("WebViewDatabase")
                || message.contains("data directory"))) {
            return true;
        }
        return false;
    }

    private static boolean isAttributionSourceCrash(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        String message = throwable.getMessage();
        if (message != null) {
            return message.contains("AttributionSource")
                    || message.contains("Calling uid")
                    || message.contains("source uid")
                    || message.contains("UID mismatch");
        }
        return false;
    }
}

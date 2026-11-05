package top.niunaijun.blackbox.fake.service.context.providers;

import android.os.Bundle;
import android.os.IInterface;

import java.lang.reflect.Method;

import black.android.content.BRAttributionSource;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.fake.hook.ClassInvocationStub;
import top.niunaijun.blackbox.utils.AttributionSourceUtils;
import top.niunaijun.blackbox.utils.compat.ContextCompat;


public class SystemProviderStub extends ClassInvocationStub implements BContentProvider {
    private IInterface mBase;

    @Override
    public IInterface wrapper(IInterface contentProviderProxy, String appPkg) {
        mBase = contentProviderProxy;
        injectHook();
        return (IInterface) getProxyInvocation();
    }

    @Override
    protected Object getWho() {
        return mBase;
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
    }

    @Override
    protected void onBindMethod() {
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    public static Bundle checkSpoofedSettingsCall(Object[] args) {
        if (args == null) return null;
        String methodStr = null;
        String keyStr = null;
        for (Object arg : args) {
            if (arg instanceof String) {
                String s = (String) arg;
                if (s.startsWith("GET_secure") || s.startsWith("GET_global") || s.startsWith("GET_system")) {
                    methodStr = s;
                } else if (methodStr != null && keyStr == null) {
                    keyStr = s;
                    break;
                }
            }
        }
        if (methodStr != null && keyStr != null) {
            if ("adb_enabled".equals(keyStr)
                    || "development_settings_enabled".equals(keyStr)
                    || "mock_location".equals(keyStr)
                    || "allow_mock_location".equals(keyStr)
                    || "install_non_market_apps".equals(keyStr)
                    || "usb_mass_storage_enabled".equals(keyStr)) {
                Bundle spoofed = new Bundle();
                spoofed.putString("value", "0");
                return spoofed;
            }
        }
        return null;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        if ("asBinder".equals(method.getName())) {
            return method.invoke(mBase, args);
        }

        String methodName = method.getName();

        if ("call".equals(methodName)) {
            Bundle spoofed = checkSpoofedSettingsCall(args);
            if (spoofed != null) {
                return spoofed;
            }
            if (args != null && args.length > 0) {
                if (args[0] instanceof String) {
                    String first = (String) args[0];
                    if (!isSystemProviderAuthority(first) && !first.startsWith("GET_") && !first.startsWith("PUT_")) {
                        args[0] = BlackBoxCore.getHostPkg();
                    }
                }
                AttributionSourceUtils.fixAttributionSourceInArgs(args);
            }
            return method.invoke(mBase, args);
        }

        if (args != null && args.length > 0) {
            Object arg = args[0];
            if (arg instanceof String) {
                String authority = (String) arg;
                if (!isSystemProviderAuthority(authority)) {
                    args[0] = BlackBoxCore.getHostPkg();
                }
            } else if (arg != null) {
                Class<?> attrSourceClass = BRAttributionSource.getRealClass();
                if (attrSourceClass != null && arg.getClass().getName().equals(attrSourceClass.getName())) {
                    ContextCompat.fixAttributionSourceState(arg, BlackBoxCore.getHostUid());
                }
            }
            AttributionSourceUtils.fixAttributionSourceInArgs(args);
        }
        return method.invoke(mBase, args);
    }

    private boolean isSystemProviderAuthority(String authority) {
        if (authority == null) return false;

        return authority.equals("settings") ||
               authority.equals("settings_global") ||
               authority.equals("settings_secure") ||
               authority.equals("settings_system") ||
               authority.equals("media") ||
               authority.equals("downloads") ||
               authority.equals("contacts") ||
               authority.equals("call_log") ||
               authority.equals("telephony") ||
               authority.equals("calendar") ||
               authority.equals("browser") ||
               authority.equals("user_dictionary") ||
               authority.equals("applications") ||
               authority.startsWith("com.android.") ||
               authority.startsWith("android.");
    }
}

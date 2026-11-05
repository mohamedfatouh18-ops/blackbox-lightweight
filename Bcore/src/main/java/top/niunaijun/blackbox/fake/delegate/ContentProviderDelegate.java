package top.niunaijun.blackbox.fake.delegate;

import android.net.Uri;
import android.os.Build;
import android.os.IInterface;
import android.util.ArrayMap;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

import black.android.app.BRActivityThread;
import black.android.app.BRActivityThreadProviderClientRecordP;
import black.android.app.BRIActivityManagerContentProviderHolder;
import black.android.content.BRContentProviderHolderOreo;
import black.android.providers.BRSettingsContentProviderHolder;
import black.android.providers.BRSettingsGlobal;
import black.android.providers.BRSettingsNameValueCache;
import black.android.providers.BRSettingsNameValueCacheOreo;
import black.android.providers.BRSettingsSecure;
import black.android.providers.BRSettingsSystem;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.fake.service.context.providers.ContentProviderStub;
import top.niunaijun.blackbox.fake.service.context.providers.SystemProviderStub;
import top.niunaijun.blackbox.proxy.ProxyManifest;
import top.niunaijun.blackbox.utils.compat.BuildCompat;


public class ContentProviderDelegate {
    public static final String TAG = "ContentProviderDelegate";
    private static final Set<String> sInjected = new HashSet<>();

    private static IInterface createProviderWrapper(IInterface iInterface, String auth) {
        if (iInterface == null || iInterface instanceof Proxy) {
            return iInterface;
        }
        switch (auth) {
            case "media":
            case "telephony":
            case "settings":
            case "settings_global":
            case "settings_system":
            case "settings_secure":
                return new SystemProviderStub().wrapper(iInterface, BlackBoxCore.getHostPkg());
            default:
                return new ContentProviderStub().wrapper(iInterface, BlackBoxCore.getHostPkg());
        }
    }

    public static void update(Object holder, String auth) {
        if (holder == null) {
            return;
        }
        IInterface iInterface;
        if (BuildCompat.isOreo()) {
            iInterface = BRContentProviderHolderOreo.get(holder).provider();
        } else {
            iInterface = BRIActivityManagerContentProviderHolder.get(holder).provider();
        }

        if (iInterface == null || iInterface instanceof Proxy)
            return;
        IInterface bContentProvider = createProviderWrapper(iInterface, auth);
        if (BuildCompat.isOreo()) {
            BRContentProviderHolderOreo.get(holder)._set_provider(bContentProvider);
        } else {
            BRIActivityManagerContentProviderHolder.get(holder)._set_provider(bContentProvider);
        }
    }

    @SuppressWarnings("unchecked")
    public static void init() {
        clearSettingProvider();

        try {
            BlackBoxCore.getContext().getContentResolver().call(Uri.parse("content://settings"), "", null, null);
        } catch (Throwable ignored) {
        }
        Object activityThread = BlackBoxCore.mainThread();
        ArrayMap<Object, Object> map = (ArrayMap<Object, Object>) BRActivityThread.get(activityThread).mProviderMap();
        if (map == null) {
            return;
        }

        for (Object value : map.values()) {
            if (value == null) continue;
            String[] mNames = BRActivityThreadProviderClientRecordP.get(value).mNames();
            if (mNames == null || mNames.length <= 0) {
                continue;
            }
            String providerName = mNames[0];
            if (providerName == null || ProxyManifest.isProxy(providerName)) {
                continue;
            }
            if (!sInjected.contains(providerName)) {
                final IInterface iInterface = BRActivityThreadProviderClientRecordP.get(value).mProvider();
                if (iInterface == null || iInterface instanceof Proxy) {
                    continue;
                }
                sInjected.add(providerName);
                BRActivityThreadProviderClientRecordP.get(value)._set_mProvider(createProviderWrapper(iInterface, providerName));
                BRActivityThreadProviderClientRecordP.get(value)._set_mNames(new String[]{providerName});
            }
        }
    }

    public static void clearSettingProvider() {
        Object cache;
        cache = BRSettingsSystem.get().sNameValueCache();
        if (cache != null) {
            clearContentProvider(cache);
        }
        cache = BRSettingsSecure.get().sNameValueCache();
        if (cache != null) {
            clearContentProvider(cache);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1 && BRSettingsGlobal.getRealClass() != null) {
            cache = BRSettingsGlobal.get().sNameValueCache();
            if (cache != null) {
                clearContentProvider(cache);
            }
        }
    }

    private static void clearContentProvider(Object cache) {
        if (BuildCompat.isOreo()) {
            Object holder = BRSettingsNameValueCacheOreo.get(cache).mProviderHolder();
            if (holder != null) {
                BRSettingsContentProviderHolder.get(holder)._set_mContentProvider(null);
            }
        } else {
            BRSettingsNameValueCache.get(cache)._set_mContentProvider(null);
        }
    }
}

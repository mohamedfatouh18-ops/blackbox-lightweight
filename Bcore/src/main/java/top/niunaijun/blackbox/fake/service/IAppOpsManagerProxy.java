package top.niunaijun.blackbox.fake.service;

import android.app.AppOpsManager;
import android.content.Context;
import android.os.IBinder;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import black.android.app.BRAppOpsManager;
import black.android.os.BRServiceManager;
import black.com.android.internal.app.BRIAppOpsServiceStub;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.fake.hook.BinderInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.utils.MethodParameterUtils;
import top.niunaijun.blackbox.utils.Slog;


public class IAppOpsManagerProxy extends BinderInvocationStub {
    public IAppOpsManagerProxy() {
        super(BRServiceManager.get().getService(Context.APP_OPS_SERVICE));
    }

    @Override
    protected Object getWho() {
        IBinder call = BRServiceManager.get().getService(Context.APP_OPS_SERVICE);
        return BRIAppOpsServiceStub.get().asInterface(call);
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
        if (BRAppOpsManager.get(null)._check_mService() != null) {
            AppOpsManager appOpsManager = (AppOpsManager) BlackBoxCore.getContext().getSystemService(Context.APP_OPS_SERVICE);
            try {
                BRAppOpsManager.get(appOpsManager)._set_mService(getProxyInvocation());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        replaceSystemService(Context.APP_OPS_SERVICE);
    }

    private static Object createAllowedResult(Method method, Object[] args) {
        Class<?> returnType = method.getReturnType();
        if (returnType == void.class || returnType == Void.class) {
            return null;
        }
        if (returnType == int.class || returnType == Integer.class) {
            return AppOpsManager.MODE_ALLOWED;
        }
        if (returnType == boolean.class || returnType == Boolean.class) {
            return true;
        }
        if (returnType != null && "android.app.SyncNotedAppOp".equals(returnType.getName())) {
            int opCode = 0;
            if (args != null && args.length > 0 && args[0] instanceof Integer) {
                opCode = (Integer) args[0];
            }
            String pkg = BlackBoxCore.getHostPkg();
            if (args != null) {
                for (Object arg : args) {
                    if (arg instanceof String && !((String) arg).isEmpty()) {
                        pkg = (String) arg;
                        break;
                    }
                }
            }
            try {
                for (Constructor<?> ctor : returnType.getDeclaredConstructors()) {
                    ctor.setAccessible(true);
                    Class<?>[] pts = ctor.getParameterTypes();
                    if (pts.length == 4 && pts[0] == int.class && pts[1] == int.class
                            && pts[2] == String.class && pts[3] == String.class) {
                        return ctor.newInstance(AppOpsManager.MODE_ALLOWED, opCode, null, pkg);
                    }
                    if (pts.length == 3 && pts[0] == int.class && pts[1] == String.class && pts[2] == String.class) {
                        return ctor.newInstance(opCode, null, pkg);
                    }
                    if (pts.length == 2 && pts[0] == int.class && pts[1] == String.class) {
                        return ctor.newInstance(opCode, null);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String methodName = method.getName();

        if (methodName.startsWith("finish")) {
            return createAllowedResult(method, args);
        }

        if ((methodName.startsWith("check") || methodName.startsWith("note") || methodName.startsWith("start"))
                && !methodName.startsWith("startWatching")) {
            return createAllowedResult(method, args);
        }

        try {
            MethodParameterUtils.replaceFirstAppPkg(args);
            MethodParameterUtils.replaceLastUid(args);
            return super.invoke(proxy, method, args);
        } catch (Throwable e) {
            Slog.w(TAG, "AppOps invoke fallback for " + methodName + ": " + e.getMessage());
            return createAllowedResult(method, args);
        }
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    @ProxyMethod("noteProxyOperation")
    public static class NoteProxyOperation extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("checkPackage")
    public static class CheckPackage extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("checkOperation")
    public static class CheckOperation extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("checkOperationForDevice")
    public static class CheckOperationForDevice extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("noteOperation")
    public static class NoteOperation extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("checkOpNoThrow")
    public static class CheckOpNoThrow extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("startOp")
    public static class StartOp extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("startOpNoThrow")
    public static class StartOpNoThrow extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("startOperation")
    public static class StartOperation extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("finishOp")
    public static class FinishOp extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("noteOp")
    public static class NoteOp extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }

    @ProxyMethod("noteOpNoThrow")
    public static class NoteOpNoThrow extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            return createAllowedResult(method, args);
        }
    }
}

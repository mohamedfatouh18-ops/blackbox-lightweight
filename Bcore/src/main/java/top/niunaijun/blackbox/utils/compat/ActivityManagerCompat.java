package top.niunaijun.blackbox.utils.compat;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import java.lang.reflect.Method;

import black.android.app.BRActivity;
import black.android.app.BRActivityClient;
import black.android.app.BRActivityManagerNative;
import black.android.app.BRIActivityManager;
import black.android.app.BRIActivityManagerL;
import black.android.app.BRIActivityManagerN;

public class ActivityManagerCompat {
    public static final int SERVICE_DONE_EXECUTING_ANON = 0;
    public static final int SERVICE_DONE_EXECUTING_START = 1;
    public static final int SERVICE_DONE_EXECUTING_STOP = 2;

    public static final int INTENT_SENDER_BROADCAST = 1;
    public static final int INTENT_SENDER_ACTIVITY = 2;
    public static final int INTENT_SENDER_ACTIVITY_RESULT = 3;
    public static final int INTENT_SENDER_SERVICE = 4;

    public static final int USER_OP_SUCCESS = 0;

    public static final int START_FLAG_DEBUG = 1 << 1;
    public static final int START_FLAG_TRACK_ALLOCATION = 1 << 2;
    public static final int START_FLAG_NATIVE_DEBUGGING = 1 << 3;

    public static int getTaskForActivity(IBinder token, boolean onlyRoot) {
        try {
            Object am = BRActivityManagerNative.get().getDefault();
            if (am != null) {
                Integer res = BRIActivityManager.get(am).getTaskForActivity(token, onlyRoot);
                if (res != null) {
                    return res;
                }
            }
        } catch (Throwable ignored) {
        }
        if (BuildCompat.isS()) {
            try {
                Object client = BRActivityClient.get().getInstance();
                if (client != null) {
                    Method m = client.getClass().getMethod("getTaskForActivity", IBinder.class, boolean.class);
                    Object res = m.invoke(client, token, onlyRoot);
                    if (res instanceof Integer) {
                        return (Integer) res;
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                Object controller = BRActivityClient.get().getActivityClientController();
                if (controller != null) {
                    Method m = controller.getClass().getMethod("getTaskForActivity", IBinder.class, boolean.class);
                    Object res = m.invoke(controller, token, onlyRoot);
                    if (res instanceof Integer) {
                        return (Integer) res;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return 0;
    }

    public static boolean finishActivity(IBinder token, int code, Intent data) {
        if (BuildCompat.isS()) {
            try {
                Object client = BRActivityClient.get().getInstance();
                if (client != null) {
                    for (Method m : client.getClass().getMethods()) {
                        if ("finishActivity".equals(m.getName())) {
                            Class<?>[] pts = m.getParameterTypes();
                            if (pts.length == 4) {
                                Object res = m.invoke(client, token, code, data, 0);
                                if (res instanceof Boolean) {
                                    return (Boolean) res;
                                }
                            } else if (pts.length == 5) {
                                Object res = m.invoke(client, token, code, data, 0, false);
                                if (res instanceof Boolean) {
                                    return (Boolean) res;
                                }
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Boolean res = BRIActivityManagerN.get(BRActivityManagerNative.get().getDefault()).finishActivity(
                        token, code, data, 0);
                if (res != null) {
                    return res;
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                Boolean res = BRIActivityManagerL.get(BRActivityManagerNative.get().getDefault()).finishActivity(
                        token, code, data, false);
                if (res != null) {
                    return res;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static void setActivityOrientation(Activity activity, int orientation) {
        try {
            activity.setRequestedOrientation(orientation);
        } catch (Throwable e) {
            try {
                Activity parent = BRActivity.get(activity).mParent();
                while (parent != null) {
                    Activity tmp = BRActivity.get(parent).mParent();
                    if (tmp != null) {
                        parent = tmp;
                    } else {
                        break;
                    }
                }
                IBinder token = parent != null ? BRActivity.get(parent).mToken() : BRActivity.get(activity).mToken();
                if (BuildCompat.isS()) {
                    try {
                        Object client = BRActivityClient.get().getInstance();
                        if (client != null) {
                            Method m = client.getClass().getMethod("setRequestedOrientation", IBinder.class, int.class);
                            m.invoke(client, token, orientation);
                            return;
                        }
                    } catch (Throwable ignored) {
                    }
                }
                BRIActivityManager.get(BRActivityManagerNative.get().getDefault()).setRequestedOrientation(token, orientation);
            } catch (Throwable ignored) {
            }
        }
    }
}

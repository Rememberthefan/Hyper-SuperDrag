// SPDX-License-Identifier: GPL-3.0-or-later
package com.github.leaf.hyperportal.system;

import android.content.Context;
import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;
import com.github.leaf.hyperportal.util.PortalLog;

import java.lang.reflect.Method;
import java.util.List;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModuleInterface;

/**
 * AICR 4.13.2 added an AccessGuardUtils UID/signature check in
 * AiCrCoreService$2.onTransact.  The ordinary HyperPortal UID is rejected with
 * "onTransact denied for uid".  The module is deliberately scoped to
 * com.xiaomi.aicr; allow only HyperPortal (and system) through while leaving
 * every other caller on the original vendor check.
 */
public final class AicrAccessHook {

    private static final String TAG = "HyperPortal/AicrAccess";
    private static volatile XposedInterface sXposed;
    private static volatile boolean sLogConfigRegistered;
    private static int sLogConfigRevision;

    private AicrAccessHook() {
    }

    public static void init(XposedInterface xposed, XposedModuleInterface.PackageLoadedParam param) {
        sXposed = xposed;
        try {
            ClassLoader loader = param.getDefaultClassLoader();
            Class<?> guard = Class.forName("u8", false, loader);
            for (Method method : guard.getDeclaredMethods()) {
                if (!"a".equals(method.getName())) {
                    continue;
                }
                Class<?>[] types = method.getParameterTypes();
                if (types.length == 1 && types[0] == Context.class
                        && method.getReturnType() == boolean.class) {
                    xposed.hook(method)
                            .setId("aicr-access-guard")
                            .intercept(AicrAccessHook::onAccessGuard);
                    PortalLog.i(TAG, "hooked AICR AccessGuardUtils: " + method);
                    return;
                }
            }
            PortalLog.w(TAG, "AICR AccessGuardUtils method not found");
        } catch (Throwable t) {
            PortalLog.w(TAG, "install AICR access hook failed", t);
        }
    }

    private static Object onAccessGuard(XposedInterface.Chain chain) throws Throwable {
        try {
            List<Object> args = chain.getArgs();
            Context context = null;
            if (args != null && !args.isEmpty() && args.get(0) instanceof Context) {
                context = (Context) args.get(0);
            }
            try {
                ensureLogConfig(context);
            } catch (Throwable ignored) {
                // Logging configuration must never change the access-guard verdict.
            }
            int callingUid = Binder.getCallingUid();
            if (callingUid == Process.SYSTEM_UID || isAllowedUid(context, callingUid)) {
                PortalLog.i(TAG, "allow AICR OCR caller uid=" + callingUid);
                return true;
            }
        } catch (Throwable t) {
            PortalLog.w(TAG, "AICR access guard inspect failed", t);
        }
        return chain.proceed();
    }

    /** The OCR host has no overlay/config consumer, so subscribe when its context becomes available. */
    private static void ensureLogConfig(Context context) {
        if (context == null || sLogConfigRegistered) return;
        synchronized (AicrAccessHook.class) {
            if (sLogConfigRegistered) return;
            Context application = context.getApplicationContext();
            final Context app = application != null ? application : context;
            IntentFilter filter = new IntentFilter("dev.dragshare.fusion.ACTION_CONFIG_CHANGED");
            filter.addAction("dev.dragshare.fusion.ACTION_CONFIG_SNAPSHOT");
            app.registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context ctx, Intent intent) {
                    if (intent != null && intent.hasExtra(PortalLog.KEY_LOG_LEVEL)) {
                        synchronized (AicrAccessHook.class) {
                            sLogConfigRevision++;
                            PortalLog.setLevel(intent.getIntExtra(
                                    PortalLog.KEY_LOG_LEVEL, PortalLog.DEFAULT_LEVEL));
                        }
                    }
                }
            }, filter, Context.RECEIVER_EXPORTED);
            sLogConfigRegistered = true;
            final int revision = sLogConfigRevision;
            Thread loader = new Thread(() -> {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
                Bundle config = null;
                try {
                    config = app.getContentResolver().call(Uri.parse(
                            "content://dev.dragshare.fusion.files"), "getLogConfig", null, null);
                } catch (Throwable ignored) {
                }
                synchronized (AicrAccessHook.class) {
                    if (revision == sLogConfigRevision && config != null
                            && config.containsKey(PortalLog.KEY_LOG_LEVEL)) {
                        PortalLog.setLevel(config.getInt(PortalLog.KEY_LOG_LEVEL, PortalLog.DEFAULT_LEVEL));
                    }
                }
            }, "HyperPortal-OcrLogConfig");
            loader.setDaemon(true);
            loader.start();
        }
    }

    private static boolean isAllowedUid(Context context, int uid) {
        if (context == null) {
            return false;
        }
        try {
            PackageManager pm = context.getPackageManager();
            return pm.getPackageUid("dev.dragshare.fusion", 0) == uid
                    || pm.getPackageUid("com.android.systemui", 0) == uid;
        } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
            return false;
        }
    }
}

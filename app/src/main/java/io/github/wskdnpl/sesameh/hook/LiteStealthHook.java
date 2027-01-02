package io.github.wskdnpl.sesameh.hook;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.wskdnpl.sesameh.util.Log;
import io.github.wskdnpl.sesameh.util.XHelpers;
import io.github.wskdnpl.sesameh.util.compat.XC_MethodHook;

/**
 * 支付宝 :lite 系列进程里的轻量隐形 hook。
 *
 * <p>游戏容器 XRiverActivity 常运行在 :lite1 独立进程，主进程的静态状态无法传递过去。
 * 这里只读取主进程写入的隐形标记文件：标记有效期间把全尺寸容器移出屏幕，标记消失后自动关闭。
 * 不依赖模块主逻辑，避免 :lite 进程未初始化完整上下文时出问题。
 *
 * <p>与 {@code SesameSportsWindow} 的 alpha=0 隐形不同，这里必须保持 alpha=1：
 * 乐园真实试玩只认容器页面自己发出的游玩事件，透明窗口会被 WebView 判成不可见而停掉渲染。
 */
public final class LiteStealthHook {

    /** 与 SesameSportsWindow.STEALTH_MARKER 保持一致。 */
    private static final String MARKER = "sesame_stealth_until";
    private static final String TAG = "STEALTH";

    /** 隐形有效期内每个未命中白名单的子进程页面类名只报一次，便于补齐真实容器类名。 */
    private static final java.util.Set<String> reportedSkippedClasses =
            java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    /** 同一个容器会经过 onCreate/onResume 多个阶段；按 Activity 去重，避免重复创建巡检循环。 */
    private static final Map<Activity, Boolean> hiddenActivities =
            Collections.synchronizedMap(new WeakHashMap<>());

    private LiteStealthHook() {
    }

    public static void install(ClassLoader classLoader) {
        try {
            XHelpers.findAndHookMethod("android.app.Instrumentation", classLoader,
                    "callActivityOnCreate", Activity.class, Bundle.class, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            applyIfMarked((Activity) param.args[0]);
                        }

                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            // onCreate 可能重设 Window 参数；在其返回后、首帧绘制前再补一次。
                            applyIfMarked((Activity) param.args[0]);
                        }
                    });
            XHelpers.findAndHookMethod("android.app.Instrumentation", classLoader,
                    "callActivityOnResume", Activity.class, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            applyIfMarked((Activity) param.args[0]);
                        }
                    });
            Log.record("乐园试玩🫥[子进程] 隐形 Hook 已安装");
        } catch (Throwable t) {
            Log.err(TAG, "乐园试玩🫥[子进程] 隐形 Hook 安装失败", t);
        }
    }

    private static void applyIfMarked(Activity activity) {
        if (activity == null || markerUntil(activity) <= System.currentTimeMillis()) {
            return;
        }
        String name = activity.getClass().getName();
        if (!isContainer(activity)) {
            if (reportedSkippedClasses.add(name)) {
                Log.record("乐园试玩🫥[子进程] 待命中但未命中容器: " + name);
            }
            return;
        }
        boolean first = hiddenActivities.put(activity, Boolean.TRUE) == null;
        if (first) {
            Log.record("乐园试玩🫥[子进程] 命中容器, 创建阶段即开始隐形: " + name);
        }
        runOnUi(activity, () -> applyHidden(activity));
        if (first) {
            postHide(activity, 80L);
            postHide(activity, 260L);
            postHide(activity, 700L);
            postHide(activity, 1500L);
            watch(activity);
        }
    }

    /** 与 SesameSportsWindow.isH5Container 保持一致，避免子进程打开的容器漏网。 */
    private static boolean isContainer(Activity activity) {
        String name = activity.getClass().getName();
        return name.contains("H5Activity")
                || name.contains("H5PageActivity")
                || name.contains("XRiverActivity")
                || name.contains("Nebula")
                || name.contains("nebulacore")
                || name.contains("nebulax")
                || name.contains("SchemeLauncherActivity");
    }

    private static long markerUntil(Activity activity) {
        try {
            File file = new File(activity.getFilesDir(), MARKER);
            if (!file.exists()) {
                return 0L;
            }
            String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8).trim();
            return Long.parseLong(text);
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    private static void runOnUi(final Activity activity, final Runnable task) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            task.run();
        } else {
            activity.runOnUiThread(task);
        }
    }

    private static void postHide(final Activity activity, long delayMs) {
        if (activity.getMainLooper() == null) {
            return;
        }
        Handler handler = new Handler(activity.getMainLooper());
        handler.postDelayed(() -> applyHidden(activity), delayMs);
    }

    private static void applyHidden(Activity activity) {
        try {
            Window window = activity.getWindow();
            if (window == null) {
                return;
            }
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.width = WindowManager.LayoutParams.MATCH_PARENT;
            lp.height = WindowManager.LayoutParams.MATCH_PARENT;
            lp.gravity = Gravity.TOP | Gravity.START;
            lp.x = activity.getResources().getDisplayMetrics().widthPixels;
            lp.y = 0;
            lp.alpha = 1f;
            lp.dimAmount = 0f;
            lp.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
            window.setAttributes(lp);
            View decor = window.getDecorView();
            if (decor != null) {
                decor.setAlpha(1f);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void watch(final Activity activity) {
        if (activity.getMainLooper() == null) {
            return;
        }
        Handler handler = new Handler(activity.getMainLooper());
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                try {
                    if (activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                    long until = markerUntil(activity);
                    if (until <= System.currentTimeMillis()) {
                        reportedSkippedClasses.clear();
                        hiddenActivities.remove(activity);
                        activity.finish();
                        return;
                    }
                    applyHidden(activity);
                    handler.postDelayed(this, 1500L);
                } catch (Throwable ignored) {
                }
            }
        };
        handler.postDelayed(runnable, 1200L);
    }
}

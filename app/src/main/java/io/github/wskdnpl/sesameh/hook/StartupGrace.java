package io.github.wskdnpl.sesameh.hook;

import java.util.function.LongSupplier;

/**
 * 启动 / 清后台后立即重开的「前台让路窗口」状态机（纯逻辑，不依赖 Android 与任务实现）。
 *
 * <p>支付宝被从最近任务划掉时，常驻前台服务按保活约定继续运行，旧任务链及其子线程不会立刻消失；
 * 此时立刻点开支付宝，前台 Activity 渲染会与旧任务、新一轮初始化同时争抢 CPU / 内存 / 网络，
 * 表现就是「很卡、首次有概率闪退、等十来秒才正常」。
 *
 * <p>本类只负责判定时间窗口与给出降级参数，具体的停任务、延后排期、延迟装 Hook 由调用方执行：
 * <ol>
 *   <li>冷启动后 {@link #COLD_GRACE_MS} 内让路；</li>
 *   <li>{@link #onTaskRemoved()} 标记用户划掉了任务；若 {@link #TASK_REMOVED_RESUME_WINDOW_MS}
 *       内再次观察到前台（{@link #onForegroundObserved()}），再让路 {@link #RESUME_GRACE_MS}；</li>
 *   <li>窗口内旧任务等待缩短、并发降为 1、森林并发收取禁用、非关键 Hook 与任务派发延后到窗口结束；
 *       窗口结束后一切自动恢复，不改用户任何配置。</li>
 * </ol>
 */
public final class StartupGrace {

    /** 冷启动后的前台让路时长 */
    public static final long COLD_GRACE_MS = 5_000L;
    /** 「划掉后台后立刻重开」的前台让路时长（覆盖用户反馈的十来秒恢复期） */
    public static final long RESUME_GRACE_MS = 10_000L;
    /** 划掉后台后多久内再次进入前台仍视为「立刻重开」 */
    public static final long TASK_REMOVED_RESUME_WINDOW_MS = 25_000L;

    /** 让路窗口内等待旧任务退出的上限（常规窗口过长会放大启动卡顿） */
    public static final long FAST_TASK_STOP_WAIT_MS = 3_000L;
    /** 常规重载 / 切号时等待旧任务退出的上限 */
    public static final long NORMAL_TASK_STOP_WAIT_MS = 10_000L;

    private static LongSupplier clock = System::currentTimeMillis;
    private static final long processStartAt = clock.getAsLong();
    private static volatile long graceUntil = processStartAt + COLD_GRACE_MS;
    private static volatile long lastTaskRemovedAt = 0L;
    private static volatile boolean resumeArmed = false;
    private static volatile String reason = "冷启动";

    private StartupGrace() {
    }

    private static long now() {
        return clock.getAsLong();
    }

    /** 用户从最近任务划掉支付宝：服务仍保活，但记下时刻并准备识别紧接着的前台重开 */
    public static void onTaskRemoved() {
        lastTaskRemovedAt = now();
        resumeArmed = true;
    }

    /**
     * 观察到宿主真正回到前台。
     *
     * @return true 表示本次是「划掉后立刻重开」，调用方应立即收束旧任务并延长让路窗口；
     *         重复调用或超过识别窗口时返回 false，避免前台热路径反复触发
     */
    public static boolean onForegroundObserved() {
        long current = now();
        long removed = lastTaskRemovedAt;
        if (!resumeArmed || removed <= 0L || current - removed > TASK_REMOVED_RESUME_WINDOW_MS) {
            return false;
        }
        resumeArmed = false;
        lastTaskRemovedAt = 0L;
        graceUntil = Math.max(graceUntil, current + RESUME_GRACE_MS);
        reason = "清后台后立即重开";
        return true;
    }

    /** 当前是否处于前台让路窗口 */
    public static boolean isActive() {
        return now() < graceUntil;
    }

    /** 让路窗口剩余毫秒数，已结束返回 0 */
    public static long remainMillis() {
        return Math.max(0L, graceUntil - now());
    }

    /** 当前让路原因，仅用于日志归因 */
    public static String reason() {
        return reason;
    }

    /** 重载 / 切号时等待旧任务线程退出的超时：让路窗口内缩短，避免卡住新初始化 */
    public static long taskStopWaitMillis() {
        return isActive() ? FAST_TASK_STOP_WAIT_MS : NORMAL_TASK_STOP_WAIT_MS;
    }

    /** 让路窗口内最多只放行一个模型，避免新旧两代任务叠加 */
    public static int effectiveConcurrencyLimit(int configured) {
        return isActive() ? 1 : configured;
    }

    /** 让路窗口内森林好友收取强制串行，即使打开了「并发收取」也不放大启动峰值 */
    public static int effectiveForestParallelLines(int configured) {
        return isActive() ? 1 : configured;
    }

    /** 非关键 Hook 的延迟安装时刻：不得早于让路窗口结束 */
    public static long deferHookUntilAfterGrace(long baseDelayMs) {
        return Math.max(Math.max(0L, baseDelayMs), remainMillis() + 500L);
    }

    /** 供单元测试注入可控时钟。 */
    static void setClockForTest(LongSupplier testClock) {
        clock = testClock == null ? System::currentTimeMillis : testClock;
    }

    /** 供单元测试重置全部状态。 */
    static void resetForTest(long startAt) {
        clock = System::currentTimeMillis;
        lastTaskRemovedAt = 0L;
        resumeArmed = false;
        reason = "冷启动";
        graceUntil = startAt + COLD_GRACE_MS;
    }
}

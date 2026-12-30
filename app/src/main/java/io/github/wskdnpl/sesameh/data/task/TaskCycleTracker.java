package io.github.wskdnpl.sesameh.data.task;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

import io.github.wskdnpl.sesameh.data.Model;
import io.github.wskdnpl.sesameh.data.ModelType;
import io.github.wskdnpl.sesameh.entity.IdAndName;
import io.github.wskdnpl.sesameh.util.FileUtil;
import io.github.wskdnpl.sesameh.util.Log;

/**
 * 任务周期执行闸门 + 今日运行统计（按账号持久化，UI 进程与宿主注入进程共用同一份文件）。
 *
 * <p>解决「每次重启支付宝全部任务都重跑一遍」：
 * <ol>
 *   <li>首次执行（没有运行记录）时全跑一遍；</li>
 *   <li>之后只有距上一次完整执行达到设定小时数（默认 6 小时）才再全跑；</li>
 *   <li>跨自然日（0 点）时重置周期计时，当天第一次执行重新全跑一遍；</li>
 *   <li>「免周期限制任务」（默认含「森林」收能量）每轮都照常执行；</li>
 *   <li>记录上次运行时间与今日已运行 / 失败 / 被周期跳过的任务，输出独立汇总日志。</li>
 * </ol>
 *
 * <p>本类刻意不引用 {@code UserIdMap} / {@code ApplicationHook}（UI 进程没有 libxposed），
 * uid 由调用方传入；也不直接读 {@code BaseModel} 静态字段，配置值由调用方传入，便于单元测试。
 */
public final class TaskCycleTracker {

    private static final long MIN_INTERVAL_HOURS = 1L;
    private static final long MAX_INTERVAL_HOURS = 168L;
    /** 汇总日志最短写入间隔，避免同一轮多个任务收尾时刷屏 */
    private static final long SUMMARY_LOG_INTERVAL_MS = 3_000L;

    /** 每个账号独立节流，避免一个账号的汇总日志抑制另一个账号。 */
    private static final java.util.concurrent.ConcurrentHashMap<String, Long> lastSummaryLogAt =
            new java.util.concurrent.ConcurrentHashMap<>();

    private TaskCycleTracker() {
    }

    /** 供「免周期限制任务」多选项使用的任务名条目 */
    public static final class TaskOption extends IdAndName {
        public TaskOption(String name) {
            this.id = name;
            this.name = name;
        }
    }

    /** 账号级状态：跨天清空当日集合并重置周期计时（0 点后首次全跑），保留上次运行时间。 */
    public static final class State {
        public String day = "";
        public boolean hasRunOnce = false;
        public long lastFullRunAt = 0L;
        public long lastRunAt = 0L;
        public final Set<String> ran = new LinkedHashSet<>();
        public final Set<String> failed = new LinkedHashSet<>();
        public final Set<String> throttled = new LinkedHashSet<>();
    }

    /** 默认免周期限制任务：森林（含收取好友能量），能量不等 6 小时 */
    public static Set<String> defaultExemptTasks() {
        Set<String> set = new LinkedHashSet<>();
        set.add("森林");
        return set;
    }

    /** 全部可配置的任务名（用于「免周期限制任务」列表） */
    public static List<TaskOption> taskOptions() {
        List<TaskOption> options = new ArrayList<>();
        Set<String> names = new LinkedHashSet<>();
        try {
            for (Model model : Model.getModelArray()) {
                if (model != null && ModelType.TASK == model.getType()
                        && model.getName() != null && names.add(model.getName())) {
                    options.add(new TaskOption(model.getName()));
                }
            }
        } catch (Throwable ignored) {
            // UI 进程模型未初始化时返回空列表，不影响页面渲染
        }
        Collections.sort(options);
        return options;
    }

    public static long clampIntervalHours(int hours) {
        return Math.max(MIN_INTERVAL_HOURS, Math.min(MAX_INTERVAL_HOURS, hours));
    }

    private static String todayKey(long nowMs) {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyyMMdd", Locale.ROOT);
        fmt.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        return fmt.format(new Date(nowMs));
    }

    /** 展示用时间：yyyy-MM-dd HH:mm:ss（Asia/Shanghai） */
    public static String formatTime(long atMs) {
        if (atMs <= 0L) {
            return "尚未运行";
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
        fmt.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        return fmt.format(new Date(atMs));
    }

    private static File stateFile(String uid) {
        // uid 为空时 FileUtil 回退主目录，UI 进程与宿主进程路径一致
        return FileUtil.getTaskCycleFile(uid);
    }

    /**
     * 跨天（0 点）重置周期锚点：视为当天尚未执行，下一次轮次会全跑；
     * 当日运行集合由调用方按新的一天重新统计，{@code lastRunAt} 保留用于展示「上次运行」。
     */
    static void applyDayRollover(State state, boolean sameDay) {
        if (state == null || sameDay) {
            return;
        }
        state.hasRunOnce = false;
        state.lastFullRunAt = 0L;
    }

    /** 读取状态；跨天自动重置当日集合与周期计时。读失败返回空状态，绝不阻塞任务。 */
    public static synchronized State load(String uid, long nowMs) {
        State state = new State();
        String today = todayKey(nowMs);
        state.day = today;
        try {
            File file = stateFile(uid);
            String text = file.exists() ? FileUtil.readFromFile(file) : "";
            if (text != null && !text.trim().isEmpty()) {
                JSONObject json = new JSONObject(text);
                state.hasRunOnce = json.optBoolean("hasRunOnce", false);
                state.lastFullRunAt = json.optLong("lastFullRunAt", 0L);
                state.lastRunAt = json.optLong("lastRunAt", 0L);
                if (today.equals(json.optString("day", ""))) {
                    readSet(json.optJSONArray("ran"), state.ran);
                    readSet(json.optJSONArray("failed"), state.failed);
                    readSet(json.optJSONArray("throttled"), state.throttled);
                } else {
                    // 跨天（0 点）重置周期计时：清零锚点并视为「今日尚未执行」，
                    // 当天第一次轮次会重新全跑一遍，之后当天内仍按设定小时数节流。
                    applyDayRollover(state, false);
                }
            }
        } catch (Throwable ignored) {
            // 文件损坏时按首次运行处理，不抛给调度链
        }
        return state;
    }

    private static void readSet(JSONArray array, Set<String> target) {
        if (array == null) {
            return;
        }
        for (int i = 0; i < array.length(); i++) {
            String value = array.optString(i, "");
            if (!value.isEmpty()) {
                target.add(value);
            }
        }
    }

    private static JSONArray writeSet(Set<String> values) {
        JSONArray array = new JSONArray();
        for (String value : values) {
            array.put(value);
        }
        return array;
    }

    private static void save(String uid, State state) {
        try {
            JSONObject json = new JSONObject();
            json.put("day", state.day);
            json.put("hasRunOnce", state.hasRunOnce);
            json.put("lastFullRunAt", state.lastFullRunAt);
            json.put("lastRunAt", state.lastRunAt);
            json.put("ran", writeSet(state.ran));
            json.put("failed", writeSet(state.failed));
            json.put("throttled", writeSet(state.throttled));
            FileUtil.write2File(json.toString(), stateFile(uid));
        } catch (Throwable ignored) {
            // 写盘失败只影响下次重启后的判定，不能影响本轮任务
        }
    }

    /**
     * 本轮是否允许执行完整批次。
     * <p>首次执行（hasRunOnce=false）一定全跑；之后按 {@code intervalHours} 节流。
     * 到点或首次时顺带记下 {@code lastFullRunAt}，避免重启后重复判定为首次。
     */
    public static synchronized boolean shouldRunFullBatch(String uid, long nowMs,
                                                          int intervalHours, boolean enabled) {
        if (!enabled) {
            return true;
        }
        State state = load(uid, nowMs);
        boolean run = shouldRunFullBatch(state, nowMs, intervalHours);
        save(uid, state);
        return run;
    }

    /**
     * 手动/切号触发的完整批次执行后调用：重新起算周期计时，后续自动轮次按这次执行时间节流。
     */
    public static synchronized void markFullBatchRan(String uid, long nowMs) {
        State state = load(uid, nowMs);
        applyFullBatchRan(state, nowMs);
        save(uid, state);
    }

    /** 纯状态变更，便于单测：把周期锚点刷新为本次完整执行的开始时间 */
    static void applyFullBatchRan(State state, long nowMs) {
        if (state == null) {
            return;
        }
        state.hasRunOnce = true;
        state.lastFullRunAt = nowMs;
    }

    /** 纯判定逻辑，便于单测：首次必跑，之后按小时间隔节流 */
    static boolean shouldRunFullBatch(State state, long nowMs, int intervalHours) {
        if (!state.hasRunOnce) {
            state.hasRunOnce = true;
            state.lastFullRunAt = nowMs;
            return true;
        }
        long intervalMs = clampIntervalHours(intervalHours) * 3_600_000L;
        if (nowMs - state.lastFullRunAt >= intervalMs) {
            state.lastFullRunAt = nowMs;
            return true;
        }
        return false;
    }

    /** 任务是否属于免周期限制（每轮都跑），例如收取能量 */
    public static boolean isExempt(String taskName, Collection<String> exemptTasks) {
        return taskName != null && exemptTasks != null && exemptTasks.contains(taskName);
    }

    /** 记录某个任务本轮真正跑过（含失败），并刷新「上次运行」时间 */
    public static synchronized void markTaskRan(String uid, String taskName, long nowMs, boolean failed) {
        if (taskName == null || taskName.isEmpty()) {
            return;
        }
        State state = load(uid, nowMs);
        state.ran.add(taskName);
        state.throttled.remove(taskName);
        if (failed) {
            state.failed.add(taskName);
        } else {
            state.failed.remove(taskName);
        }
        state.lastRunAt = nowMs;
        save(uid, state);
    }

    /** 记录某个任务因周期间隔未到而被跳过（用于汇总里写明「哪些没有运行」的原因） */
    public static synchronized void markTaskThrottled(String uid, String taskName, long nowMs) {
        if (taskName == null || taskName.isEmpty()) {
            return;
        }
        State state = load(uid, nowMs);
        if (state.ran.contains(taskName)) {
            return;
        }
        state.throttled.add(taskName);
        save(uid, state);
    }

    /** 配置-基础页展示的「上次运行」文案 */
    public static String lastRunText(String uid) {
        State state = load(uid, System.currentTimeMillis());
        if (state.lastRunAt <= 0L) {
            return "尚未运行；首次打开支付宝后将全部任务跑一遍";
        }
        return formatTime(state.lastRunAt) + "｜今日已运行 " + state.ran.size() + " 个任务"
                + (state.failed.isEmpty() ? "" : "，失败 " + state.failed.size() + " 个");
    }

    /**
     * 今日汇总文案：已开启 X 个、今天运行 R/T（真实数字替代占位文字）、未运行清单、失败清单。
     */
    public static String summaryText(String uid, Collection<String> enabledTasks, long nowMs) {
        return summaryText(load(uid, nowMs), enabledTasks, nowMs);
    }

    /** 纯汇总渲染，便于单测：已开启 X 个、今天运行 R/T、未运行与失败清单 */
    static String summaryText(State state, Collection<String> enabledTasks, long nowMs) {
        List<String> names = new ArrayList<>();
        if (enabledTasks != null) {
            for (String name : enabledTasks) {
                if (name != null && !name.isEmpty() && !names.contains(name)) {
                    names.add(name);
                }
            }
        }
        int total = names.size();
        List<String> notRun = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (String name : names) {
            if (state.ran.contains(name)) {
                if (state.failed.contains(name)) {
                    failed.add(name);
                }
            } else {
                notRun.add(name);
            }
        }
        int ranCount = total - notRun.size();
        StringBuilder sb = new StringBuilder();
        sb.append("任务汇总｜上次运行：").append(formatTime(state.lastRunAt));
        sb.append("｜已开启 ").append(total).append(" 个，今天运行 ")
                .append(ranCount).append('/').append(total)
                .append("，未运行 ").append(notRun.size())
                .append("，失败 ").append(failed.size());
        if (!notRun.isEmpty()) {
            sb.append("\n未运行：").append(join(notRun));
            List<String> throttled = new ArrayList<>();
            for (String name : notRun) {
                if (state.throttled.contains(name)) {
                    throttled.add(name);
                }
            }
            if (!throttled.isEmpty()) {
                sb.append("（周期未到 ").append(throttled.size()).append(" 个：")
                        .append(join(throttled)).append('）');
            }
        }
        if (!failed.isEmpty()) {
            sb.append("\n失败：").append(join(failed));
        }
        return sb.toString();
    }

    private static String join(List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                sb.append("、");
            }
            sb.append(names.get(i));
            if (i >= 19) {
                sb.append("等 ").append(names.size()).append(" 个");
                break;
            }
        }
        return sb.toString();
    }

    /** 当前已启用的任务名列表（用于汇总统计的分母） */
    public static List<String> enabledTaskNames() {
        List<String> names = new ArrayList<>();
        try {
            for (Model model : Model.getModelArray()) {
                if (model != null && ModelType.TASK == model.getType()
                        && model.isEnable() && model.getName() != null
                        && !names.contains(model.getName())) {
                    names.add(model.getName());
                }
            }
        } catch (Throwable ignored) {
        }
        return names;
    }

    /** 写入独立的「汇总」日志分类；同一账号短时间内只写一次，避免多任务同时收尾刷屏 */
    public static synchronized void logSummary(String uid, Collection<String> enabledTasks, long nowMs) {
        String key = uid == null ? "" : uid;
        Long previous = lastSummaryLogAt.putIfAbsent(key, nowMs);
        if (previous != null) {
            if (nowMs - previous < SUMMARY_LOG_INTERVAL_MS) {
                return;
            }
            if (!lastSummaryLogAt.replace(key, previous, nowMs)) {
                return;
            }
        }
        try {
            // 按行写：每行带独立时间戳前缀，日志页不会把多行揉成一条
            for (String line : summaryText(uid, enabledTasks, nowMs).split("\n")) {
                Log.summary(line);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 供单元测试重置节流时间戳。 */
    static void resetForTest() {
        synchronized (TaskCycleTracker.class) {
            lastSummaryLogAt.clear();
        }
    }
}

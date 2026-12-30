package io.github.wskdnpl.sesameh.data.task;

import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;

import io.github.wskdnpl.sesameh.util.FileUtil;

/**
 * 定时子任务（{@link ModelTask.ChildModelTask}）的跨进程待办持久化，按账号存
 * {@code pending_child_tasks.json}。
 *
 * <p>子任务本体是内存里的 lambda，进程重启/切号/清后台收束后会消失；这里只保存
 * 「哪个任务还有哪些未来到点的子任务（id + execTime）」。下次轮次发现某任务内存里没有待办、
 * 但磁盘有未到期记录时，会放行该任务跑一轮重新排程，从而恢复定时执行。
 *
 * <p>落盘门槛：距现在不足 {@link #MIN_PERSIST_DELAY_MS}（60 秒）的子任务不落盘——短延时刷新/重试
 * 任务数量多（如森林能量球）且重启后恢复意义有限，可避免频繁写盘。修改先合并进内存缓存，
 * 2 秒后由守护定时器批量刷盘；任务收尾、停止任务时会立即 flush。
 */
public final class ChildTaskStore {

    /** 距现在不足 60 秒的子任务不落盘 */
    static final long MIN_PERSIST_DELAY_MS = 60_000L;
    private static final String FILE_NAME = "pending_child_tasks.json";
    /** 合并写盘延迟 */
    private static final long FLUSH_DELAY_MS = 2_000L;

    private static final Object LOCK = new Object();
    /** uid（空串代表主目录） -> 完整 JSON 根（{"tasks":{任务名:{子任务id:execTime}}}） */
    private static final Map<String, JSONObject> CACHE = new LinkedHashMap<>();
    private static final Set<String> DIRTY = new HashSet<>();
    private static Timer timer;
    private static boolean flushScheduled = false;

    /** 仅单测注入临时目录用 */
    private static volatile File directoryOverride;

    private ChildTaskStore() {
    }

    private static String uidKey(String uid) {
        return uid == null ? "" : uid;
    }

    private static File storeFile(String uid) {
        File override = directoryOverride;
        if (override != null) {
            // 单测：每个账号独立文件，模拟真实账号目录隔离
            String name = uidKey(uid);
            return new File(override, (name.isEmpty() ? "default" : name) + "_" + FILE_NAME);
        }
        return FileUtil.getPendingChildTaskFile(uid);
    }

    private static String readText(File file) {
        try {
            if (file == null || !file.isFile()) {
                return "";
            }
            return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean writeText(File file, String text) {
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs() && !parent.isDirectory()) {
                return false;
            }
            Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (Throwable ignored) {
            // 写盘失败时保留 dirty 标记，后续 flush 再重试
            return false;
        }
    }

    private static JSONObject rootLocked(String uid) {
        String key = uidKey(uid);
        JSONObject cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        JSONObject root = new JSONObject();
        try {
            String text = readText(storeFile(uid));
            if (text != null && !text.trim().isEmpty()) {
                JSONObject parsed = new JSONObject(text);
                JSONObject tasks = parsed.optJSONObject("tasks");
                if (tasks != null) {
                    root.put("tasks", tasks);
                }
            }
        } catch (Throwable ignored) {
            // 文件损坏按空待办处理
        }
        CACHE.put(key, root);
        return root;
    }

    private static JSONObject tasksLocked(String uid) {
        JSONObject root = rootLocked(uid);
        JSONObject tasks = root.optJSONObject("tasks");
        if (tasks == null) {
            tasks = new JSONObject();
            try {
                root.put("tasks", tasks);
            } catch (Throwable ignored) {
            }
        }
        return tasks;
    }

    /**
     * 记录一个未来定时子任务。{@code execTimeMs} 距现在不足 60 秒时改为删除同 id 的旧记录
     * （短延时任务不落盘），因此同一 id 被即时任务顶替时也不会留下过期待办。
     */
    public static void record(String uid, String taskName, String childId, long execTimeMs) {
        record(uid, taskName, childId, execTimeMs, System.currentTimeMillis());
    }

    static void record(String uid, String taskName, String childId, long execTimeMs, long nowMs) {
        if (taskName == null || taskName.isEmpty() || childId == null || childId.isEmpty()) {
            return;
        }
        synchronized (LOCK) {
            try {
                JSONObject tasks = tasksLocked(uid);
                JSONObject task = tasks.optJSONObject(taskName);
                boolean changed = false;
                if (execTimeMs > nowMs + MIN_PERSIST_DELAY_MS) {
                    if (task == null) {
                        task = new JSONObject();
                        tasks.put(taskName, task);
                    }
                    if (task.optLong(childId, Long.MIN_VALUE) != execTimeMs) {
                        task.put(childId, execTimeMs);
                        changed = true;
                    }
                } else if (task != null && task.has(childId)) {
                    task.remove(childId);
                    if (task.length() == 0) {
                        tasks.remove(taskName);
                    }
                    changed = true;
                }
                if (changed) {
                    markDirtyLocked(uid);
                }
            } catch (Throwable ignored) {
                // 持久化异常不能影响任务调度
            }
        }
    }

    /** 子任务已完成/取消后移除记录；若同名新任务已重新登记，由调用方保证不误删 */
    public static void remove(String uid, String taskName, String childId) {
        if (taskName == null || taskName.isEmpty() || childId == null || childId.isEmpty()) {
            return;
        }
        synchronized (LOCK) {
            try {
                JSONObject tasks = tasksLocked(uid);
                JSONObject task = tasks.optJSONObject(taskName);
                if (task == null || !task.has(childId)) {
                    return;
                }
                task.remove(childId);
                if (task.length() == 0) {
                    tasks.remove(taskName);
                }
                markDirtyLocked(uid);
            } catch (Throwable ignored) {
            }
        }
    }

    /** 该账号下某任务还有多少个未到期的持久化定时子任务 */
    public static int pendingCount(String uid, String taskName, long nowMs) {
        if (taskName == null || taskName.isEmpty()) {
            return 0;
        }
        synchronized (LOCK) {
            try {
                JSONObject tasks = tasksLocked(uid);
                JSONObject task = tasks.optJSONObject(taskName);
                if (task == null) {
                    return 0;
                }
                int count = 0;
                Iterator<String> keys = task.keys();
                while (keys.hasNext()) {
                    String childId = keys.next();
                    if (task.optLong(childId, 0L) > nowMs) {
                        count++;
                    }
                }
                return count;
            } catch (Throwable ignored) {
                return 0;
            }
        }
    }

    /**
     * 用内存里当前仍未到期的子任务覆盖该任务的持久化记录（主任务正常跑完后调用）。
     * 传入空集合即清空该任务的旧待办，避免下一轮因残留记录误触发恢复重排。
     */
    public static void replaceTask(String uid, String taskName, Map<String, Long> pending) {
        replaceTask(uid, taskName, pending, System.currentTimeMillis());
    }

    static void replaceTask(String uid, String taskName, Map<String, Long> pending, long nowMs) {
        if (taskName == null || taskName.isEmpty()) {
            return;
        }
        synchronized (LOCK) {
            try {
                JSONObject tasks = tasksLocked(uid);
                JSONObject fresh = new JSONObject();
                if (pending != null) {
                    for (Map.Entry<String, Long> entry : pending.entrySet()) {
                        String id = entry.getKey();
                        Long execTime = entry.getValue();
                        if (id != null && !id.isEmpty() && execTime != null
                                && execTime > nowMs + MIN_PERSIST_DELAY_MS) {
                            fresh.put(id, execTime.longValue());
                        }
                    }
                }
                if (fresh.length() > 0) {
                    tasks.put(taskName, fresh);
                } else {
                    tasks.remove(taskName);
                }
                markDirtyLocked(uid);
                // 任务收尾时同步落盘：进程可能紧接着被杀，不能依赖 2 秒合并刷盘
                flushDirtyLocked();
            } catch (Throwable ignored) {
            }
        }
    }

    /** 立即把内存里的改动落盘（停止任务、任务收尾时调用，避免进程随后被杀来不及刷盘） */
    public static void flushNow() {
        synchronized (LOCK) {
            flushDirtyLocked();
        }
    }

    private static void markDirtyLocked(String uid) {
        DIRTY.add(uidKey(uid));
        if (!flushScheduled) {
            flushScheduled = true;
            try {
                if (timer == null) {
                    timer = new Timer("Sesame-ChildTaskStore", true);
                }
                timer.schedule(new TimerTask() {
                    @Override
                    public void run() {
                        flushNow();
                    }
                }, FLUSH_DELAY_MS);
            } catch (Throwable ignored) {
                flushScheduled = false;
            }
        }
    }

    private static void flushDirtyLocked() {
        flushScheduled = false;
        if (DIRTY.isEmpty()) {
            return;
        }
        List<String> uids = new ArrayList<>(DIRTY);
        for (String key : uids) {
            JSONObject root = CACHE.get(key);
            if (root == null) {
                DIRTY.remove(key);
                continue;
            }
            if (writeText(storeFile(key.isEmpty() ? null : key), root.toString())) {
                DIRTY.remove(key);
            }
        }
        // 写盘失败的 UID 保留在 DIRTY 中；重新安排一次延迟 flush。
        if (!DIRTY.isEmpty() && !flushScheduled) {
            flushScheduled = true;
            try {
                if (timer == null) timer = new Timer("Sesame-ChildTaskStore", true);
                timer.schedule(new TimerTask() {
                    @Override public void run() { flushNow(); }
                }, FLUSH_DELAY_MS);
            } catch (Throwable ignored) {
                flushScheduled = false;
            }
        }
    }

    /**
     * 单测用：改用临时目录并清空缓存；传入 null 恢复正式路径。
     */
    static void resetForTest(File directory) {
        synchronized (LOCK) {
            flushDirtyLocked();
            CACHE.clear();
            DIRTY.clear();
            flushScheduled = false;
            directoryOverride = directory;
        }
    }
}

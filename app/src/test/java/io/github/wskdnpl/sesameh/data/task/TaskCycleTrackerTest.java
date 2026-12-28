package io.github.wskdnpl.sesameh.data.task;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TaskCycleTrackerTest {

    private static final long BASE = 1_766_000_000_000L;

    @Test
    public void firstRunFullThenRespectsCustomInterval() {
        TaskCycleTracker.State state = new TaskCycleTracker.State();
        assertTrue("首次执行必须全部跑一遍", TaskCycleTracker.shouldRunFullBatch(state, BASE, 6));
        assertTrue(state.hasRunOnce);
        assertEquals(BASE, state.lastFullRunAt);

        assertFalse("未到6小时不应全跑", TaskCycleTracker.shouldRunFullBatch(state, BASE + 5 * 3_600_000L, 6));
        assertTrue("到6小时应再次全跑", TaskCycleTracker.shouldRunFullBatch(state, BASE + 6 * 3_600_000L, 6));
        assertEquals(BASE + 6 * 3_600_000L, state.lastFullRunAt);

        assertFalse("自定义10小时后未到间隔", TaskCycleTracker.shouldRunFullBatch(state, BASE + 12 * 3_600_000L, 10));
        assertTrue("自定义10小时到点", TaskCycleTracker.shouldRunFullBatch(state, BASE + 16 * 3_600_000L, 10));
        assertEquals(1L, TaskCycleTracker.clampIntervalHours(0));
        assertEquals(168L, TaskCycleTracker.clampIntervalHours(999));
    }

    @Test
    public void exemptTasksBypassCycle() {
        Set<String> defaults = TaskCycleTracker.defaultExemptTasks();
        assertTrue(defaults.contains("森林"));
        assertTrue(TaskCycleTracker.isExempt("森林", defaults));
        assertFalse(TaskCycleTracker.isExempt("庄园", defaults));
        assertFalse(TaskCycleTracker.isExempt(null, defaults));
        assertTrue(TaskCycleTracker.isExempt("庄园", Collections.singleton("庄园")));
    }

    @Test
    public void summaryPrintsRealNumbersAndUnrunFailedLists() {
        TaskCycleTracker.State state = new TaskCycleTracker.State();
        state.lastRunAt = BASE;
        state.ran.addAll(Arrays.asList("森林", "庄园"));
        state.failed.add("庄园");
        state.throttled.addAll(Arrays.asList("运动", "会员"));

        String text = TaskCycleTracker.summaryText(state,
                Arrays.asList("森林", "庄园", "运动", "会员", "物种"), BASE + 60_000L);
        assertTrue(text.contains("已开启 5 个，今天运行 2/5，未运行 3，失败 1"));
        assertTrue(text.contains("未运行：运动、会员、物种"));
        assertTrue(text.contains("（周期未到 2 个：运动、会员）"));
        assertTrue(text.contains("失败：庄园"));
        assertTrue(text.contains(TaskCycleTracker.formatTime(BASE)));
    }

    @Test
    public void manualFullBatchResetsCycleAnchor() {
        TaskCycleTracker.State state = new TaskCycleTracker.State();
        state.day = "20261228";
        state.hasRunOnce = true;
        state.lastFullRunAt = BASE;

        long manualAt = BASE + 2 * 3_600_000L;
        TaskCycleTracker.applyFullBatchRan(state, manualAt);

        assertTrue(state.hasRunOnce);
        assertEquals("手动执行后周期锚点应为本次时间", manualAt, state.lastFullRunAt);
        assertFalse("手动执行后按本次时间重新节流，未到6小时不再全跑",
                TaskCycleTracker.shouldRunFullBatch(state, manualAt + 5 * 3_600_000L, 6));
        assertTrue("手动执行后满6小时再全跑",
                TaskCycleTracker.shouldRunFullBatch(state, manualAt + 6 * 3_600_000L, 6));
    }

    @Test
    public void midnightRolloverResetsCycleButKeepsLastRunTime() {
        TaskCycleTracker.State state = new TaskCycleTracker.State();
        state.day = "20261228";
        state.hasRunOnce = true;
        state.lastFullRunAt = BASE;
        state.lastRunAt = BASE;
        state.ran.add("庄园");

        TaskCycleTracker.applyDayRollover(state, false);

        assertFalse("跨天后应视为当天尚未执行", state.hasRunOnce);
        assertEquals("跨天后周期锚点清零", 0L, state.lastFullRunAt);
        assertEquals("上次运行时间仍需保留用于展示", BASE, state.lastRunAt);
        assertTrue("0 点后第一次轮次必须全跑", TaskCycleTracker.shouldRunFullBatch(state, BASE + 1_800_000L, 6));
        assertFalse("当天内不会重复全跑", TaskCycleTracker.shouldRunFullBatch(state, BASE + 3_600_000L, 6));

        // 同一天调用不应重置
        TaskCycleTracker.applyDayRollover(state, true);
        assertTrue(state.hasRunOnce);
        assertTrue(state.lastFullRunAt > 0L);
    }

    @Test
    public void formatTimeHandlesMissingRecord() {
        assertEquals("尚未运行", TaskCycleTracker.formatTime(0L));
        String formatted = TaskCycleTracker.formatTime(BASE);
        assertTrue(formatted.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}"));
    }
}

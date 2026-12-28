package io.github.wskdnpl.sesameh.hook;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class StartupGraceTest {

    private AtomicLong now;

    @Before
    public void setUp() {
        now = new AtomicLong(1_000_000L);
        StartupGrace.resetForTest(now.get());
        StartupGrace.setClockForTest(now::get);
    }

    @After
    public void tearDown() {
        StartupGrace.resetForTest(System.currentTimeMillis());
    }

    @Test
    public void coldStartGraceDowngradesParamsThenRecovers() {
        assertTrue(StartupGrace.isActive());
        assertEquals(StartupGrace.FAST_TASK_STOP_WAIT_MS, StartupGrace.taskStopWaitMillis());
        assertEquals(1, StartupGrace.effectiveConcurrencyLimit(8));
        assertEquals(1, StartupGrace.effectiveForestParallelLines(10));
        assertTrue(StartupGrace.deferHookUntilAfterGrace(3_000L) > StartupGrace.remainMillis());
        assertEquals("冷启动", StartupGrace.reason());

        now.addAndGet(StartupGrace.COLD_GRACE_MS);
        assertFalse(StartupGrace.isActive());
        assertEquals(0L, StartupGrace.remainMillis());
        assertEquals(StartupGrace.NORMAL_TASK_STOP_WAIT_MS, StartupGrace.taskStopWaitMillis());
        assertEquals(8, StartupGrace.effectiveConcurrencyLimit(8));
        assertEquals(10, StartupGrace.effectiveForestParallelLines(10));
        assertEquals(3_000L, StartupGrace.deferHookUntilAfterGrace(3_000L));
    }

    @Test
    public void taskRemovedThenImmediateForegroundStartsResumeGraceOnce() {
        now.addAndGet(StartupGrace.COLD_GRACE_MS + 1_000L);
        assertFalse(StartupGrace.isActive());
        assertFalse(StartupGrace.onForegroundObserved());

        StartupGrace.onTaskRemoved();
        now.addAndGet(2_000L);
        assertTrue(StartupGrace.onForegroundObserved());
        assertFalse("重复回调不得再次延长窗口", StartupGrace.onForegroundObserved());
        assertTrue(StartupGrace.isActive());
        assertEquals("清后台后立即重开", StartupGrace.reason());
        assertEquals(1, StartupGrace.effectiveConcurrencyLimit(6));
        assertEquals(StartupGrace.FAST_TASK_STOP_WAIT_MS, StartupGrace.taskStopWaitMillis());

        now.addAndGet(StartupGrace.RESUME_GRACE_MS - 100L);
        assertTrue(StartupGrace.isActive());
        now.addAndGet(200L);
        assertFalse(StartupGrace.isActive());
        assertEquals(6, StartupGrace.effectiveConcurrencyLimit(6));
    }

    @Test
    public void lateForegroundAfterTaskRemovedIsNotTreatedAsImmediateReopen() {
        now.addAndGet(StartupGrace.COLD_GRACE_MS + 1_000L);
        StartupGrace.onTaskRemoved();
        now.addAndGet(StartupGrace.TASK_REMOVED_RESUME_WINDOW_MS + 1L);
        assertFalse(StartupGrace.onForegroundObserved());
        assertFalse(StartupGrace.isActive());
    }

    @Test
    public void deferHookRespectsBothBaseDelayAndGraceEnd() {
        long remain = StartupGrace.remainMillis();
        assertEquals(remain + 500L, StartupGrace.deferHookUntilAfterGrace(100L));
        assertTrue(StartupGrace.deferHookUntilAfterGrace(8_000L) >= 8_000L);
    }
}

package io.github.wskdnpl.sesameh.data.task;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class ChildTaskStoreTest {

    private static final long NOW = 1_766_000_000_000L;
    private static final long HOUR = 3_600_000L;

    private File dir;

    @Before
    public void setUp() throws Exception {
        dir = Files.createTempDirectory("child-task-store").toFile();
        ChildTaskStore.resetForTest(dir);
    }

    @After
    public void tearDown() {
        ChildTaskStore.resetForTest(null);
    }

    @Test
    public void futureChildTaskSurvivesReload() {
        ChildTaskStore.record("u1", "庄园", "FA|1", NOW + HOUR, NOW);
        ChildTaskStore.flushNow();
        // 模拟进程重启：清空内存缓存后从磁盘重读
        ChildTaskStore.resetForTest(dir);
        assertEquals(1, ChildTaskStore.pendingCount("u1", "庄园", NOW));
        assertEquals(0, ChildTaskStore.pendingCount("u2", "庄园", NOW));
    }

    @Test
    public void shortDelayTaskIsNotPersisted() {
        ChildTaskStore.record("u1", "森林", "CE|1", NOW + 30_000L, NOW);
        ChildTaskStore.flushNow();
        ChildTaskStore.resetForTest(dir);
        assertEquals(0, ChildTaskStore.pendingCount("u1", "森林", NOW));
    }

    @Test
    public void removeAndExpiryClearPending() {
        ChildTaskStore.record("u1", "庄园", "FA|1", NOW + HOUR, NOW);
        ChildTaskStore.record("u1", "庄园", "FA|2", NOW + 2 * HOUR, NOW);
        assertEquals(2, ChildTaskStore.pendingCount("u1", "庄园", NOW));
        ChildTaskStore.remove("u1", "庄园", "FA|1");
        ChildTaskStore.flushNow();
        ChildTaskStore.resetForTest(dir);
        assertEquals(1, ChildTaskStore.pendingCount("u1", "庄园", NOW));
        assertEquals("过期记录不再算未到期", 0,
                ChildTaskStore.pendingCount("u1", "庄园", NOW + 3 * HOUR));
    }

    @Test
    public void replaceTaskSyncsMemorySnapshotAndKeepsOtherTasks() {
        ChildTaskStore.record("u1", "庄园", "FA|old", NOW + HOUR, NOW);
        ChildTaskStore.record("u1", "森林", "CE|1", NOW + HOUR, NOW);

        Map<String, Long> pending = new LinkedHashMap<>();
        pending.put("FA|new", NOW + 2 * HOUR);
        pending.put("short", NOW + 10_000L);
        ChildTaskStore.replaceTask("u1", "庄园", pending, NOW);
        ChildTaskStore.flushNow();
        ChildTaskStore.resetForTest(dir);

        assertEquals(1, ChildTaskStore.pendingCount("u1", "庄园", NOW));
        assertEquals(1, ChildTaskStore.pendingCount("u1", "森林", NOW));

        ChildTaskStore.replaceTask("u1", "庄园", new LinkedHashMap<>(), NOW);
        ChildTaskStore.flushNow();
        ChildTaskStore.resetForTest(dir);
        assertEquals(0, ChildTaskStore.pendingCount("u1", "庄园", NOW));
        assertEquals(1, ChildTaskStore.pendingCount("u1", "森林", NOW));
    }
}

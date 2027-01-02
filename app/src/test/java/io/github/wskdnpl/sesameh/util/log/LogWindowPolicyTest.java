package io.github.wskdnpl.sesameh.util.log;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LogWindowPolicyTest {

    @Test
    public void recordPagesKeepEnoughRuns() {
        assertEquals(3000, LogWindowPolicy.entryLimit(500, true));
        assertEquals(5000, LogWindowPolicy.entryLimit(5000, true));
        assertEquals(3000, LogWindowPolicy.entryLimit(50, true));
    }

    @Test
    public void technicalPagesFollowSetting() {
        assertEquals(500, LogWindowPolicy.entryLimit(500, false));
        assertEquals(50, LogWindowPolicy.entryLimit(50, false));
        assertEquals(10000, LogWindowPolicy.entryLimit(20000, false));
    }

    @Test
    public void readBudgets() {
        assertEquals(1024L * 1024, LogWindowPolicy.tailReadBytes(500));
        assertEquals(3000L * 1024, LogWindowPolicy.tailReadBytes(3000));
        assertEquals(LogWindowPolicy.MAX_READ_BYTES, LogWindowPolicy.tailReadBytes(20000));
        assertEquals(4L * 1024 * 1024, LogWindowPolicy.anchorReadBytes(500));
        assertEquals(LogWindowPolicy.MAX_READ_BYTES, LogWindowPolicy.anchorReadBytes(10000));
    }
}

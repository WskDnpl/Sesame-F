package io.github.wskdnpl.sesameh.util.log;

/**
 * 日志查看器的显示窗口与读取预算策略（纯 JVM，便于 JUnit 回归）。
 *
 * <p>「显示条数」默认 500 对运行日志够用，但庄园/金豆一轮就能产出数百条结果记录，
 * 500 条窗口会把前几轮挤出，表现为「只显示最近运行的那一次」。
 * 因此结果型分类页设置兜底下限：即使配置仍是 500，也至少保留 {@link #RECORD_MIN_ENTRIES} 条；
 * 技术页（运行/抓包/异常）仍完全遵从用户设置，避免高频大日志拖慢页面。
 */
public final class LogWindowPolicy {

    /** 结果型分类页的最低条目窗口。 */
    public static final int RECORD_MIN_ENTRIES = 3000;

    /** 与「显示条数」滑块上限一致，避免异常配置值把内存撑爆。 */
    public static final int MAX_ENTRIES = 10000;

    /** 单段读取预算上限：8MB，避免异常大文件一次载入拖垮页面。 */
    public static final long MAX_READ_BYTES = 8L * 1024 * 1024;

    private LogWindowPolicy() {
    }

    /** 当前页实际保留的日志条数上限。 */
    public static int entryLimit(int configured, boolean recordPage) {
        int base = Math.min(MAX_ENTRIES, Math.max(1, configured));
        return recordPage ? Math.max(base, RECORD_MIN_ENTRIES) : base;
    }

    /** 按条目上限估算的尾部读取字节数（每条按 1KB 估，至少 1MB，封顶 8MB）。 */
    public static long tailReadBytes(int entryLimit) {
        long bytes = Math.max(1024L * 1024L, Math.max(1, entryLimit) * 1024L);
        return Math.min(bytes, MAX_READ_BYTES);
    }

    /**
     * 轮次锚点的读取预算：至少 4MB，保证一整天多次执行的「开始执行」都能被读出来，
     * 否则早期轮次会因为找不到锚点而被归错轮或看起来消失。
     */
    public static long anchorReadBytes(int configured) {
        long bytes = Math.max(4L * 1024 * 1024, Math.max(1, configured) * 1024L);
        return Math.min(bytes, MAX_READ_BYTES);
    }
}

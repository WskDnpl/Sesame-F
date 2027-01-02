package io.github.wskdnpl.sesameh.util.log;

/**
 * 森林/庄园/金豆分类日志里的「失败与错误」判定（纯 JVM，无 Android 依赖）。
 *
 * <p>这些模块的结果型日志大量走 {@code Log.forest} / {@code Log.farm} / {@code Log.goldenBeans}，
 * 原本成功与失败都混在各自分类文件里。这里做统一识别，把失败行单独收进「异常日志」，
 * 既方便集中排查，也避免失败行挤占分类页的显示窗口。
 *
 * <p>判据以各模块实际使用的失败文案为准：{@code ⚠️} 是统一前缀，其余为明确的失败/异常措辞。
 * 刻意不把单独的「错误」「跳过」当成失败——例如「庄园答题📝回答错误#获得[10g饲料]」是正常作答结果，
 * 「⏭️跳过[已在黑名单]」是配置预期的静默跳过，都不该进异常日志。
 */
public final class LogFailurePolicy {

    private static final String[] FAILURE_MARKERS = {
            "⚠️", "⚠",
            "失败", "未成功", "报错", "异常", "未知错误", "错误:", "错误：", "错误分享",
            "不可用", "未返回", "未通过", "超时", "命中风控", "被限流",
            "无响应", "返回为空", "状态未推进", "缺少", "无有效"
    };

    private static final String[] BENIGN_ERROR_MARKERS = {
            "回答错误", "答错", "错误答案"
    };

    private LogFailurePolicy() {
    }

    /** 该条分类日志是否属于错误/失败，需要单独写入异常日志。 */
    public static boolean isFailure(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        boolean strong = false;
        for (String marker : FAILURE_MARKERS) {
            if (s.contains(marker)) {
                strong = true;
                break;
            }
        }
        if (!strong) {
            return false;
        }
        if (s.indexOf('⚠') < 0) {
            for (String benign : BENIGN_ERROR_MARKERS) {
                if (s.contains(benign)) {
                    return false;
                }
            }
        }
        return true;
    }
}

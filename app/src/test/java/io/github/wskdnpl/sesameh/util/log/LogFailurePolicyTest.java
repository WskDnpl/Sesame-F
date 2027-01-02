package io.github.wskdnpl.sesameh.util.log;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LogFailurePolicyTest {

    @Test
    public void forestFailures() {
        assertTrue(LogFailurePolicy.isFailure("收取自己能量⚠️主页响应异常[code=1009]"));
        assertTrue(LogFailurePolicy.isFailure("好友浇水🚿响应异常: 系统繁忙"));
        assertTrue(LogFailurePolicy.isFailure("好友清理⚠️删除失败[张三]：RpcService 不可用"));
        assertTrue(LogFailurePolicy.isFailure("绿植浇水⚠️浇水未成功#下次重试"));
        assertTrue(LogFailurePolicy.isFailure("森林寻宝🎰️[错误分享用户]#账号1"));
        assertTrue(LogFailurePolicy.isFailure("神奇海洋🐳命中风控，本轮停止帮清理"));
    }

    @Test
    public void farmFailures() {
        assertTrue(LogFailurePolicy.isFailure("农场收获🌳当前果树状态查询失败，跳过收获"));
        assertTrue(LogFailurePolicy.isFailure("芭芭农场🎁领取未成功[列表为空]"));
        assertTrue(LogFailurePolicy.isFailure("亲密家庭🏠[小鸡睡觉]#失败:未知错误"));
        assertTrue(LogFailurePolicy.isFailure("家庭分享🏠邀请全部失败(第3/3次)，稍后重试"));
        assertTrue(LogFailurePolicy.isFailure("农场广告施肥⚠️[任务肥料：0]"));
    }

    @Test
    public void goldenBeansFailures() {
        assertTrue(LogFailurePolicy.isFailure("金豆乐园⚠️列表查询失败[返回为空]"));
        assertTrue(LogFailurePolicy.isFailure("金豆[账号1]签到⚠️未返回签到信息"));
        assertTrue(LogFailurePolicy.isFailure("金猫矿工⚠️响应缺少enabled"));
        assertTrue(LogFailurePolicy.isFailure("金豆夺宝响应解析失败：状态码异常"));
    }

    @Test
    public void normalResultsStayInCategory() {
        assertFalse(LogFailurePolicy.isFailure(null));
        assertFalse(LogFailurePolicy.isFailure(""));
        assertFalse(LogFailurePolicy.isFailure("森林签到🌲已领取[20g]"));
        assertFalse(LogFailurePolicy.isFailure("庄园答题📝回答错误#获得[10g饲料]"));
        assertFalse(LogFailurePolicy.isFailure("庄园答题📝回答正确#获得[10g饲料]"));
        assertFalse(LogFailurePolicy.isFailure("海洋任务⏭️跳过[已在任务黑名单]"));
        assertFalse(LogFailurePolicy.isFailure("金豆商城⏭️跳过需附加人民币商品[3]"));
        assertFalse(LogFailurePolicy.isFailure("农场收获🌳已收取[12个]"));
    }
}

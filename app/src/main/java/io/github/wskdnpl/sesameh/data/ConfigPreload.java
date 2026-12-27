package io.github.wskdnpl.sesameh.data;

import io.github.wskdnpl.sesameh.entity.AlipayAntMemberAdTaskList;
import io.github.wskdnpl.sesameh.entity.AlipayAntMemberTaskList;
import io.github.wskdnpl.sesameh.entity.AlipayGoldenBeansMallItem;
import io.github.wskdnpl.sesameh.entity.HealthIslandGift;
import io.github.wskdnpl.sesameh.entity.AlipayGoldTicketTaskList;
import io.github.wskdnpl.sesameh.entity.AlipayWelfareFundTaskList;
import io.github.wskdnpl.sesameh.util.FileUtil;
import io.github.wskdnpl.sesameh.util.StringUtil;
import io.github.wskdnpl.sesameh.util.idMap.AnimalIdMap;
import io.github.wskdnpl.sesameh.util.idMap.AntDodoTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntFarmDoFarmTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntFarmDrawMachineTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntKitchenTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntForestHuntTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntForestVitalityTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntMemberAdTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntMemberTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntOceanAntiepTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntOceanFishBlackListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntOrchardTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntSportsTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.AntStallTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.BeachIdMap;
import io.github.wskdnpl.sesameh.util.idMap.CooperationIdMap;
import io.github.wskdnpl.sesameh.util.idMap.FarmOrnamentsIdMap;
import io.github.wskdnpl.sesameh.util.idMap.GameCenterMallItemMap;
import io.github.wskdnpl.sesameh.util.idMap.HealthIslandGiftMap;
import io.github.wskdnpl.sesameh.util.idMap.GoldenBeansTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.GoldenBeansMallItemMap;
import io.github.wskdnpl.sesameh.util.idMap.MarathonIdMap;
import io.github.wskdnpl.sesameh.util.idMap.MemberBenefitIdMap;
import io.github.wskdnpl.sesameh.util.idMap.MemberCreditSesameTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.MonopolyTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.NewAncientTreeIdMap;
import io.github.wskdnpl.sesameh.util.idMap.OrchardChouChouLeTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.PathThemeMapListMap;
import io.github.wskdnpl.sesameh.util.idMap.PlantSceneIdMap;
import io.github.wskdnpl.sesameh.util.idMap.PromiseSimpleTemplateIdMap;
import io.github.wskdnpl.sesameh.util.idMap.ReserveIdMap;
import io.github.wskdnpl.sesameh.util.idMap.TreeIdMap;
import io.github.wskdnpl.sesameh.util.idMap.UserIdMap;
import io.github.wskdnpl.sesameh.util.idMap.VitalityBenefitIdMap;
import io.github.wskdnpl.sesameh.util.idMap.GoldTicketTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.WelfareFundTaskListMap;
import io.github.wskdnpl.sesameh.util.idMap.ForestHuntIdMap;
import io.github.wskdnpl.sesameh.util.idMap.rpcRequestMap;

/**
 * 配置相关的预加载逻辑（原 SettingsActivity / NewSettingsActivity 中的初始化）。
 * miuix Compose 界面复用同一套数据，必须在这里完成 IdMap 加载与 ConfigV2.load，
 * 否则 SELECT_ONE / SELECT 等字段的选项列表为空。
 */
public final class ConfigPreload {

    private ConfigPreload() {
    }

    public static void prepare(String userId) {
        UserIdMap.setCurrentUserId(userId);
        UserIdMap.load(userId);
        CooperationIdMap.load(userId);
        VitalityBenefitIdMap.load(userId);
        GameCenterMallItemMap.load(userId);
        FarmOrnamentsIdMap.load(userId);
        MemberBenefitIdMap.load(userId);
        PromiseSimpleTemplateIdMap.load(userId);
        TreeIdMap.load();
        ReserveIdMap.load();
        AnimalIdMap.load();
        MarathonIdMap.load();
        NewAncientTreeIdMap.load();
        BeachIdMap.load();
        PlantSceneIdMap.load();
        rpcRequestMap.load();
        ForestHuntIdMap.load();
        MemberCreditSesameTaskListMap.load();
        AntForestVitalityTaskListMap.load();
        AntForestHuntTaskListMap.load();
        AntFarmDoFarmTaskListMap.load();
        AntFarmDrawMachineTaskListMap.load();
        AntKitchenTaskListMap.load();
        AntDodoTaskListMap.load();
        AntOceanAntiepTaskListMap.load();
        AntOceanFishBlackListMap.load();
        AntOrchardTaskListMap.load();
        OrchardChouChouLeTaskListMap.load();
        AntStallTaskListMap.load();
        AntSportsTaskListMap.load();
        PathThemeMapListMap.load();
        AntMemberTaskListMap.load();
        AlipayAntMemberTaskList.clear();
        AntMemberAdTaskListMap.load();
        AlipayAntMemberAdTaskList.clear();
        GoldenBeansTaskListMap.load();
        GoldenBeansMallItemMap.load();
        HealthIslandGiftMap.load(userId);
        // 候选实体的静态缓存是注入进程写的，App 进程必须清一次才会重建
        AlipayGoldenBeansMallItem.clear();
        HealthIslandGift.clear();
        WelfareFundTaskListMap.load();
        AlipayWelfareFundTaskList.clear();
        GoldTicketTaskListMap.load();
        AlipayGoldTicketTaskList.clear();
        MonopolyTaskListMap.load();
        ConfigV2.load(userId);
    }

    public static boolean isEmpty(String userId) {
        return StringUtil.isEmpty(userId);
    }

    public static java.io.File getConfigFile(String userId) {
        if (ConfigV2.isGlobalPage(userId)) {
            return FileUtil.getGlobalConfigV2File();
        }
        if (StringUtil.isEmpty(userId)) {
            return FileUtil.getDefaultConfigV2File();
        }
        return FileUtil.getConfigV2File(userId);
    }
}

package io.github.wskdnpl.sesameh.model.base;

import java.util.ArrayList;
import java.util.List;

import io.github.wskdnpl.sesameh.data.Model;
import io.github.wskdnpl.sesameh.model.extensions.ExtensionsHandle;
import io.github.wskdnpl.sesameh.model.normal.base.BaseModel;
import io.github.wskdnpl.sesameh.model.task.ancientTree.AncientTree;
import io.github.wskdnpl.sesameh.model.task.antAnimalGuess.AntAnimalGuess;
import io.github.wskdnpl.sesameh.model.task.antDodo.AntDodo;
import io.github.wskdnpl.sesameh.model.task.antFarm.AntFarm;
import io.github.wskdnpl.sesameh.model.task.antForest.AntForestV2;
import io.github.wskdnpl.sesameh.model.task.friend.FriendAddModel;
import io.github.wskdnpl.sesameh.model.task.friend.FriendCleanupModel;
import io.github.wskdnpl.sesameh.model.task.antMember.AntMember;
import io.github.wskdnpl.sesameh.model.task.antMember.ParcelJourney;
import io.github.wskdnpl.sesameh.model.task.antOcean.AntOcean;
import io.github.wskdnpl.sesameh.model.task.antOrchard.AntOrchard;
import io.github.wskdnpl.sesameh.model.task.antSports.AntSports;
import io.github.wskdnpl.sesameh.model.task.antStall.AntStall;
import io.github.wskdnpl.sesameh.model.task.consumeGold.ConsumeGold;
import io.github.wskdnpl.sesameh.model.task.dailyCash.DailyCash;
import io.github.wskdnpl.sesameh.model.task.dayDaySave.DayDaySave;
import io.github.wskdnpl.sesameh.model.task.goldenbeans.goldenbeans;
import io.github.wskdnpl.sesameh.model.task.greenFinance.GreenFinance;
import io.github.wskdnpl.sesameh.model.task.localTheme.LocalTheme;
import io.github.wskdnpl.sesameh.model.task.luckCard.LuckCardStatus;
import io.github.wskdnpl.sesameh.model.task.manual.ManualTaskModel;
import io.github.wskdnpl.sesameh.model.task.other.OtherTask;
import io.github.wskdnpl.sesameh.model.task.friendManage.FriendManage;
import io.github.wskdnpl.sesameh.model.task.plantingFlowers.PlantingFlowers;
import io.github.wskdnpl.sesameh.model.task.sesameTree.SesameTree;
import io.github.wskdnpl.sesameh.model.task.promoprodRewards.PromoprodRewards;
import io.github.wskdnpl.sesameh.model.task.protectEcology.ProtectEcology;
import io.github.wskdnpl.sesameh.model.task.sesameDog.SesameDog;
import io.github.wskdnpl.sesameh.model.task.sesameSports.SesameSports;
import io.github.wskdnpl.sesameh.model.task.videoRewards.VideoRewards;
import io.github.wskdnpl.sesameh.model.task.antBookRead.AntBookRead;
import io.github.wskdnpl.sesameh.model.normal.answerAI.AnswerAI;
import lombok.Getter;

public class ModelOrder {

    @Getter
    private static final List<Class<? extends Model>> clazzList = new ArrayList<>();

    static {
        clazzList.add(BaseModel.class);
        clazzList.add(AntForestV2.class);
        // 无纸阅读与读书听书自动任务统一归入「读书听书」配置小节
        clazzList.add(AntBookRead.class);
        clazzList.add(FriendCleanupModel.class);
        clazzList.add(AncientTree.class);
        clazzList.add(AntFarm.class);
        clazzList.add(AntStall.class);
        clazzList.add(AntOrchard.class);
        clazzList.add(ProtectEcology.class);
        clazzList.add(AntDodo.class);
        clazzList.add(AntAnimalGuess.class);
        clazzList.add(PlantingFlowers.class);
        clazzList.add(AntOcean.class);
        clazzList.add(AntSports.class);
        clazzList.add(SesameDog.class);
        clazzList.add(SesameSports.class);
        clazzList.add(AntMember.class);
        clazzList.add(ParcelJourney.class);
        clazzList.add(GreenFinance.class);
        clazzList.add(ConsumeGold.class);
        clazzList.add(goldenbeans.class);
        clazzList.add(OtherTask.class);
        clazzList.add(FriendManage.class);
        clazzList.add(FriendAddModel.class);
        clazzList.add(VideoRewards.class);
        clazzList.add(DayDaySave.class);
        clazzList.add(DailyCash.class);
        clazzList.add(LocalTheme.class);
        clazzList.add(LuckCardStatus.class);
        clazzList.add(PromoprodRewards.class);
        clazzList.add(SesameTree.class);
        // OmegakoiTown 为 GR 上游遗留的未完工模块，无配置开关且状态键冲突，
        // 保持休眠不注册（见 docs/融合说明与冲突解决.md §2.6）。源码保留可编译，需要时再启用。
        clazzList.add(AnswerAI.class);
        // 手动任务是按需点一次的脚本，固定放「其他」分组最下方，避免夹在自动任务中间
        clazzList.add(ManualTaskModel.class);

        ExtensionsHandle.handleAlphaRequest("ModelOrder", "addExtensionsClass", clazzList);
    }
}

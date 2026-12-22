package com.xiaoxiang.sedimentationall;

import com.mojang.brigadier.arguments.LongArgumentType;
import com.xiaoxiang.cultivation.cultivation.CultivationCapability;
import com.xiaoxiang.cultivation.cultivation.CultivationData;
import com.xiaoxiang.cultivation.cultivation.RealmSedimentation;
import com.xiaoxiang.cultivation.cultivation.beast.MowuRules;
import com.xiaoxiang.cultivation.event.CapabilityEvents;
import com.xiaoxiang.sedimentationall.mixin.SedimentationStageAccess;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "xiaoxiang_sedimentation_all")
public final class SedimentationPlan {
    private static final String ACTIVE = "xiaoxiang_sedimentation_plan_active";
    private static final String RESERVE = "xiaoxiang_sedimentation_pill_reserve";
    private static final String TOTAL = "sedimentation_total231";

    private SedimentationPlan() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.m_82127_("sedplan")
                .executes(ctx -> status(ctx.getSource().m_81375_()))
                .then(Commands.m_82127_("on").executes(ctx -> setActive(ctx.getSource().m_81375_(), true)))
                .then(Commands.m_82127_("off").executes(ctx -> setActive(ctx.getSource().m_81375_(), false)))
                .then(Commands.m_82127_("buy").executes(ctx -> buy(ctx.getSource().m_81375_())))
                .then(Commands.m_82127_("preview")
                        .then(Commands.m_82129_("budget", LongArgumentType.longArg(0L))
                                .executes(ctx -> preview(ctx.getSource().m_81375_(),
                                        LongArgumentType.getLong(ctx, "budget"))))));
    }

    private static int setActive(ServerPlayer player, boolean active) {
        var data = CultivationCapability.get(player).orElse(null);
        if (data == null) {
            return 0;
        }
        setPoolActive(player, data, active);
        return status(player);
    }

    public static boolean canBankPill(CultivationData data, long amount) {
        return data != null && amount != 0L && active(data) && !data.isSoulState()
                && !data.isMengPoSoupReady() && !MowuRules.eligible(data)
                && data.progression().credit(RESERVE) < stagePoolLimit(data);
    }

    public static boolean bankPill(CultivationData data, long amount) {
        if (!canBankPill(data, amount)) {
            return false;
        }
        long balance = data.progression().credit(RESERVE);
        long room = stagePoolLimit(data) - balance;
        long deposit = amount < 0L ? room : Math.min(amount, room);
        data.progression().setCredit(RESERVE, balance + deposit);
        return true;
    }

    public static boolean bankAndNotify(ServerPlayer player, CultivationData data, long amount) {
        if (!active(data)) {
            return false;
        }
        long before = data.progression().credit(RESERVE);
        if (!bankPill(data, amount)) {
            return notifyIfAtLimit(player, data, amount);
        }
        long balance = data.progression().credit(RESERVE);
        CapabilityEvents.syncToClient(player);
        player.m_5661_(Component.m_237113_("修为池 +" + (balance - before) + " 修为｜余额 " + balance
                + " / " + stagePoolLimit(data) + (balance >= stagePoolLimit(data) ? "（已满）" : "")), true);
        return true;
    }

    public record PoolView(boolean active, String stage, long balance, long limit, long stageCount,
            int totalCount, int stageLimit, int stageRemaining, long nextCost, long totalNeed, long shortfall,
            int exchangeCount, long exchangeCost, boolean completed, boolean available) {
    }

    public static PoolView view(CultivationData data) {
        long balance = data.progression().credit(RESERVE);
        long already = RealmSedimentation.current(data);
        int remaining = stageRoom(data, already);
        long need = fullCost(already, remaining);
        boolean available = RealmSedimentation.available(data);
        int count = RealmSedimentation.affordable(already, balance, remaining);
        return new PoolView(active(data), stageName(data), balance, need, already,
                RealmSedimentation.total(data), stageMaximum(data), remaining,
                RealmSedimentation.cost(already), need, Math.max(0L, need - balance),
                count, count == 0 ? 0L : RealmSedimentation.seriesCost(already, count),
                remaining == 0 || !available, available);
    }

    private static String stageName(CultivationData data) {
        return (data.realmDisplayName().getString() + " " + data.stageDisplayName().getString()).strip();
    }

    private static int status(ServerPlayer player) {
        var data = CultivationCapability.get(player).orElse(null);
        if (data == null) {
            return 0;
        }
        PoolView pool = view(data);
        show(player, "沉淀池 " + (pool.active() ? "已开启" : "已暂停")
                + "｜余额 " + pool.balance() + " 修为（跨境界保留）");
        show(player, pool.stage() + "｜已沉淀 " + pool.stageCount() + " / " + pool.stageLimit()
                + " 次｜剩余 " + pool.stageRemaining() + " 次｜历来累计 " + pool.totalCount() + " 次");
        show(player, "拉满共需 " + pool.totalNeed() + " 修为｜还差 " + pool.shortfall() + "｜" + stageStatus(pool));
        show(player, "现在可兑 " + pool.exchangeCount() + " 次｜花费 " + pool.exchangeCost());
        link(player, pool.active() ? "暂停存丹药修为" : "开启存丹药修为",
                ClickEvent.Action.RUN_COMMAND, pool.active() ? "/sedplan off" : "/sedplan on");
        if (!pool.completed() && pool.exchangeCount() > 0) {
            link(player, "一键兑换", ClickEvent.Action.RUN_COMMAND, "/sedplan buy");
        }
        link(player, "输入修为预算试算", ClickEvent.Action.SUGGEST_COMMAND, "/sedplan preview ");
        return 1;
    }

    private static int preview(ServerPlayer player, long budget) {
        var data = CultivationCapability.get(player).orElse(null);
        if (data == null) {
            return 0;
        }
        long already = RealmSedimentation.current(data);
        int count = RealmSedimentation.affordable(already, budget, stageRoom(data, already));
        long cost = count == 0 ? 0L : RealmSedimentation.seriesCost(already, count);
        show(player, "试算｜预算 " + budget + " 修为｜还能沉淀 " + count + " 次｜用掉 "
                + cost + "｜剩 " + (budget - cost));
        PoolView pool = view(data);
        show(player, "本小境界拉满共需 " + pool.totalNeed() + " 修为｜按当前池内余额还差 " + pool.shortfall());
        return 1;
    }

    static int buy(ServerPlayer player) {
        var data = CultivationCapability.get(player).orElse(null);
        if (!player.m_6084_() || player.m_5833_() || !RealmSedimentation.available(data)) {
            player.m_5661_(Component.m_237115_("sedimentation.xiaoxiang_cultivation.unavailable"), false);
            return 0;
        }
        PoolView pool = view(data);
        int count = pool.exchangeCount();
        if (pool.completed() || count == 0) {
            status(player);
            return 0;
        }
        long balance = pool.balance() - pool.exchangeCost();
        data.progression().setCredit(RESERVE, balance);
        data.addUnallocatedZhenyuan(count);
        data.progression().addCredit(SedimentationStageAccess.xiaoxiang$stageKey(data), count);
        data.progression().addCredit(TOTAL, count);
        CapabilityEvents.syncToClient(player);
        PoolView updated = view(data);
        show(player, "已兑换 " + count + " 点待分配真元｜池内剩 " + balance + " 修为｜"
                + (updated.completed() ? stageStatus(updated) : "拉满还差 " + updated.shortfall() + " 修为"));
        return 1;
    }

    public static boolean notifyIfAtLimit(ServerPlayer player, CultivationData data, long amount) {
        if (!blocksPillAtLimit(data, amount)) {
            return false;
        }
        long limit = stagePoolLimit(data);
        String message = limit == 0L
                ? "本阶段沉淀已达上限，修为丹不再增加修为。"
                : "修为池已满｜本阶段剩余可存上限 " + limit + " 修为。";
        player.m_5661_(Component.m_237113_(message), true);
        return true;
    }

    public static boolean blocksPillAtLimit(CultivationData data, long amount) {
        return data != null && amount != 0L && active(data) && !data.isSoulState()
                && !data.isMengPoSoupReady() && !MowuRules.eligible(data)
                && data.progression().credit(RESERVE) >= stagePoolLimit(data);
    }

    private static int stageMaximum(CultivationData data) {
        // Native cost for exchange number n is n * 100. One exchange must fit the bar.
        return (int) Math.min(Integer.MAX_VALUE, data.getMaxCultivation() / 100L);
    }

    private static int stageRoom(CultivationData data, long already) {
        return (int) Math.min(room(data), Math.max(0L, stageMaximum(data) - already));
    }

    private static long stagePoolLimit(CultivationData data) {
        long already = RealmSedimentation.current(data);
        return fullCost(already, stageRoom(data, already));
    }

    private static long fullCost(long already, int remaining) {
        if (remaining == 0) {
            return 0L;
        }
        long cost = RealmSedimentation.seriesCost(already, remaining);
        return cost < 0L ? Long.MAX_VALUE : cost;
    }

    public static String stageStatus(PoolView pool) {
        if (pool.stageRemaining() == 0) {
            return "本境界已沉淀圆满";
        }
        if (!pool.available()) {
            return "暂不可沉淀，待突破或渡劫结束";
        }
        return pool.shortfall() == 0L ? "已可一次兑满" : "尚未凑够满额修为";
    }

    static void setPoolActive(ServerPlayer player, CultivationData data, boolean enabled) {
        data.progression().setCredit(ACTIVE, enabled ? 1L : 0L);
        CapabilityEvents.syncToClient(player);
    }

    private static boolean active(CultivationData data) {
        return data.progression().credit(ACTIVE) > 0L;
    }

    private static int room(CultivationData data) {
        return Math.min(Integer.MAX_VALUE - RealmSedimentation.total(data),
                Integer.MAX_VALUE - data.getUnallocatedZhenyuan());
    }

    private static void link(ServerPlayer player, String label, ClickEvent.Action action, String command) {
        player.m_5661_(Component.m_237113_("[" + label + "]")
                .m_130938_(style -> style.m_131142_(new ClickEvent(action, command))), false);
    }

    private static void show(ServerPlayer player, String message) {
        player.m_5661_(Component.m_237113_(message), false);
    }
}

package com.xiaoxiang.sedimentationall.client;

import com.xiaoxiang.sedimentationall.PoolNetwork;
import com.xiaoxiang.sedimentationall.PoolNetwork.Action;
import com.xiaoxiang.sedimentationall.SedimentationPlan;
import com.xiaoxiang.sedimentationall.SedimentationPlan.PoolView;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SedimentationPoolScreen extends Screen {
    private final Screen parent;
    private Button toggle;
    private Button exchange;
    private int panelWidth;
    private int left;
    private int top;
    private int refreshTicks;

    public SedimentationPoolScreen(Screen parent) {
        super(Component.m_237113_("境界沉淀 · 修为池"));
        this.parent = parent;
        PoolNetwork.clearClientView();
    }

    @Override
    protected void m_7856_() {
        panelWidth = Math.min(300, f_96543_ - 16);
        left = (f_96543_ - panelWidth) / 2;
        top = (f_96544_ - 197) / 2;
        int half = (panelWidth - 30) / 2;
        toggle = m_142416_(Button.m_253074_(Component.m_237113_("开启存池"), button -> {
            PoolView current = state();
            if (current != null) {
                send(current.active() ? Action.OFF : Action.ON);
            }
        }).m_252987_(left + 12, top + 145, half, 20).m_253136_());
        exchange = m_142416_(Button.m_253074_(Component.m_237113_("一键兑换"), button -> send(Action.BUY))
                .m_252987_(left + 18 + half, top + 145, half, 20).m_253136_());
        m_142416_(Button.m_253074_(Component.m_237113_("返回修仙面板"), button -> m_7379_())
                .m_252987_(left + 12, top + 171, panelWidth - 24, 18).m_253136_());
        send(Action.STATUS);
    }

    @Override
    public void m_88315_(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        m_280273_(graphics);
        graphics.m_280509_(left - 1, top - 1, left + panelWidth + 1, top + 197, 0xff9b7650);
        graphics.m_280509_(left, top, left + panelWidth, top + 196, 0xff241b16);
        graphics.m_280653_(f_96547_, f_96539_, f_96543_ / 2, top + 10, 0xffe6bf83);
        PoolView current = state();
        toggle.f_93623_ = current != null;
        exchange.f_93623_ = current != null && !current.completed() && current.exchangeCount() > 0;
        if (current == null) {
            line(graphics, "正在读取玩家修为数据…", 38);
        } else {
            toggle.m_93666_(Component.m_237113_(current.active() ? "暂停存池" : "开启存池"));
            exchange.m_93666_(Component.m_237113_("兑换 " + current.exchangeCount() + " 点真元"));
            line(graphics, "当前：" + current.stage() + "｜存池" + (current.active() ? "开启" : "暂停"), 27);
            line(graphics, "本小境界已沉淀 " + current.stageCount() + " / " + current.stageLimit()
                    + " 次｜剩余 " + current.stageRemaining() + " 次", 40);
            line(graphics, "拉满本小境界共需 " + current.totalNeed() + " 修为", 55);
            line(graphics, "池内已有 " + current.balance() + "｜还差 " + current.shortfall(), 68);
            line(graphics, SedimentationPlan.stageStatus(current), 81);
            line(graphics, "现在可兑 " + current.exchangeCount() + " 次｜花费 " + current.exchangeCost(), 97);
            line(graphics, "历来累计 " + current.totalCount() + " 次｜池内余额跨境界保留", 113);
        }
        super.m_88315_(graphics, mouseX, mouseY, partialTick);
    }

    private void line(GuiGraphics graphics, String label, int offset) {
        graphics.m_280488_(f_96547_, label, left + 12, top + offset, 0xffeee1cc);
    }

    private PoolView state() {
        return PoolNetwork.clientView();
    }

    @Override
    public void m_86600_() {
        super.m_86600_();
        if (++refreshTicks >= 20) {
            refreshTicks = 0;
            send(Action.STATUS);
        }
    }

    private void send(Action action) {
        if (f_96541_ != null && f_96541_.m_91403_() != null) {
            PoolNetwork.request(action);
        }
    }

    @Override
    public void m_7379_() {
        f_96541_.m_91152_(parent);
    }

    @Override
    public boolean m_7043_() {
        return false;
    }
}

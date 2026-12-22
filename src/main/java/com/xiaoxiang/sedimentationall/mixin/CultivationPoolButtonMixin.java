package com.xiaoxiang.sedimentationall.mixin;

import com.xiaoxiang.cultivation.client.screen.CultivationScreen;
import com.xiaoxiang.cultivation.client.screen.widget.MiniCinnabarButton;
import com.xiaoxiang.cultivation.compat.maid.MaidCultivationMenu;
import com.xiaoxiang.sedimentationall.client.SedimentationPoolScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CultivationScreen.class, remap = false)
public abstract class CultivationPoolButtonMixin extends Screen {
    @Shadow protected MaidCultivationMenu maidMenu;

    protected CultivationPoolButtonMixin(Component title) {
        super(title);
    }

    @Inject(method = "m_7856_", at = @At("TAIL"))
    private void xiaoxiang$addPoolButton(CallbackInfo callback) {
        if (maidMenu != null) {
            return;
        }
        int left = (f_96543_ - 404) / 2;
        int top = (f_96544_ - 224) / 2 - 2;
        m_142416_(new MiniCinnabarButton(left + 156, top + 187, 39, 10,
                Component.m_237113_("修为池"),
                button -> f_96541_.m_91152_(new SedimentationPoolScreen(this))));
    }
}

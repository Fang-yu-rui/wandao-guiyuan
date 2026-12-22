package com.xiaoxiang.sedimentationall.mixin;

import com.xiaoxiang.cultivation.cultivation.CultivationData;
import com.xiaoxiang.cultivation.cultivation.alchemy.PillEffectSpecs;
import com.xiaoxiang.cultivation.item.CultivationPillItem;
import com.xiaoxiang.sedimentationall.SedimentationPlan;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CultivationPillItem.class, remap = false)
public abstract class CultivationPillFeedbackMixin {
    @Inject(method = "lambda$finishUsingItem$0", at = @At("HEAD"), cancellable = true)
    private void xiaoxiang$showBankedCultivation(ServerPlayer player, CultivationData data, CallbackInfo callback) {
        CultivationPillItem pill = (CultivationPillItem)(Object)this;
        long amount = PillEffectSpecs.qiAmount(pill, pill.qiAmount());
        if (SedimentationPlan.bankAndNotify(player, data, amount)) {
            callback.cancel();
        }
    }
}

package com.xiaoxiang.sedimentationall.mixin;

import com.xiaoxiang.cultivation.cultivation.CultivationData;
import com.xiaoxiang.sedimentationall.SedimentationPlan;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CultivationData.class, remap = false)
public abstract class SedimentationPillMixin {
    @Inject(method = "grantCultivationFood", at = @At("HEAD"), cancellable = true)
    private void xiaoxiang$bankPill(long amount, CallbackInfoReturnable<Long> callback) {
        CultivationData data = (CultivationData)(Object)this;
        if (SedimentationPlan.blocksPillAtLimit(data, amount) || SedimentationPlan.bankPill(data, amount)) {
            callback.setReturnValue(0L);
        }
    }
}

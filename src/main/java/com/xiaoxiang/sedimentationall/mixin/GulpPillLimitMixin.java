package com.xiaoxiang.sedimentationall.mixin;

import com.xiaoxiang.cultivation.cultivation.CultivationCapability;
import com.xiaoxiang.cultivation.cultivation.alchemy.PillEffectSpecs;
import com.xiaoxiang.cultivation.item.CultivationPillItem;
import com.xiaoxiang.cultivation.item.GulpBenefits;
import com.xiaoxiang.sedimentationall.SedimentationPlan;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GulpBenefits.class, remap = false)
public abstract class GulpPillLimitMixin {
    @Inject(method = "nextEffective", at = @At("HEAD"), cancellable = true)
    private static void xiaoxiang$allowPillsForPool(ServerPlayer player, ItemStack stack,
            CallbackInfoReturnable<Boolean> callback) {
        if (stack.m_41720_() instanceof CultivationPillItem pill) {
            var data = CultivationCapability.get(player).orElse(null);
            long amount = PillEffectSpecs.qiAmount(pill, pill.qiAmount());
            if (SedimentationPlan.notifyIfAtLimit(player, data, amount)) {
                callback.setReturnValue(false);
            } else if (SedimentationPlan.canBankPill(data, amount)) {
                callback.setReturnValue(true);
            }
        }
    }
}

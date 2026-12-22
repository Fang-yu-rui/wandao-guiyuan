package com.xiaoxiang.sedimentationall.mixin;

import com.xiaoxiang.cultivation.cultivation.CultivationCapability;
import com.xiaoxiang.cultivation.cultivation.RealmSedimentation;
import com.xiaoxiang.cultivation.event.CapabilityEvents;
import com.xiaoxiang.cultivation.network.SedimentationPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SedimentationPacket.class, remap = false)
public abstract class SedimentationAllMixin {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private static void xiaoxiang$exchangeAll(ServerPlayer player, CallbackInfoReturnable<Boolean> callback) {
        if (player == null || !player.m_6084_() || player.m_5833_() || !player.m_6144_()) {
            return;
        }
        var data = CultivationCapability.get(player).orElse(null);
        if (!RealmSedimentation.canExchange(data)) {
            return;
        }
        int exchanged = RealmSedimentation.exchangeAll(data);
        if (exchanged == 0) {
            return;
        }
        CapabilityEvents.syncToClient(player);
        player.m_5661_(Component.m_237110_("sedimentation.auto.applied", exchanged), true);
        callback.setReturnValue(true);
    }
}

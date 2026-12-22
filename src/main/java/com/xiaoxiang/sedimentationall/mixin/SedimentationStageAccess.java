package com.xiaoxiang.sedimentationall.mixin;

import com.xiaoxiang.cultivation.cultivation.CultivationData;
import com.xiaoxiang.cultivation.cultivation.RealmSedimentation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = RealmSedimentation.class, remap = false)
public interface SedimentationStageAccess {
    @Invoker("key")
    static String xiaoxiang$stageKey(CultivationData data) {
        throw new AssertionError();
    }
}

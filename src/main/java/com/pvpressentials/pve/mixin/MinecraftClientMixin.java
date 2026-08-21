package com.pvpressentials.pve.mixin;

import com.pvpressentials.pve.tracker.OppTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "hasOutline", at = @At("TAIL"), cancellable = true)
    private void pve_hasOutline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (OppTracker.hasHitGlow(entity)) {
            cir.setReturnValue(true);
        }
    }
}

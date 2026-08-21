package com.pvpressentials.pve.mixin;

import com.pvpressentials.pve.tracker.OppTracker;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/entity/state/EntityRenderState;F)V", at = @At("TAIL"))
    private void pve_outlineColor(T entity, S state, float tickProgress, CallbackInfo ci) {
        if (OppTracker.hasHitGlow(entity)) {
            state.outlineColor = OppTracker.getHitGlowColor();
        }
    }
}

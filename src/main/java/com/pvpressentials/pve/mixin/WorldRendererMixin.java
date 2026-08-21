package com.pvpressentials.pve.mixin;

import com.pvpressentials.pve.config.ConfigLoader;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void pve_noSky(CallbackInfo ci) {
        if (ConfigLoader.get().perf.noSky) {
            ci.cancel();
        }
    }

    @Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
    private void pve_noClouds(CallbackInfo ci) {
        if (ConfigLoader.get().perf.noClouds) {
            ci.cancel();
        }
    }

    @Inject(method = "renderWeather", at = @At("HEAD"), cancellable = true)
    private void pve_noWeatherRender(CallbackInfo ci) {
        if (ConfigLoader.get().perf.noWeather) {
            ci.cancel();
        }
    }
}
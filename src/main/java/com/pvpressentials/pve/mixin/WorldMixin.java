package com.pvpressentials.pve.mixin;

import com.pvpressentials.pve.config.ConfigLoader;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public abstract class WorldMixin {
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void pve_noRain(float delta, CallbackInfoReturnable<Float> cir) {
        if (ConfigLoader.get().perf.noWeather) {
            cir.setReturnValue(0f);
        }
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
    private void pve_noThunder(float delta, CallbackInfoReturnable<Float> cir) {
        if (ConfigLoader.get().perf.noWeather) {
            cir.setReturnValue(0f);
        }
    }
}
package com.pvpressentials.pve.mixin;

import com.pvpressentials.pve.config.ConfigLoader;
import net.minecraft.client.gl.PostEffectPass;
import net.minecraft.client.gl.UniformValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mixin(PostEffectPass.class)
public abstract class PostEffectPassMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static Map<String, List<UniformValue>> pve_patchOutlineRadius(Map<String, List<UniformValue>> uniforms) {
        List<UniformValue> block = uniforms.get("BlurConfig");
        if (block == null) {
            return uniforms;
        }
        int thickness = Math.max(1, Math.min(8, ConfigLoader.get().modules.hitColor.glowThickness));
        Map<String, List<UniformValue>> copy = new LinkedHashMap<>(uniforms);
        List<UniformValue> patched = new ArrayList<>(block);
        for (int i = 0; i < patched.size(); i++) {
            if (patched.get(i) instanceof UniformValue.FloatValue) {
                patched.set(i, new UniformValue.FloatValue(thickness));
            }
        }
        copy.put("BlurConfig", patched);
        return copy;
    }
}
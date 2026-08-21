package com.pvpressentials.pve.mixin;

import com.pvpressentials.pve.tracker.OppTracker;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PingMeasurer;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.query.PingResultS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin implements PingMeasurerAccessor {
    @Accessor("pingMeasurer")
    @Override
    public abstract PingMeasurer getPingMeasurer();

    @Inject(method = "onEntityDamage", at = @At("HEAD"))
    private void pve_onEntityDamage(EntityDamageS2CPacket packet, CallbackInfo ci) {
        OppTracker.onDamagePacket(packet);
    }

    @Inject(method = "onPingResult", at = @At("HEAD"))
    private void pve_onPingResult(PingResultS2CPacket packet, CallbackInfo ci) {
        OppTracker.onPingMeasured(packet.startTime());
    }

    @Inject(method = "onEntityAnimation", at = @At("HEAD"))
    private void pve_onEntityAnimation(EntityAnimationS2CPacket packet, CallbackInfo ci) {
        OppTracker.onAnimation(packet);
    }

    @Inject(method = "onEntityEquipmentUpdate", at = @At("HEAD"))
    private void pve_onEntityEquipmentUpdate(EntityEquipmentUpdateS2CPacket packet, CallbackInfo ci) {
        OppTracker.onEquipmentUpdate(packet);
    }

    @Inject(method = "onEntityStatus", at = @At("HEAD"))
    private void pve_onEntityStatus(EntityStatusS2CPacket packet, CallbackInfo ci) {
        OppTracker.onEntityStatus(packet);
    }

    @Inject(method = "onBlockUpdate", at = @At("HEAD"))
    private void pve_onBlockUpdate(BlockUpdateS2CPacket packet, CallbackInfo ci) {
        OppTracker.onBlockUpdate(packet);
    }

    @Inject(method = "onChunkDeltaUpdate", at = @At("HEAD"))
    private void pve_onChunkDeltaUpdate(ChunkDeltaUpdateS2CPacket packet, CallbackInfo ci) {
        OppTracker.onChunkDeltaUpdate(packet);
    }
}

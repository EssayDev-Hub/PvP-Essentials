package com.pvpressentials.pve;

import com.pvpressentials.pve.command.OppInfoCommand;
import com.pvpressentials.pve.command.OppInvCommand;
import com.pvpressentials.pve.config.ConfigLoader;
import com.pvpressentials.pve.gui.SettingsScreen;
import com.pvpressentials.pve.hud.HudRenderer;
import com.pvpressentials.pve.notify.LaunchNotifier;
import com.pvpressentials.pve.tracker.OppTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class PvpEssentialsClient implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
            KeyBinding.Category.create(Identifier.of("pvp-essentials", "keybinds"));

    public static final KeyBinding GUI_KEY = new KeyBinding(
            "key.pve.gui",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            CATEGORY);

    public static final KeyBinding RESET_STATS_KEY = new KeyBinding(
            "key.pve.reset_stats",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_F6,
            CATEGORY);

    @Override
    public void onInitializeClient() {
        ConfigLoader.init();
        LaunchNotifier.send();
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ConfigLoader.save());
        KeyBindingHelper.registerKeyBinding(GUI_KEY);
        KeyBindingHelper.registerKeyBinding(RESET_STATS_KEY);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.world == null) {
                return;
            }
            if (GUI_KEY.wasPressed()) {
                client.setScreen(new SettingsScreen());
            }
            if (RESET_STATS_KEY.wasPressed()) {
                ConfigLoader.get().stats = new com.pvpressentials.pve.config.ModConfig.Stats();
                synchronized (ConfigLoader.get().opponents) {
                    ConfigLoader.get().opponents.clear();
                }
                ConfigLoader.save();
                if (client.player != null) {
                    client.player.sendMessage(net.minecraft.text.Text.literal("\u00A7aStats reset."), false);
                }
            }
            OppTracker.tick(client);
            HudRenderer.tickMove(client);
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (player == client.player) {
                OppTracker.onAttackAttempt(client, entity, hitResult);
            }
            return ActionResult.PASS;
        });

        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (player == client.player) {
                OppTracker.onBlockAttack(client);
            }
            return ActionResult.PASS;
        });

        ClientCommandRegistrationCallback.EVENT.register(OppInfoCommand::register);
        ClientCommandRegistrationCallback.EVENT.register(OppInvCommand::register);

        HudElementRegistry.addFirst(Identifier.of("pvp-essentials", "hud"), (context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.world != null) {
                HudRenderer.render(context, tickCounter);
            }
        });
    }
}
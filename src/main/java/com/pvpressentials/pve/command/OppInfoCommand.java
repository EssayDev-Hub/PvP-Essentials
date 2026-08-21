package com.pvpressentials.pve.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.pvpressentials.pve.config.OppData;
import com.pvpressentials.pve.tracker.OppTracker;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public final class OppInfoCommand {
    private OppInfoCommand() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, RegistryWrapper.WrapperLookup registryAccess) {
        dispatcher.register(ClientCommandManager.literal("oppinfo")
                .then(ClientCommandManager.argument("player", StringArgumentType.greedyString())
                        .executes(OppInfoCommand::execute)));
    }

    private static int execute(CommandContext<FabricClientCommandSource> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "player");
        FabricClientCommandSource source = context.getSource();
        OppData data = OppTracker.getOpponent(name);

        int total = data.hitsLanded + data.hitsTaken + data.jumpResetsTotal + data.kills + data.deaths
                + data.fights.size() + data.killLog.size() + data.swings + data.threeBlockHits
                + data.shieldDisables + data.shieldStuns + data.reachCount;
        if (total == 0) {
            source.sendError(Text.literal("No data collected for \"" + name + "\" — events are only tracked while they are near you in the world."));
            return 0;
        }

        for (Text line : buildLines(data)) {
            source.sendFeedback(line);
        }
        return 1;
    }

    private static List<Text> buildLines(OppData data) {
        List<Text> lines = new ArrayList<>();
        lines.add(Text.literal("\u2501\u2501 oppinfo: " + data.name + " \u2501\u2501").withColor(0xFF00E676));

        lines.add(Text.literal("Jump resets: " + data.jumpResetsTotal + " \u00B7 " + data.jumpResetsPerfect + " perfect ("
                + String.format("%.1f%%", data.getJumpAccuracy()) + ") \u00B7 " + data.jumpResetsEarly + " early \u00B7 "
                + data.jumpResetsLate + " late \u00B7 " + data.jumpResetsMiss + " miss")
                .withColor(data.getJumpAccuracy() >= 70.0 ? 0xFF55FF55 : 0xFFFFFF55));

        if (data.swings > 0) {
            lines.add(Text.literal("Hit accuracy: " + data.hitsLanded + "/" + data.swings + (data.misses > 0 ? " (" + data.misses + " miss)" : "") + " ("
                    + String.format("%.1f%%", data.getHitAccuracy()) + ")").withColor(0xFF40C4FF));
        }
        lines.add(Text.literal("Stun accuracy: " + data.shieldStuns + "/" + data.shieldDisables + " ("
                + String.format("%.1f%%", data.getStunAccuracy()) + ")").withColor(0xFF64FFDA));
        if (data.reachCount > 0) {
            lines.add(Text.literal("Reach: avg " + String.format("%.3f", data.getAvgReach())
                    + " \u00B7 best " + String.format("%.3f", data.bestReach)).withColor(0xFFFF8A65));
        }
        if (data.threeBlockHits > 0) {
            lines.add(Text.literal("3-block hits: " + data.threeBlockHits).withColor(0xFF4DD0E1));
        }

        if (data.kills > 0) {
            lines.add(Text.literal("Kills (observed): " + data.kills).withColor(0xFFFF5252));
            for (int i = 0; i < Math.min(3, data.killLog.size()); i++) {
                OppData.KillEvent k = data.killLog.get(i);
                lines.add(Text.literal("  \u2022 " + k.victim + " (" + causeLabel(k.cause) + (k.tool.isEmpty() ? "" : " \u00B7 " + k.tool) + ") " + ago(k.timeMs)).withColor(0xFF9AA3B2));
            }
        }
        if (data.deaths > 0) {
            lines.add(Text.literal("Deaths (observed): " + data.deaths).withColor(0xFF9AA3B2));
        }

        if (!data.fights.isEmpty()) {
            lines.add(Text.literal("Fights: " + data.fights.size() + " exchanges").withColor(0xFFFFFFFF));
            for (int i = 0; i < Math.min(3, data.fights.size()); i++) {
                OppData.FightEvent f = data.fights.get(i);
                lines.add(Text.literal("  \u2022 " + causeLabel(f.cause) + " by " + f.attacker + (f.tool.isEmpty() ? "" : " (" + f.tool + ")") + " " + ago(f.timeMs)).withColor(0xFF9AA3B2));
            }
        }

        int usage = data.instaHealth + data.enderPearls + data.windCharges + data.goldenApples
                + data.enchantedGoldenApples + data.cobwebs + data.totems + data.xpBottles;
        if (usage > 0) {
            lines.add(Text.literal("Used: " + data.instaHealth + " pot \u00B7 " + data.enderPearls + " pearl \u00B7 "
                    + data.windCharges + " wind \u00B7 " + data.goldenApples + " gapple \u00B7 "
                    + data.enchantedGoldenApples + " egapple \u00B7 " + data.cobwebs + " web \u00B7 "
                    + data.totems + " totem \u00B7 " + data.xpBottles + " xp").withColor(0xFFFFE57F));
            lines.add(Text.literal("  use /oppinv " + data.name + " for a detailed usage report").withColor(0xFF8B93A7));
        }

        int durability = data.getPredictedDurabilityTotal();
        if (durability > 0) {
            lines.add(Text.literal("Armor durability taken: " + durability + " \u00B7 "
                    + data.predHelmet + " helm \u00B7 " + data.predChest + " chest \u00B7 "
                    + data.predLegs + " legs \u00B7 " + data.predBoots + " boots \u00B7 ~"
                    + data.predHp + " HP").withColor(0xFFB388FF));
        }
        return lines;
    }

    private static String causeLabel(String cause) {
        return switch (cause) {
            case "player_attack" -> "hit";
            case "mob_attack", "mob_attack_no_aggro" -> "mob hit";
            case "arrow" -> "arrow";
            case "trident" -> "trident";
            case "explosion", "player_explosion" -> "explosion";
            case "fall" -> "fell";
            case "lava", "in_fire", "on_fire" -> "fire";
            case "drown" -> "drowned";
            case "magic" -> "magic";
            case "lightning_bolt" -> "lightning";
            case "wither" -> "wither";
            case "sonic_boom" -> "sonic boom";
            default -> cause.replace('_', ' ');
        };
    }

    private static String ago(long ms) {
        long s = Math.max(0, (System.currentTimeMillis() - ms) / 1000);
        if (s < 60) {
            return s + "s ago";
        }
        long m = s / 60;
        if (m < 60) {
            return m + "m " + (s % 60) + "s ago";
        }
        return (m / 60) + "h ago";
    }
}

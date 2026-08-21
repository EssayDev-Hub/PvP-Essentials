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

public final class OppInvCommand {
    private OppInvCommand() {
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher, RegistryWrapper.WrapperLookup registryAccess) {
        dispatcher.register(ClientCommandManager.literal("oppinv")
                .then(ClientCommandManager.argument("player", StringArgumentType.greedyString())
                        .executes(OppInvCommand::execute)));
    }

    private static int execute(CommandContext<FabricClientCommandSource> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "player");
        FabricClientCommandSource source = context.getSource();
        OppData data = OppTracker.getOpponent(name);

        int usage = data.instaHealth + data.enderPearls + data.windCharges + data.goldenApples
                + data.enchantedGoldenApples + data.cobwebs + data.totems + data.xpBottles;
        if (usage == 0 && data.getPredictedDurabilityTotal() == 0) {
            source.sendError(Text.literal("No usage data collected for \"" + name + "\" — events are only tracked while they are near you in the world."));
            return 0;
        }

        for (Text line : buildLines(data)) {
            source.sendFeedback(line);
        }
        return 1;
    }

    private static List<Text> buildLines(OppData data) {
        List<Text> lines = new ArrayList<>();
        lines.add(Text.literal("\u2501\u2501 oppinv: " + data.name + " \u2501\u2501").withColor(0xFF00E676));

        if (data.instaHealth > 0) {
            lines.add(Text.literal("Insta health pots thrown: " + data.instaHealth).withColor(0xFFFF6B81));
        }
        if (data.enderPearls > 0) {
            lines.add(Text.literal("Ender pearls thrown: " + data.enderPearls).withColor(0xFF40C4FF));
        }
        if (data.windCharges > 0) {
            lines.add(Text.literal("Wind charges thrown: " + data.windCharges).withColor(0xFFB388FF));
        }
        if (data.goldenApples > 0) {
            lines.add(Text.literal("Golden apples eaten: " + data.goldenApples).withColor(0xFFFFE57F));
        }
        if (data.enchantedGoldenApples > 0) {
            lines.add(Text.literal("Enchanted golden apples eaten: " + data.enchantedGoldenApples).withColor(0xFF40FF81));
        }
        if (data.cobwebs > 0) {
            lines.add(Text.literal("Cobwebs placed: " + data.cobwebs).withColor(0xFFE1BEE7));
        }
        if (data.totems > 0) {
            lines.add(Text.literal("Totems popped: " + data.totems).withColor(0xFFFFB74D));
        }
        if (data.xpBottles > 0) {
            lines.add(Text.literal("XP bottles thrown: " + data.xpBottles).withColor(0xFF69F0AE));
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
}

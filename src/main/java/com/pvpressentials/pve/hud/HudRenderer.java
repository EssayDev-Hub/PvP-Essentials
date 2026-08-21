package com.pvpressentials.pve.hud;

import com.pvpressentials.pve.config.ConfigLoader;
import com.pvpressentials.pve.config.ModConfig;
import com.pvpressentials.pve.config.OppData;
import com.pvpressentials.pve.gui.UiKit;
import com.pvpressentials.pve.tracker.OppTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class HudRenderer {
    public static final int C_ACCENT = 0xFF00E676;
    public static final int C_GREEN = 0xFF55FF55;
    public static final int C_YELLOW = 0xFFFFFF55;
    public static final int C_RED = 0xFFFF5555;
    public static final int C_GRAY = 0xFF9AA3B2;
    public static final int C_WHITE = 0xFFFFFFFF;
    public static final int C_MISS = 0xFFFF5252;

    private static final String E_SWORD = "\u2694";
    private static final String E_SHIELD = "\u26E8";
    private static final String E_BOLT = "\u26A1";
    private static final String E_STAR = "\u2726";
    private static final String E_FAST = "\u23F1";
    private static final String E_CHECK = "\u2714";
    private static final String E_CROSS = "\u2716";

    private static final Map<String, int[]> lastRects = new HashMap<>();
    private static String dragModule;
    private static double dragOffsetX;
    private static double dragOffsetY;

    private HudRenderer() {
    }

    public static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) {
            return;
        }
        ModConfig config = ConfigLoader.get();
        lastRects.clear();

        drawModule(context, client, config.modules.jumpReset, "jumpReset", C_GREEN, jumpLines(config));
        drawModule(context, client, config.modules.reach, "reach", 0xFFFF5252, reachLines(config));
        drawModule(context, client, config.modules.coords, "coords", 0xFF40C4FF, coordsLines(client, config));
        drawModule(context, client, config.modules.fps, "fps", 0xFFB388FF, fpsLines(client, config));
        drawModule(context, client, config.modules.cps, "cps", 0xFFFFE57F, cpsLines(config));
        drawModule(context, client, config.modules.angle, "angle", 0xFF69F0AE, angleLines(client, config));
        drawModule(context, client, config.modules.hitAccuracy, "hitAccuracy", 0xFFFF8A65, hitLines(config));
        drawModule(context, client, config.modules.threeBlock, "threeBlock", 0xFF4DD0E1, threeLines(config));
        drawModule(context, client, config.modules.stunAccuracy, "stunAccuracy", 0xFF64FFDA, stunLines(client, config));
        drawModule(context, client, config.modules.macePrediction, "macePrediction", 0xFFFFB74D, slamLines(config));
        if (config.modules.hitColor.enabled) {
            drawModule(context, client, config.modules.hitColor, "hitColor", config.modules.hitColor.glowColor, hitColorLines(config));
        }
        drawModule(context, client, config.modules.fullbright, "fullbright", 0xFFFFD54F, fullbrightLines());
        drawModule(context, client, config.modules.oppInfo, "oppInfo", 0xFF26C6DA, oppLines(client, config));
        drawModule(context, client, config.modules.ping, "ping", 0xFF81D4FA, pingLines(client));

        if (config.moveMode) {
            drawMoveHint(context, client);
        }
    }

    private record Line(String text, int color) {
    }

    private static void drawModule(DrawContext context, MinecraftClient client, ModConfig.ModuleCfg cfg, String key, int accent, List<Line> lines) {
        if (!cfg.enabled || !cfg.showBox || lines.isEmpty()) {
            return;
        }
        TextRenderer textRenderer = client.textRenderer;
        float scale = cfg.textScale;

        int textW = 0;
        for (Line line : lines) {
            textW = Math.max(textW, textRenderer.getWidth(line.text));
        }
        int pad = 3;
        int lineH = textRenderer.fontHeight;
        boolean drawSkin = key.equals("oppInfo") && canDrawOppSkin(client);
        int skinW = drawSkin ? 30 : 0;
        int w = (int) Math.ceil((textW + skinW + pad * 2 + 4) * scale);
        int h = (int) Math.ceil((lines.size() * lineH + (lines.size() - 1) + pad * 2) * scale);
        int x = Math.round(cfg.x);
        int y = Math.round(cfg.y);

        if (cfg.showBox && cfg.boxAlpha > 0) {
            int boxFill = ((cfg.boxAlpha & 0xFF) << 24) | (cfg.boxColor & 0xFFFFFF);
            context.fill(x, y, x + w, y + h, boxFill);
        }
        context.fill(x, y, x + 2, y + h, accent);

        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(scale, scale);
        int tx = pad;
        if (drawSkin) {
            drawOppSkin(context, client, pad, pad - 2);
            tx = pad + 34;
        }
        int ty = pad;
        for (Line line : lines) {
            int color = cfg.textColor != C_WHITE ? cfg.textColor : line.color;
            context.drawText(textRenderer, line.text, tx, ty, color, true);
            ty += lineH + 1;
        }
        matrices.popMatrix();

        lastRects.put(key, new int[]{x, y, w, h});
    }

    private static List<Line> jumpLines(ModConfig config) {
        List<Line> out = new ArrayList<>();
        out.add(resultLine("Jump Reset", OppTracker.lastJumpResult, OppTracker.lastJumpTicks));
        if (config.modules.jumpReset.showAccuracy) {
            ModConfig.Stats s = config.stats;
            if (s.jumpTotal > 0) {
                out.add(new Line(String.format("Accuracy: %.1f%% (%d/%d)", 100.0 * s.jumpPerfect / s.jumpTotal, s.jumpPerfect, s.jumpTotal), C_WHITE));
            }
        }
        return out;
    }

    private static Line resultLine(String name, int result, int ticks) {
        if (result == OppTracker.R_PERFECT) {
            return new Line(name + ": Perfect", C_GREEN);
        }
        if (result == OppTracker.R_EARLY) {
            return new Line(name + ": Early -" + ticks + "t", C_YELLOW);
        }
        if (result == OppTracker.R_LATE) {
            return new Line(name + ": Late +" + ticks + "t", C_RED);
        }
        if (result == OppTracker.R_MISS) {
            return new Line(name + ": Missed", C_MISS);
        }
        return new Line(name + ": —", C_GRAY);
    }

    private static List<Line> reachLines(ModConfig config) {
        List<Line> out = new ArrayList<>();
        if (OppTracker.lastReach > 0f) {
            int color = OppTracker.lastReach >= 2.9f ? C_GREEN : C_WHITE;
            out.add(new Line(String.format("Reach: %.2f Blocks", OppTracker.lastReach), color));
        }
        return out;
    }

    private static List<Line> coordsLines(MinecraftClient client, ModConfig config) {
        List<Line> out = new ArrayList<>();
        var pos = client.player.getBlockPos();
        out.add(new Line("XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ(), C_WHITE));
        String biome = client.world.getBiome(pos).getKey().map(k -> k.getValue().getPath()).orElse("?");
        out.add(new Line(biome + " \u00B7 Facing " + facing(client.player.getYaw()), 0xFF40C4FF));
        return out;
    }

    private static String facing(float yaw) {
        String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        float norm = yaw % 360f;
        if (norm < 0) {
            norm += 360f;
        }
        return dirs[(int) Math.round(norm / 45f) % 8];
    }

    private static List<Line> fpsLines(MinecraftClient client, ModConfig config) {
        List<Line> out = new ArrayList<>();
        out.add(new Line(E_STAR + " FPS: " + client.getCurrentFps(), C_WHITE));
        return out;
    }

    private static List<Line> cpsLines(ModConfig config) {
        List<Line> out = new ArrayList<>();
        double cps = OppTracker.getCps();
        int color = cps >= 12 ? C_GREEN : cps >= 8 ? C_YELLOW : C_RED;
        out.add(new Line(E_BOLT + " CPS " + String.format("%.1f", cps) + "  " + sparkline(OppTracker.getCpsHistory()), color));
        return out;
    }

    private static String sparkline(float[] hist) {
        StringBuilder sb = new StringBuilder(hist.length);
        for (float v : hist) {
            int idx = (int) Math.round(Math.min(1f, Math.max(0f, v / 20f)) * 7f);
            sb.append("\u2581\u2582\u2583\u2584\u2585\u2586\u2587\u2588".charAt(idx));
        }
        return sb.toString();
    }

    private static List<Line> angleLines(MinecraftClient client, ModConfig config) {
        List<Line> out = new ArrayList<>();
        float yaw = client.player.getYaw() % 360f;
        if (yaw < 0) {
            yaw += 360f;
        }
        out.add(new Line(String.format("%.1f\u00B0", yaw), C_WHITE));
        return out;
    }

    private static List<Line> hitLines(ModConfig config) {
        List<Line> out = new ArrayList<>();
        ModConfig.Stats s = config.stats;
        int total = s.hits + s.misses;
        if (total > 0) {
            out.add(new Line(String.format("Hit Acc: %.1f%%", 100.0 * s.hits / total), C_WHITE));
            if (config.modules.hitAccuracy.showAccuracy) {
                out.add(new Line(E_CHECK + " Hits: " + s.hits + "  " + E_CROSS + " Misses: " + s.misses, C_GRAY));
            }
        } else {
            out.add(new Line("Hit Acc: —", C_GRAY));
        }
        return out;
    }

    private static List<Line> threeLines(ModConfig config) {
        List<Line> out = new ArrayList<>();
        ModConfig.Stats s = config.stats;
        int total = s.threePerfect + s.threeNear + s.threeNon;
        if (total > 0) {
            out.add(new Line(String.format("3-Block: %.1f%%", 100.0 * (s.threePerfect + s.threeNear) / total), C_WHITE));
            if (config.modules.threeBlock.showAccuracy) {
                out.add(new Line("Perfect: " + s.threePerfect + " · Near: " + s.threeNear + " · Non-3: " + s.threeNon, C_GRAY));
            }
        } else {
            out.add(new Line("3-Block: —", C_GRAY));
        }
        return out;
    }

    private static List<Line> stunLines(MinecraftClient client, ModConfig config) {
        List<Line> out = new ArrayList<>();
        ModConfig.Stats s = config.stats;
        if (s.shieldDisables > 0) {
            out.add(new Line(String.format("Stun Acc: %.1f%%", 100.0 * s.shieldStuns / s.shieldDisables), C_WHITE));
            if (config.modules.stunAccuracy.showAccuracy) {
                out.add(new Line("Stuns: " + s.shieldStuns + " \u00B7 Disables: " + s.shieldDisables, C_GRAY));
            }
        } else {
            out.add(new Line("Stun Acc: \u2014 (break a shield)", C_GRAY));
        }
        String oppName = OppTracker.currentOpponent;
        if (!oppName.isEmpty()) {
            OppData od = OppTracker.getOpponent(oppName);
            out.add(new Line("Theirs: " + od.shieldStuns + "/" + od.shieldDisables, C_GRAY));
        }
        return out;
    }

    private static List<Line> slamLines(ModConfig config) {
        List<Line> out = new ArrayList<>();
        if (OppTracker.lastSlamFall > 0) {
            out.add(new Line(String.format("Last Slam: %.2f blocks", OppTracker.lastSlamFall), C_WHITE));
            if (config.modules.macePrediction.showAccuracy) {
                out.add(new Line(String.format("%.1f hearts \u00B7 \u2212%d dur", OppTracker.lastSlamHearts, OppTracker.lastSlamDurability), C_GRAY));
            }
        } else {
            out.add(new Line("Mace Slam: —", C_GRAY));
        }
        return out;
    }

    private static List<Line> hitColorLines(ModConfig config) {
        List<Line> out = new ArrayList<>();
        out.add(new Line("Hit Glow: ON (0.5s)", C_WHITE));
        return out;
    }

    private static List<Line> fullbrightLines() {
        List<Line> out = new ArrayList<>();
        out.add(new Line("Fullbright: ON", C_WHITE));
        return out;
    }

    private static List<Line> pingLines(MinecraftClient client) {
        List<Line> out = new ArrayList<>();
        int ping = OppTracker.currentPing;
        if (ping < 0) {
            out.add(new Line(E_BOLT + " Ping: \u2014", C_GRAY));
            return out;
        }
        int color = ping < 60 ? C_GREEN : ping < 120 ? C_YELLOW : C_RED;
        out.add(new Line(E_BOLT + " Ping: " + ping + " ms", color));
        return out;
    }

    private static List<Line> oppLines(MinecraftClient client, ModConfig config) {
        List<Line> out = new ArrayList<>();
        String oppName = OppTracker.currentOpponent;
        if (oppName.isEmpty()) {
            out.add(new Line(E_SWORD + " Opp Info: \u2014", C_GRAY));
            return out;
        }
        AbstractClientPlayerEntity opp = findOpponent(client, oppName);
        if (opp == null) {
            out.add(new Line(E_SWORD + " vs " + oppName + " (left)", C_GRAY));
            return out;
        }
        PlayerEntity me = client.player;
        OppData o = OppTracker.getOpponent(oppName);
        OppData m = OppTracker.getOpponent(me.getName().getString());
        ModConfig.Stats s = config.stats;

        out.add(new Line(E_SWORD + " vs " + oppName, 0xFF26C6DA));
        if (config.modules.oppInfo.showWebs) {
            out.add(new Line("Webs " + o.cobwebs + "  |  " + s.cobwebs, C_WHITE));
        }
        if (config.modules.oppInfo.showPearls) {
            out.add(new Line("Pearls " + o.enderPearls + "  |  " + m.enderPearls, C_WHITE));
        }
        if (config.modules.oppInfo.showGaps) {
            out.add(new Line("Gaps " + o.goldenApples + "  |  " + m.goldenApples, C_WHITE));
        }
        if (config.modules.oppInfo.showEGaps) {
            out.add(new Line("E-Gaps " + o.enchantedGoldenApples + "  |  " + m.enchantedGoldenApples, C_WHITE));
        }
        if (config.modules.oppInfo.showTotems) {
            out.add(new Line("Totems " + o.totems + "  |  " + m.totems, C_WHITE));
        }
        if (config.modules.oppInfo.showInstaHeal) {
            out.add(new Line("Insta " + o.instaHealth + "  |  " + m.instaHealth, C_WHITE));
        }
        if (config.modules.oppInfo.showTaken) {
            out.add(new Line(E_SHIELD + " Taken " + o.hitsTaken + " | " + s.hitsTaken, C_WHITE));
        }
        out.add(new Line("XP " + o.xpBottles + " | " + m.xpBottles, C_WHITE));
        out.add(new Line("Wind " + o.windCharges + " | " + m.windCharges, C_WHITE));
        out.addAll(armorLines(o));
        out.add(new Line("HitAcc You " + accPct(s.hits, s.hits + s.misses) + " | " + pct(o.getHitAccuracy(), o.swings), C_WHITE));
        out.add(new Line("Reach You " + reachStr(m) + " | " + reachStr(o), C_WHITE));
        out.add(new Line("Stun You " + accPct(s.shieldStuns, s.shieldDisables) + " | " + pct(o.getStunAccuracy(), o.shieldDisables), C_WHITE));
        out.add(new Line("Jump You " + accPct(s.jumpPerfect, s.jumpTotal) + " | " + pct(o.getJumpAccuracy(), o.jumpResetsTotal), C_WHITE));
        return out;
    }

    private static List<Line> armorLines(OppData o) {
        List<Line> out = new ArrayList<>();
        if (o.hasObservedArmor()) {
            addArmorPiece(out, "Helmet", o.helmDura, o.helmMax, false);
            addArmorPiece(out, "Chest", o.chestDura, o.chestMax, false);
            addArmorPiece(out, "Legs", o.legsDura, o.legsMax, false);
            addArmorPiece(out, "Boots", o.bootsDura, o.bootsMax, false);
        } else if (o.predictionMode && o.armorPoints > 0) {
            int[] maxes = tierMaxes(o.armorPoints);
            out.add(new Line("Armor \u2248 " + tierName(o.armorPoints) + " (" + o.armorPoints + "pts, U3)", C_GRAY));
            addArmorPiece(out, "Helmet", predRemaining(maxes[0], o.predHelmet), maxes[0], true);
            addArmorPiece(out, "Chest", predRemaining(maxes[1], o.predChest), maxes[1], true);
            addArmorPiece(out, "Legs", predRemaining(maxes[2], o.predLegs), maxes[2], true);
            addArmorPiece(out, "Boots", predRemaining(maxes[3], o.predBoots), maxes[3], true);
        }
        return out;
    }

    private static void addArmorPiece(List<Line> out, String name, int remaining, int max, boolean predicted) {
        if (max <= 0 || remaining < 0) {
            return;
        }
        int pct = (int) Math.round(100.0 * remaining / max);
        int color = pct >= 50 ? C_GREEN : pct >= 25 ? C_YELLOW : C_RED;
        out.add(new Line(name + " " + (predicted ? "~" : "") + pct + "%", color));
    }

    private static int predRemaining(int max, int lost) {
        return Math.max(0, max - lost);
    }

    private static int[] tierMaxes(int armorPoints) {
        if (armorPoints >= 18) {
            return new int[]{363, 528, 495, 429};
        }
        if (armorPoints >= 14) {
            return new int[]{165, 240, 225, 195};
        }
        if (armorPoints >= 12) {
            return new int[]{165, 240, 225, 195};
        }
        if (armorPoints >= 10) {
            return new int[]{77, 112, 105, 91};
        }
        return new int[]{55, 80, 75, 65};
    }

    private static String tierName(int armorPoints) {
        if (armorPoints >= 18) {
            return "Diamond";
        }
        if (armorPoints >= 14) {
            return "Iron";
        }
        if (armorPoints >= 12) {
            return "Chain";
        }
        if (armorPoints >= 10) {
            return "Gold";
        }
        return "Leather";
    }

    private static String accPct(int good, int total) {
        if (total <= 0) {
            return "\u2014";
        }
        return String.format("%.0f%%", 100.0 * good / total);
    }

    private static String pct(double pct, int total) {
        if (total <= 0) {
            return "\u2014";
        }
        return String.format("%.0f%%", pct);
    }

    private static String reachStr(OppData d) {
        if (d.reachCount <= 0) {
            return "\u2014";
        }
        return String.format("%.2f", d.getAvgReach());
    }

    private static AbstractClientPlayerEntity findOpponent(MinecraftClient client, String name) {
        if (name.isEmpty() || client.world == null) {
            return null;
        }
        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof AbstractClientPlayerEntity p && p != client.player
                    && p.getName().getString().equalsIgnoreCase(name)) {
                return p;
            }
        }
        return null;
    }

    private static boolean canDrawOppSkin(MinecraftClient client) {
        return ConfigLoader.get().modules.oppInfo.showSkin
                && findOpponent(client, OppTracker.currentOpponent) != null;
    }

    private static void drawOppSkin(DrawContext context, MinecraftClient client, int x, int y) {
        try {
            AbstractClientPlayerEntity opp = findOpponent(client, OppTracker.currentOpponent);
            if (opp == null) {
                return;
            }
            SkinTextures st = opp.getSkin();
            Identifier tex = st.body().texturePath();
            AbstractTexture texture = client.getTextureManager().getTexture(tex);
            if (texture == null) {
                return;
            }
            int size = 26;
            float hf = 8f / 64f;
            float hg = 16f / 64f;
            context.drawTexturedQuad(tex, x, y, x + size, y + size, hf, hf, hg, hg);
            context.drawTexturedQuad(tex, x, y, x + size, y + size, 40f / 64f, hf, 48f / 64f, hg);
        } catch (Exception ignored) {
        }
    }

    private static void drawMoveHint(DrawContext context, MinecraftClient client) {
        TextRenderer textRenderer = client.textRenderer;
        String hint = "Drag a box to move it — release to save";
        int w = textRenderer.getWidth(hint);
        int x = (client.getWindow().getScaledWidth() - w) / 2;
        int y = 8;
        context.fill(x - 4, y - 2, x + w + 4, y + 11, 0xAA000000);
        context.drawText(textRenderer, hint, x, y, C_YELLOW, true);
    }

    public static void tickMove(MinecraftClient client) {
        if (!ConfigLoader.get().moveMode || client.world == null) {
            dragModule = null;
            return;
        }
        long handle = client.getWindow() == null ? 0L : client.getWindow().getHandle();
        boolean pressed = handle != 0L && GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        double mx = client.mouse.getScaledX(client.getWindow());
        double my = client.mouse.getScaledY(client.getWindow());

        if (pressed && dragModule == null) {
            for (Map.Entry<String, int[]> entry : lastRects.entrySet()) {
                int[] r = entry.getValue();
                if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                    dragModule = entry.getKey();
                    dragOffsetX = r[0] - mx;
                    dragOffsetY = r[1] - my;
                    break;
                }
            }
        }

        if (dragModule != null) {
            ModConfig.ModuleCfg cfg = moduleByName(dragModule);
            if (cfg != null) {
                cfg.x = (float) Math.max(0, mx + dragOffsetX);
                cfg.y = (float) Math.max(0, my + dragOffsetY);
            }
            if (!pressed) {
                ConfigLoader.save();
                dragModule = null;
            }
        }
    }

    private static ModConfig.ModuleCfg moduleByName(String key) {
        ModConfig.Modules m = ConfigLoader.get().modules;
        return switch (key) {
            case "jumpReset" -> m.jumpReset;
            case "reach" -> m.reach;
            case "coords" -> m.coords;
            case "fps" -> m.fps;
            case "cps" -> m.cps;
            case "angle" -> m.angle;
            case "hitAccuracy" -> m.hitAccuracy;
            case "threeBlock" -> m.threeBlock;
            case "stunAccuracy" -> m.stunAccuracy;
            case "macePrediction" -> m.macePrediction;
            case "hitColor" -> m.hitColor;
            case "oppInfo" -> m.oppInfo;
            case "ping" -> m.ping;
            default -> null;
        };
    }
}
package com.pvpressentials.pve.gui;

import com.pvpressentials.pve.config.ConfigLoader;
import com.pvpressentials.pve.config.ModConfig;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class ModuleSettingsScreen extends Screen {
    private record Rect(String id, int x, int y, int w, int h) {
    }

    private final String moduleKey;
    private final String moduleLabel;
    private final List<Rect> rects = new ArrayList<>();
    private boolean scaleDragging;
    private boolean opacityDragging;
    private boolean thicknessDragging;
    private float time;
    private int scrollPx;
    private int contentEndY;
    private int panelY = 24;
    private int panelH = 470;

    public ModuleSettingsScreen(String moduleKey) {
        super(Text.literal("Module Settings"));
        this.moduleKey = moduleKey;
        this.moduleLabel = labelOf(moduleKey);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        time += delta;
        ModConfig config = ConfigLoader.get();
        rects.clear();

        int w = this.width;
        int h = this.height;
        context.fill(0, 0, w, h, UiKit.BG_TOP);
        context.fillGradient(0, 0, w, h >> 1, 0xFF101C38, UiKit.BG_TOP);
        context.fillGradient(0, h >> 1, w, h, UiKit.BG_TOP, UiKit.BG_BOTTOM);
        UiKit.bgParticles(context, time, w, h);

        int accent = UiKit.hsla(time * 0.35f, 0.75f, 0.55f, 255);
        int accent2 = UiKit.hsla(time * 0.35f + 45f, 0.85f, 0.6f, 255);
        int panelW = Math.min(360, w - 16);
        int panelX = (w - panelW) / 2;
        panelY = 24;
        panelH = Math.min(h - 36, moduleKey.equals("oppInfo") ? 680 : 470);
        drawPanel(context, panelX, panelY, panelW, panelH, accent, accent2, mouseX, mouseY);

        UiKit.shimmerText(this.textRenderer, context, "\u2699 " + moduleLabel, panelX + 14, panelY + 10, time * 40f + 30f, time);
        context.drawText(this.textRenderer, Text.literal("Right-clicked module \u00B7 drag in-game to move the box"), panelX + 14, panelY + 32, UiKit.TEXT_DIM, true);

        int contentTop = panelY + 44;
        int contentBottom = panelY + panelH - 16;
        int scrollable = Math.max(0, contentEndY + 10 - contentBottom);
        scrollPx = Math.max(0, Math.min(scrollable, scrollPx));
        int y = contentTop - scrollPx;
        context.enableScissor(panelX, contentTop, panelW, contentBottom - contentTop);
        String desc = descriptionOf(moduleKey);
        if (!desc.isEmpty()) {
            context.drawText(this.textRenderer, Text.literal("\u25B8 what it does"), panelX + 14, y, accent, true);
            y += 12;
            for (String line : wrap(desc, 42)) {
                context.drawText(this.textRenderer, Text.literal(line), panelX + 14, y, UiKit.TEXT_DIM, true);
                y += 10;
            }
            y += 6;
        }
        ModConfig.ModuleCfg module = moduleOf(moduleKey, config);

        y = drawToggleRow(context, "Enabled", "toggle_on", module.enabled, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 8;
        if (hasAccuracyLine(moduleKey)) {
            y = drawToggleRow(context, "Show Accuracy Line", "toggle_acc", module.showAccuracy, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 10;
        }
        y = drawToggleRow(context, "Show Textbox", "toggle_box", module.showBox, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 10;
        if (moduleKey.equals("oppInfo")) {
            y = drawToggleRow(context, "Show Skin", "toggle_skin", module.showSkin, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 8;
            y = drawToggleRow(context, "Show Webs", "toggle_webs", module.showWebs, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 8;
            y = drawToggleRow(context, "Show Pearls", "toggle_pearls", module.showPearls, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 8;
            y = drawToggleRow(context, "Show Gaps", "toggle_gaps", module.showGaps, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 8;
            y = drawToggleRow(context, "Show E-Gaps", "toggle_egaps", module.showEGaps, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 8;
            y = drawToggleRow(context, "Show Totems", "toggle_totems", module.showTotems, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 8;
            y = drawToggleRow(context, "Show Insta Heal", "toggle_insta", module.showInstaHeal, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 8;
            y = drawToggleRow(context, "Show Taken", "toggle_taken", module.showTaken, panelX + 14, y, panelW - 28, accent, mouseX, mouseY) + 10;
        }

        context.drawText(this.textRenderer, Text.literal("Text Scale"), panelX + 14, y + 3, UiKit.TEXT, true);
        y = drawSliderRow(context, "Scale", "slider_scale", Math.round(module.textScale * 100f), 50, 250, panelX + 14, y, panelW - 28, accent) + 6;

        context.drawText(this.textRenderer, Text.literal("Text Color"), panelX + 14, y + 4, UiKit.TEXT, true);
        int sy = y;
        for (int i = 0; i < UiKit.PALETTE.length; i++) {
            int sxw = panelX + 14 + 64 + (i % 6) * 18;
            int syw = sy + (i / 6) * 18;
            boolean sel = module.textColor == UiKit.PALETTE[i];
            if (sel) {
                context.fill(sxw - 1, syw - 1, sxw + 15, syw + 15, UiKit.TEXT);
            }
            context.fill(sxw, syw, sxw + 13, syw + 13, UiKit.PALETTE[i]);
            rects.add(new Rect("textcolor_" + i, sxw - 1, syw - 1, 15, 15));
        }
        y = sy + (UiKit.PALETTE.length > 6 ? 36 : 18) + 8;

        context.drawText(this.textRenderer, Text.literal("Box Color"), panelX + 14, y + 4, UiKit.TEXT, true);
        int by = y;
        for (int i = 0; i < UiKit.PALETTE.length; i++) {
            int sxw = panelX + 14 + 64 + (i % 6) * 18;
            int syw = by + (i / 6) * 18;
            boolean sel = module.boxColor == UiKit.PALETTE[i];
            if (sel) {
                context.fill(sxw - 1, syw - 1, sxw + 15, syw + 15, UiKit.TEXT);
            }
            context.fill(sxw, syw, sxw + 13, syw + 13, UiKit.PALETTE[i]);
            rects.add(new Rect("boxcolor_" + i, sxw - 1, syw - 1, 15, 15));
        }
        y = by + (UiKit.PALETTE.length > 6 ? 36 : 18) + 8;

        y = drawSliderRow(context, "Box Opacity", "slider_opacity", module.boxAlpha, 0, 255, panelX + 14, y, panelW - 28, accent) + 6;

        if (moduleKey.equals("hitColor")) {
            context.drawText(this.textRenderer, Text.literal("Glow Color"), panelX + 14, y + 4, UiKit.TEXT, true);
            int gy = y;
            for (int i = 0; i < UiKit.PALETTE.length; i++) {
                int sxw = panelX + 14 + 64 + (i % 6) * 18;
                int syw = gy + (i / 6) * 18;
                boolean sel = module.glowColor == UiKit.PALETTE[i] || (i == 0 && module.glowColor == 0xFFFF2020);
                if (sel) {
                    context.fill(sxw - 1, syw - 1, sxw + 15, syw + 15, UiKit.TEXT);
                }
                context.fill(sxw, syw, sxw + 13, syw + 13, UiKit.PALETTE[i]);
                rects.add(new Rect("glowcolor_" + i, sxw - 1, syw - 1, 15, 15));
            }
            context.drawText(this.textRenderer, Text.literal("(white = default red)"), panelX + 14 + 64 + 6 * 18, gy + 2, UiKit.TEXT_DIM, true);
            y = gy + (UiKit.PALETTE.length > 6 ? 36 : 18) + 8;
            y = drawSliderRow(context, "Glow Thickness", "slider_thickness", module.glowThickness, 1, 8, panelX + 14, y, panelW - 28, accent) + 6;
        }

        y += 6;
        boolean resetHover = mouseX >= panelX + 14 && mouseX <= panelX + panelW - 14 && mouseY >= y && mouseY <= y + 22;
        UiKit.roundedRect(context, panelX + 14, y, panelW - 28, 22, 6, resetHover ? 0xFF4A2323 : 0xFF3A1A1A);
        context.drawText(this.textRenderer, Text.literal("Reset Position"), panelX + 22, y + 7, 0xFFFF6B6B, true);
        rects.add(new Rect("reset_pos", panelX + 14, y, panelW - 28, 22));
        contentEndY = y + 22;
        context.disableScissor();

        context.drawText(this.textRenderer, Text.literal("ESC saves & closes \u00B7 scroll to see more \u00B7 click empty color to clear"), panelX + 14, panelY + panelH - 11, UiKit.TEXT_DIM, true);
    }

    private void drawPanel(DrawContext context, int x, int y, int w, int h, int accent, int accent2, int mouseX, int mouseY) {
        UiKit.glowRect(context, x, y, w, h, 8, UiKit.PANEL, 0.35f);
        UiKit.glowRect(context, x - 2, y - 2, w + 4, h + 4, 12, UiKit.alpha(accent, 14), 1f);
        UiKit.hGradient(context, x + 8, y, w - 16, 2, accent, accent2);
        UiKit.glowRect(context, x + 8, y + 1, w - 16, 2, 2, UiKit.alpha(accent, 60), 1f);
        context.fill(x + 8, y + 2, x + w - 8, y + 3, 0xFF0A0F1D);
        context.fill(x, y, x + 8, y + 2, 0xFF0A0F1D);
        context.fill(x + w - 8, y, x + w, y + 2, 0xFF0A0F1D);
    }

    private int drawToggleRow(DrawContext context, String label, String id, boolean on, int x, int y, int rowW, int accent, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + rowW && mouseY >= y && mouseY <= y + 16;
        if (hovered) {
            context.fill(x, y, x + rowW, y + 16, 0x143A465F);
        }
        if (on) {
            context.fill(x, y, x + 2, y + 16, accent);
        }
        context.drawText(this.textRenderer, Text.literal(label), x + 2, y + 4, UiKit.TEXT, true);
        UiKit.pill(context, x + rowW - 44, y + 1, 40, 14, on, accent);
        rects.add(new Rect(id, x + rowW - 46, y - 2, 46, 18));
        return y + 18;
    }

    private int drawSliderRow(DrawContext context, String label, String id, int value, int min, int max, int x, int y, int rowW, int accent) {
        context.drawText(this.textRenderer, Text.literal(String.format("%s: %d", label, value)), x + 2, y + 3, UiKit.TEXT, true);
        int tx = x + 90;
        int tw = rowW - 98;
        int ty = y + 7;
        float frac = (float) (value - min) / (max - min);
        context.fill(tx, ty, tx + tw, ty + 3, UiKit.TRACK);
        context.fill(tx, ty, tx + Math.round(frac * tw), ty + 3, accent);
        int thumb = tx + Math.round(frac * tw);
        context.fill(thumb - 4, ty - 3, thumb + 4, ty + 6, UiKit.TEXT);
        rects.add(new Rect(id, tx - 6, ty - 8, tw + 12, 18));
        return y + 20;
    }

    private void drawPill(DrawContext context, int x, int y, int w, int h, boolean on, int accent) {
        UiKit.pill(context, x, y, w, h, on, accent);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubleClicked) {
        if (click.button() != 0) {
            return super.mouseClicked(click, doubleClicked);
        }
        double mouseX = click.x();
        double mouseY = click.y();
        ModConfig config = ConfigLoader.get();
        ModConfig.ModuleCfg module = moduleOf(moduleKey, config);
        if (module == null) {
            return super.mouseClicked(click, doubleClicked);
        }
        for (Rect r : rects) {
            if (mouseX >= r.x && mouseX <= r.x + r.w && mouseY >= r.y && mouseY <= r.y + r.h) {
                switch (r.id) {
                    case "toggle_on" -> module.enabled = !module.enabled;
                    case "toggle_acc" -> module.showAccuracy = !module.showAccuracy;
                    case "toggle_box" -> module.showBox = !module.showBox;
                    case "toggle_skin" -> module.showSkin = !module.showSkin;
                    case "toggle_webs" -> module.showWebs = !module.showWebs;
                    case "toggle_pearls" -> module.showPearls = !module.showPearls;
                    case "toggle_gaps" -> module.showGaps = !module.showGaps;
                    case "toggle_egaps" -> module.showEGaps = !module.showEGaps;
                    case "toggle_totems" -> module.showTotems = !module.showTotems;
                    case "toggle_insta" -> module.showInstaHeal = !module.showInstaHeal;
                    case "toggle_taken" -> module.showTaken = !module.showTaken;
                    case "reset_pos" -> resetPosition(module, moduleKey);
                    case "slider_scale" -> {
                        scaleDragging = true;
                        applySlider(mouseX, r, Math.round(module.textScale * 100f), 50, 250, v -> module.textScale = v / 100f);
                    }
                    case "slider_opacity" -> {
                        opacityDragging = true;
                        applySlider(mouseX, r, module.boxAlpha, 0, 255, v -> module.boxAlpha = v);
                    }
                    case "slider_thickness" -> {
                        thicknessDragging = true;
                        applySlider(mouseX, r, module.glowThickness, 1, 8, v -> module.glowThickness = v);
                    }
                    default -> {
                        if (r.id.startsWith("textcolor_")) {
                            module.textColor = UiKit.PALETTE[Integer.parseInt(r.id.substring(10))];
                        } else if (r.id.startsWith("boxcolor_")) {
                            int idx = Integer.parseInt(r.id.substring(9));
                            module.boxColor = idx == 0 ? 0x00000000 : UiKit.PALETTE[idx];
                        } else if (r.id.startsWith("glowcolor_")) {
                            int idx = Integer.parseInt(r.id.substring(10));
                            module.glowColor = idx == 0 ? 0xFFFF2020 : UiKit.PALETTE[idx];
                        } else {
                            continue;
                        }
                    }
                }
                ConfigLoader.save();
                return true;
            }
        }
        return super.mouseClicked(click, doubleClicked);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (scaleDragging || opacityDragging || thicknessDragging) {
            ModConfig config = ConfigLoader.get();
            ModConfig.ModuleCfg module = moduleOf(moduleKey, config);
            if (module == null) {
                return super.mouseDragged(click, deltaX, deltaY);
            }
            for (Rect r : rects) {
                if (r.id.equals("slider_scale") && scaleDragging) {
                    applySlider(click.x(), r, Math.round(module.textScale * 100f), 50, 250, v -> module.textScale = v / 100f);
                    return true;
                }
                if (r.id.equals("slider_opacity") && opacityDragging) {
                    applySlider(click.x(), r, module.boxAlpha, 0, 255, v -> module.boxAlpha = v);
                    return true;
                }
                if (r.id.equals("slider_thickness") && thicknessDragging) {
                    applySlider(click.x(), r, module.glowThickness, 1, 8, v -> module.glowThickness = v);
                    return true;
                }
            }
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (scaleDragging || opacityDragging || thicknessDragging) {
            scaleDragging = false;
            opacityDragging = false;
            thicknessDragging = false;
            ConfigLoader.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int contentTop = panelY + 44;
        int contentBottom = panelY + panelH - 16;
        int scrollable = Math.max(0, contentEndY + 10 - contentBottom);
        scrollPx = (int) Math.max(0, Math.min(scrollable, scrollPx - verticalAmount * 20));
        return true;
    }

    private void applySlider(double mouseX, Rect r, int current, int min, int max, java.util.function.IntConsumer setter) {
        int tx = r.x + 6;
        int tw = r.w - 12;
        float frac = (float) ((mouseX - tx) / (double) tw);
        frac = Math.max(0f, Math.min(1f, frac));
        setter.accept(Math.round(min + frac * (max - min)));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    public static ModConfig.ModuleCfg moduleOf(String key, ModConfig config) {
        ModConfig.Modules m = config.modules;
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
            case "fullbright" -> m.fullbright;
            case "oppInfo" -> m.oppInfo;
            case "ping" -> m.ping;
            default -> null;
        };
    }

    public static String labelOf(String key) {
        return switch (key) {
            case "jumpReset" -> "Jump Reset";
            case "reach" -> "Reach";
            case "coords" -> "Coordinates";
            case "fps" -> "FPS";
            case "cps" -> "CPS";
            case "angle" -> "Angle";
            case "hitAccuracy" -> "Hit Accuracy";
            case "threeBlock" -> "3-Block";
            case "stunAccuracy" -> "Stun Accuracy";
            case "macePrediction" -> "Mace Prediction";
            case "hitColor" -> "Hit Glow";
            case "fullbright" -> "Fullbright";
            case "oppInfo" -> "Opp Info";
            case "ping" -> "Ping";
            default -> key;
        };
    }

    private static String descriptionOf(String key) {
        return switch (key) {
            case "jumpReset" -> "Counts only the resets you actually attempt: press jump within 20 ticks of taking damage. Perfect = within 1 tick, late = within 8, early = you jumped just before the hit. If you don't jump after damage, nothing is counted.";
            case "reach" -> "Shows the horizontal distance of your last confirmed hit (how far apart you were when it landed). Only hits that actually deal damage update this, capped at the ~3.3 block trade limit. Vertical height differences no longer inflate it.";
            case "coords" -> "Shows your current X Y Z position, the biome you're standing in and the compass direction you're facing (N, NE, E, SE, S, SW, W, NW).";
            case "fps" -> "Shows your current frames per second.";
            case "cps" -> "Shows your clicks per second (left + right combined) with a live sparkline of your last few seconds \u2014 green at 12+, yellow at 8+, red below.";
            case "angle" -> "Shows your horizontal facing (yaw) in degrees, like 42.5\u00B0.";
            case "hitAccuracy" -> "Confirmed hits vs misses. A miss only counts when your swing doesn't land while you're within a 3 block radius of the last player you hit \u2014 swinging at nothing else doesn't count.";
            case "threeBlock" -> "How often you land a hit with 2.9+ blocks of horizontal separation. In 1.9+ PvP that's the edge of your reach, so those are excellent trades \u2014 height differences don't count.";
            case "stunAccuracy" -> "Tracks axe hits that break the enemy's shield. A stun = the follow-up hit lands while they're still stunned (shield down and airborne from the knockback). A plain axe shield break is a disable, not a stun.";
            case "macePrediction" -> "Every mace hit with 2+ blocks of fall sends a single chat line: fall distance, predicted hearts, damage and armor durability lost \u2014 including attack cooldown, crit, density and sharpness.";
            case "hitColor" -> "When your attack lands on a player, they glow clientside for 0.5 seconds. Pick the glow color below \u2014 default is red.";
            case "fullbright" -> "Raises your brightness to maximum so you can see in the dark \u2014 no torches needed. Effect only, no chat messages.";
            case "oppInfo" -> "Shows a textbox comparing your item usage (webs, pearls, gaps, e-gaps, instant health, XP, wind charges) and your accuracy (hit, reach, stun, jump reset) against the player you last hit or who last hit you. Also shows their armor with real durability when the server syncs it; otherwise 2 weapon hits calibrate their armor (strength/sharpness math) and it predicts every piece's durability with Unbreaking III. Each row can be toggled in these settings.";
            case "ping" -> "Shows your latency to the server in milliseconds \u2014 green under 60, yellow under 120, red above.";
            default -> "";
        };
    }

    private static boolean hasAccuracyLine(String key) {
        return switch (key) {
            case "jumpReset", "hitAccuracy", "threeBlock", "stunAccuracy", "macePrediction" -> true;
            default -> false;
        };
    }

    private static final String[] MODULE_ORDER = {
            "jumpReset", "reach", "coords", "fps", "cps", "angle", "hitAccuracy", "threeBlock",
            "stunAccuracy", "macePrediction", "hitColor", "fullbright", "oppInfo", "ping"
    };

    private static void resetPosition(ModConfig.ModuleCfg module, String key) {
        int idx = java.util.Arrays.asList(MODULE_ORDER).indexOf(key);
        module.x = 6;
        module.y = 10 + Math.max(0, idx) * 24;
    }

    private static List<String> wrap(String text, int maxChars) {
        List<String> out = new ArrayList<>();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        for (String word : words) {
            if (line.length() > 0 && line.length() + word.length() + 1 > maxChars) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) {
                line.append(' ');
            }
            line.append(word);
        }
        if (line.length() > 0) {
            out.add(line.toString());
        }
        return out;
    }
}

package com.pvpressentials.pve.gui;

import com.pvpressentials.pve.config.ConfigLoader;
import com.pvpressentials.pve.config.ModConfig;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class SettingsScreen extends Screen {
    private static final String TAB_MODULES = "tab_modules";
    private static final String TAB_PREDICTION = "tab_prediction";
    private static final String TAB_PERF = "tab_perf";
    private static final String TAB_MISC = "tab_misc";

    private record Rect(String id, int x, int y, int w, int h) {
    }

    public record ModuleEntry(String label, String key, int accent, String desc) {
    }

    private static final ModuleEntry[] MODULES = {
            new ModuleEntry("Jump Reset", "jumpReset", 0xFF55FF55, "resets attempted within 20 ticks"),
            new ModuleEntry("Reach", "reach", 0xFFFF5252, "last confirmed hit distance"),
            new ModuleEntry("FPS", "fps", 0xFFB388FF, "frames per second"),
            new ModuleEntry("CPS", "cps", 0xFFFFE57F, "clicks per second"),
            new ModuleEntry("Ping", "ping", 0xFF81D4FA, "latency to the server"),
            new ModuleEntry("Opp Info", "oppInfo", 0xFF26C6DA, "their armor & items vs yours"),
            new ModuleEntry("Hit Glow", "hitColor", 0xFFFF2020, "glow the player you hit for 0.5s"),
            new ModuleEntry("Fullbright", "fullbright", 0xFFFFD54F, "max brightness, no torches"),
            new ModuleEntry("Coordinates", "coords", 0xFF40C4FF, "X Y Z position"),
            new ModuleEntry("Angle", "angle", 0xFF69F0AE, "yaw in degrees"),
            new ModuleEntry("Hit Accuracy", "hitAccuracy", 0xFFFF8A65, "confirmed hits vs swings"),
            new ModuleEntry("3-Block", "threeBlock", 0xFF4DD0E1, "2.9+ block hits"),
            new ModuleEntry("Stun Accuracy", "stunAccuracy", 0xFF64FFDA, "axe shield breaks"),
            new ModuleEntry("Mace Prediction", "macePrediction", 0xFFFFB74D, "slam damage & durability")
    };

    private String tab = TAB_MODULES;
    private final List<Rect> rects = new ArrayList<>();
    private float time;

    public SettingsScreen() {
        super(Text.literal("PVP Essentials Client"));
    }

    public static ModConfig.ModuleCfg moduleOf(String key) {
        return ModuleSettingsScreen.moduleOf(key, ConfigLoader.get());
    }

    public static String labelOf(String key) {
        return ModuleSettingsScreen.labelOf(key);
    }

    public static void setModuleToggle(String key, boolean on) {
        ModConfig.ModuleCfg cfg = moduleOf(key);
        if (cfg != null) {
            cfg.enabled = on;
            ConfigLoader.save();
        }
    }

    public static void resetLayout() {
        ModConfig config = ConfigLoader.get();
        config.modules = new ModConfig.Modules();
        ConfigLoader.save();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        time += delta;
        rects.clear();

        int w = this.width;
        int h = this.height;
        context.fill(0, 0, w, h, UiKit.BG_TOP);
        context.fillGradient(0, 0, w, h >> 1, 0xFF101C38, UiKit.BG_TOP);
        context.fillGradient(0, h >> 1, w, h, UiKit.BG_TOP, UiKit.BG_BOTTOM);
        UiKit.bgParticles(context, time, w, h);

        int accent = UiKit.hsla(time * 0.35f, 0.75f, 0.55f, 255);
        int accent2 = UiKit.hsla(time * 0.35f + 45f, 0.85f, 0.6f, 255);

        int panelW = Math.min(560, w - 16);
        int panelH = Math.min(h - 20, 520);
        int panelX = (w - panelW) / 2;
        int panelY = 10;

        UiKit.glowRect(context, panelX, panelY, panelW, panelH, 12, UiKit.PANEL, 0.35f);
        UiKit.glowRect(context, panelX - 3, panelY - 3, panelW + 6, panelH + 6, 16, UiKit.alpha(accent, 16), 1f);
        UiKit.hGradient(context, panelX + 10, panelY, panelW - 20, 3, accent, accent2);
        UiKit.glowRect(context, panelX + 10, panelY + 1, panelW - 20, 3, 2, UiKit.alpha(accent, 60), 1f);
        context.fill(panelX + 10, panelY + 3, panelX + panelW - 10, panelY + 4, 0x2E000000);
        context.fill(panelX, panelY, panelX + 10, panelY + 3, 0xFF0A0F1D);
        context.fill(panelX + panelW - 10, panelY, panelX + panelW, panelY + 3, 0xFF0A0F1D);

        UiKit.shimmerText(this.textRenderer, context, "\u2728 PVP Essentials Client", panelX + 16, panelY + 8, time * 40f, time);
        context.drawText(this.textRenderer, Text.literal("your personal PvP stat suite"), panelX + 17, panelY + 33, UiKit.TEXT_DIM, true);
        context.drawText(this.textRenderer, Text.literal("your personal PvP stat suite"), panelX + 16, panelY + 32, UiKit.alpha(UiKit.TEXT, 220), true);

        int tabY = panelY + 48;
        int tabH = 26;
        int tabW = (panelW - 32 - 3 * 6) / 4;
        String[][] tabs = {
                {TAB_MODULES, "\u2699 Modules"},
                {TAB_PREDICTION, "\u26A1 Prediction"},
                {TAB_PERF, "\u26A1\uFE0F Performance"},
                {TAB_MISC, "\u2699\uFE0F Misc"}
        };
        for (int i = 0; i < tabs.length; i++) {
            int tx = panelX + 16 + i * (tabW + 6);
            boolean active = tab.equals(tabs[i][0]);
            boolean hovered = mouseX >= tx && mouseX <= tx + tabW && mouseY >= tabY && mouseY <= tabY + tabH;
            if (active) {
                UiKit.glowRect(context, tx, tabY, tabW, tabH, 6, UiKit.alpha(accent, 26), 1f);
            }
            UiKit.roundedRect(context, tx, tabY, tabW, tabH, 6, active ? 0xFF123524 : (hovered ? 0xFF1E2740 : 0xFF18203A));
            if (active) {
                UiKit.hGradient(context, tx, tabY, tabW, 2, accent, accent2);
                UiKit.glowRect(context, tx, tabY + tabH - 3, tabW, 3, 2, UiKit.alpha(accent, 120), 1f);
            } else if (hovered) {
                context.fill(tx, tabY + tabH - 1, tx + tabW, tabY + tabH, 0x553A465F);
            }
            int lw = this.textRenderer.getWidth(tabs[i][1]);
            context.drawText(this.textRenderer, Text.literal(tabs[i][1]), tx + (tabW - lw) / 2, tabY + 8, active ? accent : (hovered ? UiKit.TEXT : UiKit.TEXT_DIM), true);
            rects.add(new Rect(tabs[i][0], tx, tabY, tabW, tabH));
        }

        int contentX = panelX + 16;
        int contentY = tabY + tabH + 10;
        int contentW = panelW - 32;
        int contentH = panelY + panelH - 10 - contentY;
        int scrollable = Math.max(0, tabContentHeight() - contentH);
        scrollPx = Math.max(0, Math.min(scrollable, scrollPx));
        context.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH);

        int contentYoff = contentY - scrollPx;
        switch (tab) {
            case TAB_MODULES -> renderModules(context, contentX, contentYoff, contentW, contentH, mouseX, mouseY, accent);
            case TAB_PREDICTION -> renderPrediction(context, contentX, contentYoff, contentW, mouseX, mouseY, accent);
            case TAB_PERF -> renderPerf(context, contentX, contentYoff, contentW, mouseX, mouseY, accent);
            default -> renderMisc(context, contentX, contentYoff, contentW, mouseX, mouseY, accent);
        }

        context.disableScissor();

        if (scrollable > 0) {
            UiKit.glowRect(context, contentX + contentW - 5, contentY, 5, contentH, 3, 0x33202A45, 1f);
            int trackH = 6;
            float frac = (float) scrollPx / scrollable;
            int thumbY = contentY + (int) (frac * (contentH - trackH));
            UiKit.glowRect(context, contentX + contentW - 4, thumbY, 3, trackH, 2, UiKit.alpha(accent, 200), 1f);
        }
    }

    private int tabContentHeight() {
        return switch (tab) {
            case TAB_MODULES -> ((MODULES.length + 2) / 3) * (64 + 6);
            case TAB_PREDICTION -> 9 * 46 - 4;
            case TAB_PERF -> 4 * 46 - 4;
            default -> 40 + 10 + 40 + 10 + 26 + 8 + 26 + 34 + 42;
        };
    }

    private void renderModules(DrawContext context, int x, int y, int w, int h, int mouseX, int mouseY, int accent) {
        ModConfig config = ConfigLoader.get();
        int cols = 3;
        int cardW = (w - (cols - 1) * 8) / cols;
        int cardH = 64;
        int gapY = 6;
        int rowCount = (MODULES.length + cols - 1) / cols;
        int totalH = rowCount * (cardH + gapY);

        int sy = y;
        for (int i = 0; i < MODULES.length; i++) {
            ModuleEntry entry = MODULES[i];
            int col = i % cols;
            int row = i / cols;
            int cx = x + col * (cardW + 8);
            int cy = sy + row * (cardH + gapY);
            if (cy + cardH < y || cy > y + h) {
                continue;
            }
            ModConfig.ModuleCfg cfg = moduleOf(entry.key());
            boolean on = cfg != null && cfg.enabled;
            boolean hovered = mouseX >= cx && mouseX <= cx + cardW && mouseY >= cy && mouseY <= cy + cardH;
            if (hovered) {
                UiKit.glowRect(context, cx - 2, cy - 2, cardW + 4, cardH + 4, 10, UiKit.alpha(entry.accent(), 30), 1f);
            }
            UiKit.roundedRect(context, cx, cy, cardW, cardH, 8, hovered ? UiKit.CARD_HOVER : UiKit.CARD);
            if (on) {
                context.fill(cx, cy, cx + 3, cy + cardH, entry.accent());
                context.fill(cx + 3, cy, cx + cardW, cy + 2, entry.accent());
            } else if (hovered) {
                context.fill(cx, cy, cx + cardW, cy + 2, 0x334A5874);
            }
            UiKit.pill(context, cx + cardW - 48, cy + 7, 36, 14, on, entry.accent());
            context.drawText(this.textRenderer, Text.literal(entry.label()), cx + 12, cy + 8, UiKit.TEXT, true);
            context.drawText(this.textRenderer, Text.literal(entry.desc()), cx + 12, cy + 24, UiKit.TEXT_DIM, true);
            context.drawText(this.textRenderer, Text.literal(on ? "\u25C9" : "\u25CB"), cx + cardW - 39, cy + 8, on ? UiKit.GREEN : UiKit.TEXT_DIM, true);
            context.drawText(this.textRenderer, Text.literal("LMB toggle \u00B7 RMB settings"), cx + 12, cy + 42, UiKit.TEXT_DIM, true);
            rects.add(new Rect("mod_" + entry.key(), cx, cy, cardW, cardH));
        }
    }

    private void renderPrediction(DrawContext context, int x, int y, int w, int mouseX, int mouseY, int accent) {
        ModConfig config = ConfigLoader.get();
        String[][] rows = {
                {"trackInstaHealth", "Insta Health", "counts instant health splash potions thrown"},
                {"trackEnderPearl", "Ender Pearls", "counts ender pearls thrown"},
                {"trackWindCharge", "Wind Charges", "counts wind charges thrown"},
                {"trackGoldenApple", "Golden Apples", "counts golden apples being eaten"},
                {"trackEnchantedGoldenApple", "Enchanted Golden Apples", "counts enchanted golden apples eaten"},
                {"trackCobweb", "Cobwebs", "counts cobwebs placed near tracked players"},
                {"trackTotem", "Totems", "counts totems popped"},
                {"trackXp", "XP Bottles", "counts bottles o' enchanting thrown"},
                {"trackArmorPrediction", "Armor Durability Prediction", "tracks incoming damage and estimates durability loss"}
        };
        int rowH = 46;
        for (int i = 0; i < rows.length; i++) {
            int ry = y + i * rowH;
            boolean on = toggleValue(config, rows[i][0]);
            boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= ry && mouseY <= ry + rowH;
            UiKit.roundedRect(context, x, ry, w, rowH - 4, 8, hovered ? UiKit.CARD_HOVER : UiKit.CARD);
            context.drawText(this.textRenderer, Text.literal(rows[i][1]), x + 12, ry + 6, UiKit.TEXT, true);
            context.drawText(this.textRenderer, Text.literal(rows[i][2]), x + 12, ry + 22, UiKit.TEXT_DIM, true);
            drawPill(context, x + w - 44, ry + 10, 34, 14, on, accent);
            rects.add(new Rect("use_" + rows[i][0], x, ry, w, rowH));
        }
    }

    private void renderMisc(DrawContext context, int x, int y, int w, int mouseX, int mouseY, int accent) {
        ModConfig config = ConfigLoader.get();
        drawRow(context, x, y, w, "Move HUD panes in world", "use_move", config.moveMode, accent, mouseX, mouseY);
        rects.add(new Rect("layout", x, y + 100, w, 26));
        boolean layoutHover = mouseX >= x && mouseX <= x + w && mouseY >= y + 100 && mouseY <= y + 126;
        if (layoutHover) {
            UiKit.glowRect(context, x - 2, y + 98, w + 4, 30, 10, UiKit.alpha(0xFFFF6B6B, 30), 1f);
        }
        UiKit.roundedRect(context, x, y + 100, w, 26, 8, layoutHover ? 0xFF4A2323 : 0xFF3A1A1A);
        context.drawText(this.textRenderer, Text.literal("Reset HUD layout"), x + 12, y + 107, 0xFFFF6B6B, true);
        rects.add(new Rect("stats", x, y + 134, w, 26));
        boolean statsHover = mouseX >= x && mouseX <= x + w && mouseY >= y + 134 && mouseY <= y + 160;
        if (statsHover) {
            UiKit.glowRect(context, x - 2, y + 132, w + 4, 30, 10, UiKit.alpha(0xFFFF6B6B, 30), 1f);
        }
        UiKit.roundedRect(context, x, y + 134, w, 26, 8, statsHover ? 0xFF4A2323 : 0xFF3A1A1A);
        context.drawText(this.textRenderer, Text.literal("Reset all stats & opponents"), x + 12, y + 141, 0xFFFF6B6B, true);

        int ky = y + 178;
        context.drawText(this.textRenderer, Text.literal("Keybinds"), x, ky, UiKit.TEXT_DIM, true);
        context.drawText(this.textRenderer, Text.literal("Open GUI: O \u00B7 Reset stats: F6 \u00B7 rebind in Controls \u2192 PVP Essentials Client"), x, ky + 14, UiKit.TEXT_DIM, true);
        context.drawText(this.textRenderer, Text.literal("Commands: /oppinfo <player>, /oppinv <player>"), x, ky + 28, UiKit.ACCENT, true);
    }

    private void drawRow(DrawContext context, int x, int y, int w, String label, String id, boolean on, int accent, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + 40;
        UiKit.roundedRect(context, x, y, w, 40, 8, hovered ? UiKit.CARD_HOVER : UiKit.CARD);
        context.drawText(this.textRenderer, Text.literal(label), x + 12, y + 12, UiKit.TEXT, true);
        drawPill(context, x + w - 44, y + 13, 34, 14, on, accent);
        rects.add(new Rect(id, x, y, w, 40));
    }

    private void drawPill(DrawContext context, int x, int y, int w, int h, boolean on, int accent) {
        UiKit.pill(context, x, y, w, h, on, accent);
    }

    private boolean toggleValue(ModConfig config, String key) {
        return switch (key) {
            case "trackInstaHealth" -> config.trackInstaHealth;
            case "trackEnderPearl" -> config.trackEnderPearl;
            case "trackWindCharge" -> config.trackWindCharge;
            case "trackGoldenApple" -> config.trackGoldenApple;
            case "trackEnchantedGoldenApple" -> config.trackEnchantedGoldenApple;
            case "trackCobweb" -> config.trackCobweb;
            case "trackTotem" -> config.trackTotem;
            case "trackXp" -> config.trackXp;
            case "trackArmorPrediction" -> config.trackArmorPrediction;
            case "noParticles" -> config.perf.noParticles;
            case "noWeather" -> config.perf.noWeather;
            case "noSky" -> config.perf.noSky;
            case "noClouds" -> config.perf.noClouds;
            default -> false;
        };
    }

    private void setToggleValue(ModConfig config, String key, boolean on) {
        switch (key) {
            case "trackInstaHealth" -> config.trackInstaHealth = on;
            case "trackEnderPearl" -> config.trackEnderPearl = on;
            case "trackWindCharge" -> config.trackWindCharge = on;
            case "trackGoldenApple" -> config.trackGoldenApple = on;
            case "trackEnchantedGoldenApple" -> config.trackEnchantedGoldenApple = on;
            case "trackCobweb" -> config.trackCobweb = on;
            case "trackTotem" -> config.trackTotem = on;
            case "trackXp" -> config.trackXp = on;
            case "trackArmorPrediction" -> config.trackArmorPrediction = on;
            case "noParticles" -> config.perf.noParticles = on;
            case "noWeather" -> config.perf.noWeather = on;
            case "noSky" -> config.perf.noSky = on;
            case "noClouds" -> config.perf.noClouds = on;
            default -> {
            }
        }
    }

    private void renderPerf(DrawContext context, int x, int y, int w, int mouseX, int mouseY, int accent) {
        ModConfig config = ConfigLoader.get();
        String[][] rows = {
                {"noParticles", "No Particles", "hides all particles — instant FPS boost"},
                {"noWeather", "No Weather", "skips rain, thunder and the weather overlay"},
                {"noSky", "No Sky", "skips sky, sun, moon and stars rendering"},
                {"noClouds", "No Clouds", "skips cloud rendering"}
        };
        int rowH = 46;
        for (int i = 0; i < rows.length; i++) {
            int ry = y + i * rowH;
            boolean on = toggleValue(config, rows[i][0]);
            boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= ry && mouseY <= ry + rowH;
            UiKit.roundedRect(context, x, ry, w, rowH - 4, 8, hovered ? UiKit.CARD_HOVER : UiKit.CARD);
            context.drawText(this.textRenderer, Text.literal(rows[i][1]), x + 12, ry + 6, UiKit.TEXT, true);
            context.drawText(this.textRenderer, Text.literal(rows[i][2]), x + 12, ry + 22, UiKit.TEXT_DIM, true);
            drawPill(context, x + w - 44, ry + 10, 34, 14, on, accent);
            rects.add(new Rect("use_" + rows[i][0], x, ry, w, rowH));
        }
        int ky = y + 4 * rowH + 6;
        context.drawText(this.textRenderer, Text.literal("These skip client-side rendering only — no server side effects. Perfect for low-end PCs."), x, ky, UiKit.TEXT_DIM, true);
    }

    @Override
    public boolean mouseReleased(Click click) {
        return super.mouseReleased(click);
    }

    private int scrollPx;

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int h = Math.min(this.height - 20, 520) - 94;
        int scrollable = Math.max(0, tabContentHeight() - h);
        scrollPx = (int) Math.max(0, Math.min(scrollable, scrollPx - verticalAmount * 24));
        return true;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubleClicked) {
        double mouseX = click.x();
        double mouseY = click.y();
        ModConfig config = ConfigLoader.get();

        for (Rect r : rects) {
            if (mouseX < r.x || mouseX > r.x + r.w || mouseY < r.y || mouseY > r.y + r.h) {
                continue;
            }
            String id = r.id;
            if (id.startsWith("tab_")) {
                tab = id;
                scrollPx = 0;
                return true;
            }
            if (id.startsWith("mod_")) {
                String key = id.substring(4);
                if (click.button() == 1) {
                    this.client.setScreen(new ModuleSettingsScreen(key));
                } else {
                    ModConfig.ModuleCfg cfg = moduleOf(key);
                    if (cfg != null) {
                        cfg.enabled = !cfg.enabled;
                        ConfigLoader.save();
                    }
                }
                return true;
            }
            if (id.startsWith("use_")) {
                String key = id.substring(4);
                if (key.startsWith("track") || key.startsWith("no")) {
                    setToggleValue(config, key, !toggleValue(config, key));
                } else {
                    switch (key) {
                        case "move" -> config.moveMode = !config.moveMode;
                        default -> {
                        }
                    }
                }
                ConfigLoader.save();
                return true;
            }
            if (id.equals("layout")) {
                resetLayout();
                return true;
            }
            if (id.equals("stats")) {
                config.stats = new ModConfig.Stats();
                synchronized (config.opponents) {
                    config.opponents.clear();
                }
                ConfigLoader.save();
                return true;
            }
        }
        return super.mouseClicked(click, doubleClicked);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

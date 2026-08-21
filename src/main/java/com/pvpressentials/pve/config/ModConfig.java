package com.pvpressentials.pve.config;

import java.util.HashMap;
import java.util.Map;

public class ModConfig {
    public boolean moveMode = false;

    public Modules modules = new Modules();
    public Stats stats = new Stats();
    public Map<String, OppData> opponents = new HashMap<>();

    public boolean trackInstaHealth = true;
    public boolean trackEnderPearl = true;
    public boolean trackWindCharge = true;
    public boolean trackGoldenApple = true;
    public boolean trackEnchantedGoldenApple = true;
    public boolean trackCobweb = true;
    public boolean trackTotem = true;
    public boolean trackXp = true;
    public boolean trackArmorPrediction = true;

    public Perf perf = new Perf();

    public static class Perf {
        public boolean noParticles = false;
        public boolean noWeather = false;
        public boolean noSky = false;
        public boolean noClouds = false;
    }

    public static class Modules {
        public ModuleCfg jumpReset = new ModuleCfg(true, 6, 10);
        public ModuleCfg reach = new ModuleCfg(true, 6, 34);
        public ModuleCfg coords = new ModuleCfg(true, 6, 58);
        public ModuleCfg fps = new ModuleCfg(true, 6, 82);
        public ModuleCfg cps = new ModuleCfg(true, 6, 106);
        public ModuleCfg angle = new ModuleCfg(true, 6, 130);
        public ModuleCfg hitAccuracy = new ModuleCfg(true, 6, 154);
        public ModuleCfg threeBlock = new ModuleCfg(true, 6, 178);
        public ModuleCfg stunAccuracy = new ModuleCfg(true, 6, 202);
        public ModuleCfg macePrediction = new ModuleCfg(false, 6, 226);
        public ModuleCfg hitColor = new ModuleCfg(true, 6, 250);
        public ModuleCfg fullbright = new ModuleCfg(false, 6, 274);
        public ModuleCfg oppInfo = new ModuleCfg(true, 6, 298);
        public ModuleCfg ping = new ModuleCfg(true, 6, 322);
    }

    public static class ModuleCfg {
        public boolean enabled;
        public float x;
        public float y;
        public boolean showAccuracy = true;
        public boolean showBox = true;
        public boolean showSkin = true;
        public float textScale = 1.0f;
        public int textColor = 0xFFFFFFFF;
        public int boxColor = 0x00000000;
        public int boxAlpha = 160;
        public int glowColor = 0xFFFF2020;
        public int glowThickness = 2;
        public boolean showWebs = true;
        public boolean showPearls = true;
        public boolean showGaps = true;
        public boolean showEGaps = true;
        public boolean showTotems = true;
        public boolean showInstaHeal = true;
        public boolean showTaken = true;

        public ModuleCfg() {
        }

        public ModuleCfg(boolean enabled, float x, float y) {
            this.enabled = enabled;
            this.x = x;
            this.y = y;
        }
    }

    public static class Stats {
        public int jumpTotal;
        public int jumpPerfect;
        public int jumpEarly;
        public int jumpLate;
        public int jumpMiss;
public int hits;

        public int misses;

        public int hitsTaken;

        public int threePerfect;
        public int threeNear;
        public int threeNon;

        public int shieldDisables;
        public int shieldStuns;

        public int cobwebs;

        public int maceSlamTotal;
        public float maceSlamBestFall;
    }
}

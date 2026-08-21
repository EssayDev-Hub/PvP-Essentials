package com.pvpressentials.pve.config;

import java.util.ArrayList;
import java.util.List;

public class OppData {
    public String name = "";
    public int hitsLanded;
    public int hitsTaken;
    public int misses;
    public double reachSum;
    public int reachCount;
    public double bestReach;
    public int jumpResetsTotal;
    public int jumpResetsPerfect;
    public int jumpResetsEarly;
    public int jumpResetsLate;
    public int jumpResetsMiss;
    public int kills;
    public int deaths;
    public int swings;
    public int threeBlockHits;
    public int lastJumpResult = -1;
    public int lastJumpTicks;

    public int shieldDisables;
    public int shieldStuns;

    public int instaHealth;
    public int enderPearls;
    public int windCharges;
    public int goldenApples;
    public int enchantedGoldenApples;
    public int cobwebs;
    public int totems;
    public int xpBottles;

    public int predHelmet;
    public int predChest;
    public int predLegs;
    public int predBoots;
    public int predHp;

    public int helmDura = -1;
    public int helmMax = -1;
    public int chestDura = -1;
    public int chestMax = -1;
    public int legsDura = -1;
    public int legsMax = -1;
    public int bootsDura = -1;
    public int bootsMax = -1;
    public boolean predictionMode;
    public int armorPoints;

    public List<FightEvent> fights = new ArrayList<>();
    public List<KillEvent> killLog = new ArrayList<>();

    public static class FightEvent {
        public long timeMs;
        public String attacker = "";
        public String victim = "";
        public String cause = "";
        public String tool = "";
    }

    public static class KillEvent {
        public long timeMs;
        public String killer = "";
        public String victim = "";
        public String cause = "";
        public String tool = "";
    }

    public double getJumpAccuracy() {
        if (jumpResetsTotal <= 0) {
            return 0.0;
        }
        return 100.0 * jumpResetsPerfect / jumpResetsTotal;
    }

    public double getHitAccuracy() {
        if (swings <= 0) {
            return 0.0;
        }
        return 100.0 * hitsLanded / swings;
    }

    public double getStunAccuracy() {
        if (shieldDisables <= 0) {
            return 0.0;
        }
        return 100.0 * shieldStuns / shieldDisables;
    }

    public double getAvgReach() {
        if (reachCount <= 0) {
            return 0.0;
        }
        return reachSum / reachCount;
    }

    public int getPredictedDurabilityTotal() {
        return predHelmet + predChest + predLegs + predBoots;
    }

    public boolean hasObservedArmor() {
        return helmMax > 0 || chestMax > 0 || legsMax > 0 || bootsMax > 0;
    }
}

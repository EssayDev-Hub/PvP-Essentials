package com.pvpressentials.pve.tracker;

import com.pvpressentials.pve.config.ConfigLoader;
import com.pvpressentials.pve.config.ModConfig;
import com.pvpressentials.pve.config.OppData;
import com.pvpressentials.pve.mixin.PingMeasurerAccessor;
import com.pvpressentials.pve.mixin.SimpleOptionAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.player.PlayerEntity;import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.entity.projectile.thrown.ExperienceBottleEntity;
import net.minecraft.entity.projectile.thrown.SplashPotionEntity;
import net.minecraft.entity.projectile.WindChargeEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MaceItem;
import net.minecraft.item.ShieldItem;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ChunkDeltaUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class OppTracker {
    public static final int R_NONE = -1;
    public static final int R_PERFECT = 0;
    public static final int R_EARLY = 1;
    public static final int R_LATE = 2;
    public static final int R_MISS = 3;

    public static final int JUMP_WINDOW = 16;
    public static final int JUMP_ATTEMPT_WINDOW = 20;
    public static final int JR_LATE_WINDOW = 8;
    public static final int HIT_CONFIRM_WINDOW = 10;
    public static final double JR_RISE_SPEED = 0.35;
    public static final long STUN_BREAK_WINDOW = 6;

    public static int lastJumpResult = R_NONE;
    public static int lastJumpTicks;
    public static float lastReach;
    public static String lastReachTarget = "";
    public static String currentOpponent = "";
    public static int currentPing = -1;
    private static int pingProbeTick;
    public static float lastSlamFall;
    public static float lastSlamHearts;
    public static int lastSlamDurability;

    private static final ArrayDeque<Long> leftClicks = new ArrayDeque<>();

    private static final ArrayDeque<Long> rightClicks = new ArrayDeque<>();

    private static final float[] cpsHistory = new float[10];
    private static int cpsSampleTicks;
    private static boolean prevLeftDown;
    private static boolean prevRightDown;
    private static boolean leftEdge;

    private static long ownDamageTick = Long.MIN_VALUE;
    private static boolean wasJumpKeyDown;
    private static long pendingAttackTick = Long.MIN_VALUE;
    private static float pendingReach;
    private static String pendingReachTarget = "";
    private static int lastHitTargetId = -1;

    private static boolean swingConsumed;

    private static long lastJumpResultTime = Long.MIN_VALUE;

    private static final Map<Integer, Long> lastDamageTickById = new HashMap<>();
    private static final Map<Integer, Long> stunBreakTickById = new HashMap<>();
    private static final Map<Integer, Boolean> deadFlag = new HashMap<>();
    private static final Map<Integer, DamageEvent> recentDamage = new HashMap<>();
    private static final Map<Integer, Integer> lastVictimIdById = new HashMap<>();
    private static final Map<Integer, Long> pendingOppMissTick = new HashMap<>();

    private static final Map<Integer, Long> lastSwingTick = new HashMap<>();
    private static final Map<Integer, Long> prevSwingTick = new HashMap<>();
    private static final Map<Integer, Long> lastAxeHitTick = new HashMap<>();
    private static long ownLastSwingTick = Long.MIN_VALUE;
    private static long ownPrevSwingTick = Long.MIN_VALUE;

    private static final Map<Integer, Long> lastTotemTick = new HashMap<>();
    private static final Map<BlockPos, Long> webPlacementTick = new HashMap<>();

    private static ItemStack lastSelfActiveItem = ItemStack.EMPTY;

    private static final Map<Integer, Long> lastEatTickById = new HashMap<>();
    private static final Map<Integer, net.minecraft.item.Item> lastEatItemById = new HashMap<>();

    private static final Map<Integer, CalibHit> pendingCalib = new HashMap<>();
    private static final Map<String, CalibState> calibAccum = new HashMap<>();

    private static final class CalibHit {
        int hits;
        float raw;
        float healthAtHit;
        long tick;
    }

    private static final class CalibState {
        int hits;
        float raw;
        float actual;
    }

    private static int hitGlowTargetId = -1;
    private static long hitGlowExpiry = Long.MIN_VALUE;
    private static long currentWorldTick;

    public static boolean hasHitGlow(Entity entity) {
        return ConfigLoader.get().modules.hitColor.enabled
                && entity.getId() == hitGlowTargetId
                && currentWorldTick <= hitGlowExpiry;
    }

    public static int getHitGlowColor() {
        return 0xFF000000 | (ConfigLoader.get().modules.hitColor.glowColor & 0xFFFFFF);
    }

    private static void triggerHitGlow(Entity entity, long t) {
        if (!(entity instanceof PlayerEntity)) {
            return;
        }
        hitGlowTargetId = entity.getId();
        hitGlowExpiry = t + 10;
    }

    private static final Set<Integer> seenUsageEntities = new HashSet<>();

    private static int enchantLevel(ItemStack stack, net.minecraft.registry.RegistryKey<Enchantment> key) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return 0;
        }
        net.minecraft.registry.entry.RegistryEntry.Reference<Enchantment> entry =
                client.world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getEntry(key.getValue()).orElse(null);
        if (entry == null) {
            return 0;
        }
        return net.minecraft.enchantment.EnchantmentHelper.getLevel(entry, stack);
    }

    private static boolean fullbrightApplied;
    private static double savedGamma;
    private static boolean dirty;
    private static long lastSaveTick;

    private OppTracker() {
    }

    public static void tick(MinecraftClient client) {
        World world = client.world;
        if (world == null || client.player == null) {
            clearSession();
            return;
        }
        long t = world.getTime();
        currentWorldTick = t;
        ModConfig config = ConfigLoader.get();

        if (config.modules.ping.enabled) {
            pingProbeTick++;
            if (pingProbeTick >= 5) {
                pingProbeTick = 0;
                sendPingProbe(client);
            }
            int tabPing = refreshPing(client);
            if (tabPing >= 0) {
                currentPing = tabPing;
            }
        }

        long handle = client.getWindow() == null ? 0L : client.getWindow().getHandle();
        trackClicks(handle);
        applyFullbright(client);

        PlayerEntity me = client.player;

        if (me.isUsingItem()) {
            ItemStack activeWhileUsing = me.getActiveItem();
            if (activeWhileUsing != null && !activeWhileUsing.isEmpty()) {
                lastSelfActiveItem = activeWhileUsing.copy();
            }
        }

        Long myBreak = stunBreakTickById.get(me.getId());
        if (myBreak != null && config.modules.stunAccuracy.enabled) {
            if (t - myBreak > STUN_BREAK_WINDOW) {
                stunBreakTickById.remove(me.getId());
            } else if (ownDamageTick != Long.MIN_VALUE && ownDamageTick > myBreak && me.getVelocity().y > JR_RISE_SPEED) {
                ModConfig.Stats s = ConfigLoader.get().stats;
                s.shieldStuns++;
                stunBreakTickById.remove(me.getId());
                markDirty();
            }
        }

        boolean jumpKey = client.options.jumpKey.isPressed();
        if (config.modules.jumpReset.enabled && jumpKey && !wasJumpKeyDown && ownDamageTick != Long.MIN_VALUE) {
            long dt = t - ownDamageTick;
            if (dt >= -2 && dt <= JUMP_ATTEMPT_WINDOW) {
                classifyJumpReset(ownDamageTick, t, true, null);
            }
            ownDamageTick = Long.MIN_VALUE;
        }
        wasJumpKeyDown = jumpKey;

        if (pendingAttackTick != Long.MIN_VALUE && t - pendingAttackTick > HIT_CONFIRM_WINDOW) {
            if (config.modules.hitAccuracy.enabled && withinThreeOfLastTarget(client)) {
                ModConfig.Stats s = ConfigLoader.get().stats;
                s.misses++;
                markDirty();
            }
            pendingAttackTick = Long.MIN_VALUE;
            pendingReach = 0;
            pendingReachTarget = "";
        }

        detectAirSwing(client, me, t);

        processCalibration(client, world, t);

        Set<Integer> present = new HashSet<>();
        boolean trackUsage = config.modules.oppInfo.enabled;
        for (Entity entity : client.world.getEntities()) {
            int id = entity.getId();
            present.add(id);
            if (trackUsage && !seenUsageEntities.contains(id)) {
                seenUsageEntities.add(id);
                if (entity instanceof ProjectileEntity projectile && projectile.getOwner() instanceof PlayerEntity owner) {
                    OppData data = getOpponent(owner.getName().getString());
                    if (entity instanceof SplashPotionEntity) {
                        if (config.trackInstaHealth && config.modules.oppInfo.showInstaHeal && isInstantHealth(entity)) {
                            data.instaHealth++;
                            markDirty();
                        }
                    } else if (entity instanceof EnderPearlEntity) {
                        if (config.trackEnderPearl && config.modules.oppInfo.showPearls) {
                            data.enderPearls++;
                            markDirty();
                        }
                    } else if (entity instanceof ExperienceBottleEntity) {
                        if (config.trackXp) {
                            data.xpBottles++;
                            markDirty();
                        }
                    } else if (entity instanceof WindChargeEntity) {
                        if (config.trackWindCharge) {
                            data.windCharges++;
                            markDirty();
                        }
                    }
                }
            }
            if (!(entity instanceof LivingEntity le)) {
                continue;
            }

            if (entity instanceof PlayerEntity p) {
                Long brk = stunBreakTickById.get(id);
                if (brk != null && p != client.player && config.modules.stunAccuracy.enabled) {
                    if (t - brk > STUN_BREAK_WINDOW) {
                        stunBreakTickById.remove(id);
                    } else {
                        long dmgTick = lastDamageTickById.getOrDefault(id, Long.MIN_VALUE);
                        if (dmgTick != Long.MIN_VALUE && dmgTick > brk && le.getVelocity().y > JR_RISE_SPEED) {
                            OppData data = getOpponent(p.getName().getString());
                            data.shieldStuns++;
                            stunBreakTickById.remove(id);
                            markDirty();
                        }
                    }
                }
                boolean rising = !le.isOnGround() && le.getVelocity().y > JR_RISE_SPEED;
                if (config.modules.jumpReset.enabled && rising && p != client.player) {
                    Long dtick = lastDamageTickById.get(id);
                    if (dtick != null && dtick != Long.MIN_VALUE) {
                        long dt = t - dtick;
                        if (dt <= JR_LATE_WINDOW) {
                            classifyJumpReset(dtick, t, false, getOpponent(p.getName().getString()));
                        } else {
                            OppData data = getOpponent(p.getName().getString());
                            data.jumpResetsTotal++;
                            data.jumpResetsMiss++;
                        }
                        lastDamageTickById.remove(id);
                        markDirty();
                    }
                }
            }

            boolean dead = le.isDead();
            boolean prevDead = deadFlag.getOrDefault(id, false);
            if (dead && !prevDead) {
                onEntityDeath(entity, le);
            }
            deadFlag.put(id, dead);

            if (le.isUsingItem() && le.getItemUseTimeLeft() == 1) {
                checkEatCompletion(le, le.getActiveItem());
            }
        }

        for (int id : new HashSet<>(lastDamageTickById.keySet())) {
            if (!present.contains(id)) {
                lastDamageTickById.remove(id);
            } else if (config.modules.jumpReset.enabled && t - lastDamageTickById.get(id) > JR_LATE_WINDOW) {
                lastDamageTickById.remove(id);
                Entity victim = world.getEntityById(id);
                if (victim instanceof PlayerEntity pp) {
                    OppData data = getOpponent(pp.getName().getString());
                    data.jumpResetsTotal++;
                    data.jumpResetsMiss++;
                    markDirty();
                }
            }
        }
        for (int id : new HashSet<>(pendingOppMissTick.keySet())) {
            if (config.modules.hitAccuracy.enabled && t - pendingOppMissTick.get(id) > HIT_CONFIRM_WINDOW) {
                pendingOppMissTick.remove(id);
                Entity swinger = world.getEntityById(id);
                if (swinger instanceof PlayerEntity pp) {
                    OppData data = getOpponent(pp.getName().getString());
                    data.misses++;
                    markDirty();
                }
            } else if (!config.modules.hitAccuracy.enabled) {
                pendingOppMissTick.remove(id);
            }
        }
        deadFlag.keySet().retainAll(present);
        stunBreakTickById.keySet().retainAll(present);
        recentDamage.keySet().retainAll(present);
        lastSwingTick.keySet().retainAll(present);
        prevSwingTick.keySet().retainAll(present);
        lastAxeHitTick.keySet().retainAll(present);
        lastVictimIdById.keySet().retainAll(present);
        pendingOppMissTick.keySet().retainAll(present);
        lastTotemTick.keySet().retainAll(present);
        seenUsageEntities.retainAll(present);
        lastEatTickById.keySet().retainAll(present);
        lastEatItemById.keySet().retainAll(present);
        if (!webPlacementTick.isEmpty()) {
            webPlacementTick.entrySet().removeIf(e -> t - e.getValue() > 2);
        }

        if (t - lastJumpResultTime > 80) {
            lastJumpResult = R_NONE;
        }

        if (dirty && (t - lastSaveTick >= 40 || !swingConsumed)) {
            ConfigLoader.save();
            dirty = false;
            lastSaveTick = t;
        }
    }

    private static void markDirty() {
        dirty = true;
    }

    private static void clearSession() {
        leftClicks.clear();
        rightClicks.clear();
        prevLeftDown = false;
        prevRightDown = false;
        ownDamageTick = Long.MIN_VALUE;
        wasJumpKeyDown = false;
        pendingAttackTick = Long.MIN_VALUE;
        lastHitTargetId = -1;
        swingConsumed = false;
        lastDamageTickById.clear();
        stunBreakTickById.clear();
        currentOpponent = "";
        deadFlag.clear();
        lastVictimIdById.clear();
        pendingOppMissTick.clear();
        lastSwingTick.clear();
        prevSwingTick.clear();
        lastAxeHitTick.clear();
        ownLastSwingTick = Long.MIN_VALUE;
        ownPrevSwingTick = Long.MIN_VALUE;
        lastTotemTick.clear();
        webPlacementTick.clear();
        seenUsageEntities.clear();
        lastSelfActiveItem = ItemStack.EMPTY;
        lastEatTickById.clear();
        lastEatItemById.clear();
        pendingCalib.clear();
        calibAccum.clear();
        hitGlowTargetId = -1;
        hitGlowExpiry = Long.MIN_VALUE;
        lastJumpResult = R_NONE;
        if (fullbrightApplied) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.world != null) {
                client.options.getGamma().setValue(savedGamma);
            }
            fullbrightApplied = false;
        }
    }

    private static void trackClicks(long handle) {
        if (handle == 0L) {
            prevLeftDown = false;
            prevRightDown = false;
            return;
        }
        boolean left = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        leftEdge = left && !prevLeftDown;
        prevLeftDown = left;
        prevRightDown = right;
        long cutoff = System.currentTimeMillis() - 1000;
        while (!leftClicks.isEmpty() && leftClicks.peekFirst() < cutoff) {
            leftClicks.removeFirst();
        }
        while (!rightClicks.isEmpty() && rightClicks.peekFirst() < cutoff) {
            rightClicks.removeFirst();
        }
        if (++cpsSampleTicks >= 10) {
            cpsSampleTicks = 0;
            System.arraycopy(cpsHistory, 1, cpsHistory, 0, cpsHistory.length - 1);
            cpsHistory[cpsHistory.length - 1] = (float) getCps();
        }
    }

    public static void onMouseButton(int button, int action) {
        if (action != GLFW.GLFW_PRESS) {
            return;
        }
        long now = System.currentTimeMillis();
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            leftClicks.addLast(now);
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            rightClicks.addLast(now);
        }
    }

    private static void applyFullbright(MinecraftClient client) {
        ModConfig config = ConfigLoader.get();
        if (config.modules.fullbright.enabled) {
            if (!fullbrightApplied) {
                savedGamma = client.options.getGamma().getValue();
                fullbrightApplied = true;
            }
            ((SimpleOptionAccessor) (Object) client.options.getGamma()).pve_setValueDirect(15.0);
        } else if (fullbrightApplied) {
            client.options.getGamma().setValue(savedGamma);
            fullbrightApplied = false;
        }
    }

    public static double getCps() {
        return leftClicks.size() + rightClicks.size();
    }

    public static float[] getCpsHistory() {
        return cpsHistory.clone();
    }

    private static void processCalibration(MinecraftClient client, World world, long t) {
        if (pendingCalib.isEmpty()) {
            return;
        }
        java.util.Iterator<Map.Entry<Integer, CalibHit>> it = pendingCalib.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, CalibHit> entry = it.next();
            CalibHit hit = entry.getValue();
            if (t - hit.tick > 60) {
                it.remove();
                continue;
            }
            Entity ent = world.getEntityById(entry.getKey());
            if (!(ent instanceof LivingEntity le) || !le.isAlive()) {
                continue;
            }
            float hp = le.getHealth();
            if (hp < hit.healthAtHit - 0.001f) {
                float actual = hit.healthAtHit - hp;
                OppData data = getOpponent(le.getName().getString());
                if (data != null && !data.predictionMode && !data.hasObservedArmor()) {
                    CalibState cs = calibAccum.computeIfAbsent(le.getName().getString(), k -> new CalibState());
                    cs.hits += hit.hits;
                    cs.raw += hit.raw;
                    cs.actual += actual;
                    if (cs.hits >= 2) {
                        data.armorPoints = estimateArmorPoints(cs.raw, cs.actual);
                        data.predictionMode = true;
                        calibAccum.remove(le.getName().getString());
                    }
                    markDirty();
                }
                it.remove();
            }
        }
    }

    private static void registerCalibration(PlayerEntity victim, float raw) {
        if (!ConfigLoader.get().trackArmorPrediction) {
            return;
        }
        OppData data = getOpponent(victim.getName().getString());
        if (data == null || data.predictionMode || data.hasObservedArmor()) {
            return;
        }
        CalibHit hit = pendingCalib.get(victim.getId());
        if (hit != null) {
            hit.hits++;
            hit.raw += raw;
            hit.tick = currentWorldTick;
        } else {
            CalibHit nh = new CalibHit();
            nh.hits = 1;
            nh.raw = raw;
            nh.healthAtHit = victim.getHealth();
            nh.tick = currentWorldTick;
            pendingCalib.put(victim.getId(), nh);
        }
    }

    private static int estimateArmorPoints(float rawTotal, float actualTotal) {
        if (rawTotal <= 0) {
            return 0;
        }
        float best = 0f;
        float bestErr = Float.MAX_VALUE;
        for (float a = 0f; a <= 20.0001f; a += 0.1f) {
            float predicted = Math.max(0f, rawTotal * armorFactor(rawTotal, a));
            float err = Math.abs(predicted - actualTotal);
            if (err < bestErr) {
                bestErr = err;
                best = a;
            }
        }
        return Math.round(best * 2f) / 2;
    }

    private static float armorFactor(float damage, float armorPoints) {
        float f = 2.0f + armorPoints / 16.0f;
        float g = Math.max(armorPoints * 0.2f, Math.min(20.0f, armorPoints - damage / f));
        float eff = Math.max(0f, Math.min(1f, g / 25f));
        return 1.0f - eff;
    }

    public static void onEquipmentUpdate(EntityEquipmentUpdateS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return;
        }
        Entity entity = client.world.getEntityById(packet.getEntityId());
        if (!(entity instanceof PlayerEntity p) || p == client.player) {
            return;
        }
        OppData data = getOpponent(p.getName().getString());
        if (data == null) {
            return;
        }
        boolean changed = false;
        for (com.mojang.datafixers.util.Pair<EquipmentSlot, ItemStack> pair : packet.getEquipmentList()) {
            changed |= applyArmorSlot(data, pair.getFirst(), pair.getSecond());
        }
        if (changed) {
            data.predictionMode = false;
            pendingCalib.remove(entity.getId());
            markDirty();
        }
    }

    private static boolean applyArmorSlot(OppData data, EquipmentSlot slot, ItemStack stack) {
        int max = stack.isEmpty() ? -1 : stack.getMaxDamage();
        int dur = stack.isEmpty() ? -1 : stack.getMaxDamage() - stack.getDamage();
        switch (slot) {
            case HEAD -> {
                data.helmMax = max;
                data.helmDura = dur;
            }
            case CHEST -> {
                data.chestMax = max;
                data.chestDura = dur;
            }
            case LEGS -> {
                data.legsMax = max;
                data.legsDura = dur;
            }
            case FEET -> {
                data.bootsMax = max;
                data.bootsDura = dur;
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static int refreshPing(MinecraftClient client) {
        if (client.getNetworkHandler() == null || client.player == null) {
            return -1;
        }
        var entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
        return entry == null ? -1 : entry.getLatency();
    }

    public static void onPingMeasured(long startTime) {
        long now = System.currentTimeMillis();
        long rtt = now - startTime;
        if (rtt >= 0 && rtt < 10000) {
            currentPing = (int) rtt;
        }
    }

    private static void sendPingProbe(MinecraftClient client) {
        ClientPlayNetworkHandler handler = client.getNetworkHandler();
        if (handler == null || handler.getConnection() == null || !handler.getConnection().isOpen()) {
            return;
        }
        ((PingMeasurerAccessor) handler).getPingMeasurer().ping();
    }

    private static void recordOwnSwing(long t) {
        ownPrevSwingTick = ownLastSwingTick;
        ownLastSwingTick = t;
    }

    private static void trackShieldStun(long t, PlayerEntity victim, PlayerEntity attacker, DamageEvent event) {
        if (!ConfigLoader.get().modules.stunAccuracy.enabled) {
            return;
        }
        if (!(attacker.getMainHandStack().getItem() instanceof AxeItem)) {
            return;
        }
        ItemStack shieldStack = victim.getOffHandStack();
        if (!(shieldStack.getItem() instanceof ShieldItem)
                && !(victim.getMainHandStack().getItem() instanceof ShieldItem)) {
            return;
        }
        int victimId = victim.getId();
        long lastHit = lastAxeHitTick.getOrDefault(victimId, Long.MIN_VALUE);
        boolean freshHit = lastHit == Long.MIN_VALUE || t - lastHit > 1;
        if (freshHit) {
            if (victim == MinecraftClient.getInstance().player) {
                ModConfig.Stats s = ConfigLoader.get().stats;
                s.shieldDisables++;
            } else {
                OppData data = getOpponent(victim.getName().getString());
                data.shieldDisables++;
            }
            stunBreakTickById.put(victimId, t);
        }
        lastAxeHitTick.put(victimId, t);
        markDirty();
    }

    public static void onAnimation(EntityAnimationS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || packet.getAnimationId() != EntityAnimationS2CPacket.SWING_MAIN_HAND) {
            return;
        }
        Entity entity = client.world.getEntityById(packet.getEntityId());
        if (entity instanceof PlayerEntity p && p != client.player
                && ConfigLoader.get().modules.hitAccuracy.enabled) {
            OppData data = getOpponent(p.getName().getString());
            data.swings++;
            long t = client.world.getTime();
            prevSwingTick.put(entity.getId(), lastSwingTick.getOrDefault(entity.getId(), Long.MIN_VALUE));
            lastSwingTick.put(entity.getId(), t);
            markDirty();

            Integer victimId = lastVictimIdById.get(entity.getId());
            if (victimId != null) {
                Entity victim = client.world.getEntityById(victimId);
                if (victim != null && victim.isAlive() && p.squaredDistanceTo(victim) <= 9.0) {
                    pendingOppMissTick.put(entity.getId(), t);
                }
            }
        }
    }

    public static void onDamagePacket(EntityDamageS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) {
            return;
        }
        World world = client.world;
        Entity entity = world.getEntityById(packet.entityId());
        if (entity == null) {
            return;
        }

        String cause = packet.sourceType().getKey().isPresent()
                ? packet.sourceType().getKey().get().getValue().getPath()
                : "generic";

        Entity direct = world.getEntityById(packet.sourceDirectId());
        DamageEvent event = new DamageEvent();
        event.cause = cause;
        event.timeMs = System.currentTimeMillis();
        if (entity instanceof PlayerEntity victimP) {
            event.victimName = victimP.getName().getString();
        } else {
            event.victimName = entity.getType().getName().getString();
        }
        if (direct != null) {
            if (direct instanceof PlayerEntity p) {
                event.attackerName = p.getName().getString();
                event.attackerIsPlayer = true;
            } else if (direct instanceof LivingEntity le) {
                event.attackerName = le.getType().getName().getString();
            }
            if (direct instanceof LivingEntity leAttacker) {
                event.attackerTool = shortenTool(leAttacker.getMainHandStack().getName().getString());
            }
        }
        recentDamage.put(entity.getId(), event);

        long t = world.getTime();
        boolean meIsAttacker = direct == client.player;

        if (meIsAttacker && entity != client.player && pendingAttackTick != Long.MIN_VALUE
                && t - pendingAttackTick <= HIT_CONFIRM_WINDOW) {
            if (ConfigLoader.get().modules.hitAccuracy.enabled) {
                ModConfig.Stats s = ConfigLoader.get().stats;
                s.hits++;
            }
            if (ConfigLoader.get().modules.threeBlock.enabled) {
                ModConfig.Stats s = ConfigLoader.get().stats;
                if (pendingReach >= 3.0f) {
                    s.threePerfect++;
                } else if (pendingReach >= 2.9f) {
                    s.threeNear++;
                } else {
                    s.threeNon++;
                }
            }
            if (ConfigLoader.get().modules.reach.enabled) {
                lastReach = pendingReach;
                lastReachTarget = pendingReachTarget;
            }
            lastHitTargetId = entity.getId();
            if (entity instanceof PlayerEntity hitP && ConfigLoader.get().modules.oppInfo.enabled) {
                currentOpponent = hitP.getName().getString();
            }
            pendingReach = 0;
            pendingReachTarget = "";
            pendingAttackTick = Long.MIN_VALUE;
            if (ConfigLoader.get().modules.hitColor.enabled) {
                triggerHitGlow(entity, t);
            }
            markDirty();
        }

        if (direct instanceof PlayerEntity attackerP && ConfigLoader.get().modules.hitAccuracy.enabled) {
            lastVictimIdById.put(attackerP.getId(), entity.getId());
            pendingOppMissTick.remove(attackerP.getId());
        }

        if (entity instanceof PlayerEntity victimP) {
            if (victimP == client.player) {
                ownDamageTick = t;
            } else if (ConfigLoader.get().modules.jumpReset.enabled) {
                lastDamageTickById.put(entity.getId(), t);
            }
        }

        if (entity == client.player && direct instanceof PlayerEntity attackerP) {
            ModConfig config = ConfigLoader.get();
            if (config.modules.oppInfo.enabled) {
                currentOpponent = attackerP.getName().getString();
                if (config.modules.oppInfo.showTaken) {
                    ConfigLoader.get().stats.hitsTaken++;
                }
            }
            boolean wantAttacker = config.modules.hitAccuracy.enabled
                    || config.modules.reach.enabled || config.modules.threeBlock.enabled;
            OppData attacker = wantAttacker ? getOpponent(attackerP.getName().getString()) : null;
            if (attacker != null) {
                double reach = Math.hypot(attackerP.getEyePos().x - client.player.getEyePos().x,
                        attackerP.getEyePos().z - client.player.getEyePos().z);
                reach = Math.max(0, Math.min(3.3, reach));
                if (config.modules.hitAccuracy.enabled) {
                    attacker.hitsLanded++;
                }
                if (config.modules.reach.enabled) {
                    attacker.reachSum += reach;
                    attacker.reachCount++;
                    if (reach > attacker.bestReach) {
                        attacker.bestReach = reach;
                    }
                }
                if (config.modules.threeBlock.enabled && reach >= 2.9) {
                    attacker.threeBlockHits++;
                }
            }
            trackShieldStun(t, client.player, attackerP, event);
            markDirty();
            return;
        }

        if (entity instanceof PlayerEntity victimP && direct instanceof PlayerEntity attackerP) {
            ModConfig config = ConfigLoader.get();
            if (config.modules.oppInfo.enabled) {
                OppData victim = getOpponent(victimP.getName().getString());
                if (config.modules.oppInfo.showTaken) {
                    victim.hitsTaken++;
                }
                addFight(victim, event, attackerP);
            }
            boolean wantAttacker = config.modules.hitAccuracy.enabled
                    || config.modules.reach.enabled || config.modules.threeBlock.enabled;
            OppData attacker = wantAttacker ? getOpponent(attackerP.getName().getString()) : null;
            if (attacker != null) {
                double reach = Math.hypot(attackerP.getEyePos().x - victimP.getEyePos().x,
                        attackerP.getEyePos().z - victimP.getEyePos().z);
                reach = Math.max(0, Math.min(3.3, reach));
                if (config.modules.hitAccuracy.enabled) {
                    attacker.hitsLanded++;
                }
                if (config.modules.reach.enabled) {
                    attacker.reachSum += reach;
                    attacker.reachCount++;
                    if (reach > attacker.bestReach) {
                        attacker.bestReach = reach;
                    }
                }
                if (config.modules.threeBlock.enabled && reach >= 2.9) {
                    attacker.threeBlockHits++;
                }
            }

            trackShieldStun(t, victimP, attackerP, event);

            if (ConfigLoader.get().trackArmorPrediction && config.modules.oppInfo.enabled) {
                predictArmorDamage(victimP, attackerP, event);
            }
            markDirty();
        }
    }

    private static void addFight(OppData victim, DamageEvent event, PlayerEntity attackerP) {
        OppData.FightEvent fight = new OppData.FightEvent();
        fight.timeMs = event.timeMs;
        fight.attacker = attackerP.getName().getString();
        fight.victim = event.victimName;
        fight.cause = event.cause;
        fight.tool = event.attackerTool;
        synchronized (ConfigLoader.get().opponents) {
            victim.fights.add(0, fight);
            while (victim.fights.size() > 12) {
                victim.fights.remove(victim.fights.size() - 1);
            }
        }
    }

    private static void onEntityDeath(Entity entity, LivingEntity le) {
        pendingCalib.remove(entity.getId());
        if (entity instanceof PlayerEntity deadP) {
            calibAccum.remove(deadP.getName().getString());
        }
        if (!ConfigLoader.get().modules.oppInfo.enabled) {
            return;
        }
        DamageEvent event = recentDamage.get(entity.getId());
        OppData.KillEvent kill = new OppData.KillEvent();
        kill.timeMs = System.currentTimeMillis();
        if (entity instanceof PlayerEntity p) {
            kill.victim = p.getName().getString();
        } else {
            kill.victim = entity.getType().getName().getString();
        }
        if (event != null) {
            kill.killer = event.attackerName == null ? "?" : event.attackerName;
            kill.cause = event.cause;
            kill.tool = event.attackerTool;
            if (event.attackerIsPlayer && event.attackerName != null) {
                OppData killer = getOpponent(event.attackerName);
                killer.kills++;
                synchronized (ConfigLoader.get().opponents) {
                    killer.killLog.add(0, kill);
                    while (killer.killLog.size() > 8) {
                        killer.killLog.remove(killer.killLog.size() - 1);
                    }
                }
            }
        } else {
            kill.killer = "?";
        }
        if (entity instanceof PlayerEntity victimP) {
            OppData victim = getOpponent(victimP.getName().getString());
            victim.deaths++;
        }
        if (event != null) {
            recentDamage.remove(entity.getId());
        }
        markDirty();
    }

    private static void classifyJumpReset(long damageTick, long jumpTick, boolean self, OppData opp) {
        long dt = jumpTick - damageTick;
        int result;
        int ticks;
        if (dt >= 0 && dt <= 1) {
            result = R_PERFECT;
            ticks = (int) dt;
        } else if (dt < 0) {
            result = R_EARLY;
            ticks = (int) -dt;
        } else if (dt <= JR_LATE_WINDOW) {
            result = R_LATE;
            ticks = (int) dt;
        } else {
            result = R_MISS;
            ticks = (int) dt;
        }

        if (self) {
            ModConfig.Stats s = ConfigLoader.get().stats;
            s.jumpTotal++;
            switch (result) {
                case R_PERFECT -> s.jumpPerfect++;
                case R_LATE -> s.jumpLate++;
                default -> s.jumpMiss++;
            }
            lastJumpResult = result;
            lastJumpTicks = ticks;
            lastJumpResultTime = jumpTick;
            sendActionBar(result, ticks);
        } else if (opp != null) {
            opp.jumpResetsTotal++;
            switch (result) {
                case R_PERFECT -> opp.jumpResetsPerfect++;
                case R_LATE -> opp.jumpResetsLate++;
                default -> opp.jumpResetsMiss++;
            }
            opp.lastJumpResult = result;
            opp.lastJumpTicks = ticks;
        }
        markDirty();
    }

    private static void detectAirSwing(MinecraftClient client, PlayerEntity me, long t) {
        if (leftEdge && !swingConsumed) {
            if (ConfigLoader.get().modules.hitAccuracy.enabled && withinThreeOfLastTarget(client)) {
                ModConfig.Stats s = ConfigLoader.get().stats;
                s.misses++;
                markDirty();
            }
            recordOwnSwing(t);
        }
        swingConsumed = false;
        leftEdge = false;
    }

    private static boolean withinThreeOfLastTarget(MinecraftClient client) {
        if (client.world == null || client.player == null || lastHitTargetId < 0) {
            return false;
        }
        Entity target = client.world.getEntityById(lastHitTargetId);
        return target != null && target.isAlive() && client.player.squaredDistanceTo(target) <= 9.0;
    }

    public static void onAttackAttempt(MinecraftClient client, Entity target, HitResult hitResult) {
        if (client.player == null || client.world == null) {
            return;
        }
        PlayerEntity me = client.player;
        long t = client.world.getTime();
        swingConsumed = true;
        recordOwnSwing(t);

        float reach;
        if (target != null) {
            reach = (float) Math.hypot(
                    target.getEyePos().x - me.getEyePos().x,
                    target.getEyePos().z - me.getEyePos().z);
        } else {
            reach = 0f;
        }
        pendingReach = Math.max(0f, Math.min(3.3f, reach));
        pendingReachTarget = target instanceof PlayerEntity p ? p.getName().getString() : target != null ? target.getType().getName().getString() : "";

        if (me.getMainHandStack().getItem() instanceof MaceItem
                && ConfigLoader.get().modules.macePrediction.enabled) {
            sendMaceSlamMessage(client, me, target);
        }
        pendingAttackTick = t;
        markDirty();
    }

    public static void onBlockAttack(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            return;
        }
        swingConsumed = true;
        recordOwnSwing(client.world.getTime());
    }

    private static void sendMaceSlamMessage(MinecraftClient client, PlayerEntity me, Entity target) {
        if (me.fallDistance < 2.0f) {
            return;
        }
        float fall = (float) me.fallDistance;
        ItemStack stack = me.getMainHandStack();
        int density = enchantLevel(stack, Enchantments.DENSITY);
        int sharpness = enchantLevel(stack, Enchantments.SHARPNESS);
        int strength = me.hasStatusEffect(StatusEffects.STRENGTH)
                ? me.getStatusEffect(StatusEffects.STRENGTH).getAmplifier() + 1 : 0;
        int weakness = me.hasStatusEffect(StatusEffects.WEAKNESS)
                ? me.getStatusEffect(StatusEffects.WEAKNESS).getAmplifier() + 1 : 0;

        float progress = attackProgress(me);
        float cdFactor = 0.2f + 0.8f * progress * progress;
        float base = 6.0f + 3.0f * strength - 4.0f * weakness;
        boolean slam = me.fallDistance > 1.5f && !me.isGliding();
        float bonus = 0.0f;
        if (slam) {
            float g = fall <= 3.0f ? 4.0f * fall : (fall <= 8.0f ? 12.0f + 2.0f * (fall - 3.0f) : 22.0f + (fall - 8.0f));
            bonus = g + 0.5f * density * fall;
        }
        float preArmor = base * cdFactor;
        if (progress > 0.9f && isFallingCrit(me)) {
            preArmor *= 1.5f;
        }
        preArmor += bonus;
        preArmor += progress * (1.0f + 0.5f * (sharpness - 1));
        preArmor = Math.max(0.0f, preArmor);

        SlamResult slamResult = computeSlamResult(me, target, preArmor);

        lastSlamFall = fall;
        lastSlamHearts = slamResult.hearts;
        lastSlamDurability = slamResult.totalDurability;
        ModConfig.Stats s = ConfigLoader.get().stats;
        s.maceSlamTotal++;
        if (fall > s.maceSlamBestFall) {
            s.maceSlamBestFall = fall;
        }

        String name = target instanceof PlayerEntity p ? p.getName().getString() : target.getType().getName().getString();
        client.player.sendMessage(Text.literal("")
                .append(Text.literal("MACE").withColor(0xFF00E676))
                .append(Text.literal("  fell ").withColor(0xFF9AA3B2))
                .append(Text.literal(String.format("%.2f blocks", fall)).withColor(0xFF40C4FF))
                .append(Text.literal("  \u2192 ").withColor(0xFF9AA3B2))
                .append(Text.literal(String.format("%.1f hearts", slamResult.hearts)).withColor(0xFFFF6B81))
                .append(Text.literal(String.format(" (%d dmg)", Math.round(preArmor))).withColor(0xFF9AA3B2))
                .append(Text.literal("   \u00B7  \u2212" + slamResult.totalDurability + " armor dur").withColor(0xFFFFB300)), false);
        markDirty();
    }

    private static float attackProgress(PlayerEntity attacker) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return 1.0f;
        }
        double speed = attacker.getAttributeValue(EntityAttributes.ATTACK_SPEED);
        float interval = (float) (20.0 / Math.max(0.05, speed));
        long t = client.world.getTime();
        long last = attacker == client.player
                ? ownLastSwingTick
                : lastSwingTick.getOrDefault(attacker.getId(), Long.MIN_VALUE);
        if (last == Long.MIN_VALUE) {
            return 1.0f;
        }
        float elapsed = (float) (t - last);
        if (elapsed < 0) {
            return 1.0f;
        }
        return Math.max(0.0f, Math.min(1.0f, (elapsed + 0.5f) / interval));
    }

    private static boolean isFallingCrit(PlayerEntity attacker) {
        return attacker.fallDistance > 0.0f && !attacker.isOnGround() && !attacker.isClimbing()
                && !attacker.isTouchingWater() && !attacker.hasStatusEffect(StatusEffects.BLINDNESS)
                && !attacker.hasVehicle() && !attacker.isSprinting();
    }

    private static SlamResult computeSlamResult(PlayerEntity attacker, Entity target, float preArmor) {
        int helmet = 0;
        int chest = 0;
        int legs = 0;
        int boots = 0;
        if (target instanceof LivingEntity le) {
            ItemStack h = le.getEquippedStack(EquipmentSlot.HEAD);
            ItemStack c = le.getEquippedStack(EquipmentSlot.CHEST);
            ItemStack l = le.getEquippedStack(EquipmentSlot.LEGS);
            ItemStack b = le.getEquippedStack(EquipmentSlot.FEET);
            if (isArmor(h)) helmet = durabilityLoss(preArmor);
            if (isArmor(c)) chest = durabilityLoss(preArmor);
            if (isArmor(l)) legs = durabilityLoss(preArmor);
            if (isArmor(b)) boots = durabilityLoss(preArmor);
        }
        float afterArmor = applyArmorReduction(preArmor, attacker, target);
        float afterProt = applyProtection(afterArmor, target);
        float afterResist = applyResistance(afterProt, target);
        float hearts = Math.max(0, afterResist) / 2.0f;
        SlamResult result = new SlamResult();
        result.hearts = hearts;
        result.totalDurability = helmet + chest + legs + boots;
        result.perPiece = (helmet > 0 ? "Helmet -" + helmet + " " : "") + (chest > 0 ? "Chest -" + chest + " " : "")
                + (legs > 0 ? "Legs -" + legs + " " : "") + (boots > 0 ? "Boots -" + boots : "");
        return result;
    }

    private static boolean isArmor(ItemStack stack) {
        return !stack.isEmpty() && stack.get(DataComponentTypes.EQUIPPABLE) != null
                && stack.get(DataComponentTypes.EQUIPPABLE).damageOnHurt();
    }

    private static int durabilityLoss(float preArmor) {
        return (int) Math.max(1.0f, preArmor / 4.0f);
    }

    private static int unbreakingLoss(float preArmor) {
        return Math.round(durabilityLoss(preArmor) * 0.25f);
    }

    private static float applyArmorReduction(float damage, LivingEntity attacker, Entity target) {
        if (!(target instanceof LivingEntity victim)) {
            return damage;
        }
        double[] armor = {0};
        double[] toughness = {0};
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = victim.getEquippedStack(slot);
            stack.applyAttributeModifiers(slot, (attr, mod) -> {
                if (attr == EntityAttributes.ARMOR && mod.operation() == EntityAttributeModifier.Operation.ADD_VALUE) {
                    armor[0] += mod.value();
                }
                if (attr == EntityAttributes.ARMOR_TOUGHNESS && mod.operation() == EntityAttributeModifier.Operation.ADD_VALUE) {
                    toughness[0] += mod.value();
                }
            });
        }
        if (armor[0] <= 0) {
            return damage;
        }
        float f = 2.0f + (float) toughness[0] / 4.0f;
        float g = Math.max((float) armor[0] * 0.2f, Math.min(20.0f, (float) armor[0] - damage / f));
        float h = g / 25.0f;
        int breach = attacker != null ? enchantLevel(attacker.getMainHandStack(), Enchantments.BREACH) : 0;
        float eff = Math.max(0.0f, Math.min(1.0f, h - 0.15f * breach));
        return damage * (1.0f - eff);
    }

    private static float applyProtection(float damage, Entity target) {
        if (!(target instanceof LivingEntity victim)) {
            return damage;
        }
        float k = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            k += enchantLevel(victim.getEquippedStack(slot), Enchantments.PROTECTION);
        }
        k = Math.max(0, Math.min(20.0f, k));
        return damage * (1.0f - k / 25.0f);
    }

    private static float applyResistance(float damage, Entity target) {
        if (!(target instanceof LivingEntity victim) || !victim.hasStatusEffect(StatusEffects.RESISTANCE)) {
            return damage;
        }
        int amp = victim.getStatusEffect(StatusEffects.RESISTANCE).getAmplifier();
        return damage * (25.0f - (amp + 1) * 5.0f) / 25.0f;
    }

    private static void predictArmorDamage(PlayerEntity victim, PlayerEntity attacker, DamageEvent event) {
        OppData data = getOpponent(victim.getName().getString());
        if (victim == MinecraftClient.getInstance().player || data == null) {
            return;
        }
        float[] stats = weaponStats(attacker, victim);
        float base = stats[0];
        float enchantExtra = stats[1];
        if (base <= 0) {
            return;
        }
        float progress = attackProgress(attacker);
        float preArmor = base * (0.2f + 0.8f * progress * progress);
        boolean falling = !attacker.isOnGround() && attacker.getVelocity().y < -0.05;
        boolean slam = attacker.getMainHandStack().getItem() instanceof MaceItem
                && attacker.fallDistance > 1.5f && !attacker.isGliding();
        if (progress > 0.9f && (slam || falling)) {
            preArmor *= 1.5f;
        }
        if (slam) {
            float fall = estimateFallDistance(attacker);
            float g = fall <= 3.0f ? 4.0f * fall : (fall <= 8.0f ? 12.0f + 2.0f * (fall - 3.0f) : 22.0f + (fall - 8.0f));
            int density = enchantLevel(attacker.getMainHandStack(), Enchantments.DENSITY);
            preArmor += g + 0.5f * density * fall;
        }
        preArmor += progress * enchantExtra;
        if (preArmor <= 0) {
            return;
        }
        float afterArmor = applyArmorReduction(preArmor, attacker, victim);
        float afterProt = applyProtection(afterArmor, victim);
        float afterResist = applyResistance(afterProt, victim);
        data.predHp += Math.max(0, Math.round(afterResist));

        if (attacker == MinecraftClient.getInstance().player) {
            registerCalibration(victim, preArmor);
        }

        int helmet = isArmor(victim.getEquippedStack(EquipmentSlot.HEAD)) ? unbreakingLoss(preArmor) : 0;
        int chest = isArmor(victim.getEquippedStack(EquipmentSlot.CHEST)) ? unbreakingLoss(preArmor) : 0;
        int legs = isArmor(victim.getEquippedStack(EquipmentSlot.LEGS)) ? unbreakingLoss(preArmor) : 0;
        int boots = isArmor(victim.getEquippedStack(EquipmentSlot.FEET)) ? unbreakingLoss(preArmor) : 0;
        data.predHelmet += helmet;
        data.predChest += chest;
        data.predLegs += legs;
        data.predBoots += boots;
        markDirty();
    }

    private static float[] weaponStats(PlayerEntity attacker, Entity target) {
        ItemStack stack = attacker.getMainHandStack();
        float[] dmg = {1.0f};
        stack.applyAttributeModifiers(EquipmentSlot.MAINHAND, (attr, mod) -> {
            if (attr == EntityAttributes.ATTACK_DAMAGE && mod.operation() == EntityAttributeModifier.Operation.ADD_VALUE) {
                dmg[0] += mod.value();
            }
        });
        if (attacker.hasStatusEffect(StatusEffects.STRENGTH)) {
            dmg[0] += 3.0f * (attacker.getStatusEffect(StatusEffects.STRENGTH).getAmplifier() + 1);
        }
        if (attacker.hasStatusEffect(StatusEffects.WEAKNESS)) {
            dmg[0] -= 4.0f * (attacker.getStatusEffect(StatusEffects.WEAKNESS).getAmplifier() + 1);
        }
        float enchantExtra = 1.0f + 0.5f * (enchantLevel(stack, Enchantments.SHARPNESS) - 1);
        int smite = enchantLevel(stack, Enchantments.SMITE);
        if (smite > 0 && target.getType().isIn(EntityTypeTags.SENSITIVE_TO_SMITE)) {
            enchantExtra += 2.5f * smite;
        }
        int bane = enchantLevel(stack, Enchantments.BANE_OF_ARTHROPODS);
        if (bane > 0 && target.getType().isIn(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
            enchantExtra += 2.5f * bane;
        }
        return new float[]{Math.max(0, dmg[0]), enchantExtra};
    }

    private static float estimateFallDistance(PlayerEntity p) {
        double vy = -p.getVelocity().y;
        if (vy <= 0) {
            return (float) p.fallDistance;
        }
        return Math.max((float) (vy * vy / 19.6), (float) p.fallDistance);
    }

    private static boolean isInstantHealth(Entity entity) {
        ItemStack stack = ((net.minecraft.entity.projectile.thrown.ThrownItemEntity) entity).getStack();
        return isInstantHealthPotion(stack);
    }

    private static boolean isInstantHealthPotion(ItemStack stack) {
        PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (contents == null) {
            return false;
        }
        for (net.minecraft.entity.effect.StatusEffectInstance instance : contents.getEffects()) {
            if (instance.getEffectType().value() == StatusEffects.INSTANT_HEALTH.value()) {
                return true;
            }
        }
        return false;
    }

    public static void onEntityStatus(EntityStatusS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null) {
            return;
        }
        if (packet.getStatus() == EntityStatuses.CONSUME_ITEM) {
            Entity entity = packet.getEntity(client.world);
            if (entity instanceof PlayerEntity p) {
                ItemStack active = ItemStack.EMPTY;
                if (p == client.player) {
                    active = lastSelfActiveItem;
                }
                if (active == null || active.isEmpty()) {
                    active = p.getActiveItem();
                }
                if (active == null || active.isEmpty()) {
                    ItemStack main = p.getMainHandStack();
                    ItemStack off = p.getOffHandStack();
                    if (main.isOf(Items.GOLDEN_APPLE) || off.isOf(Items.GOLDEN_APPLE)) {
                        active = main.isOf(Items.GOLDEN_APPLE) ? main : off;
                    } else if (main.isOf(Items.ENCHANTED_GOLDEN_APPLE) || off.isOf(Items.ENCHANTED_GOLDEN_APPLE)) {
                        active = main.isOf(Items.ENCHANTED_GOLDEN_APPLE) ? main : off;
                    }
                }
                checkEatCompletion(p, active);
            }
            return;
        }
        if (packet.getStatus() != EntityStatuses.USE_TOTEM_OF_UNDYING || !ConfigLoader.get().trackTotem
                || !ConfigLoader.get().modules.oppInfo.enabled) {
            return;
        }
        Entity entity = packet.getEntity(client.world);
        if (entity instanceof PlayerEntity p) {
            long t = client.world.getTime();
            Long prev = lastTotemTick.get(entity.getId());
            if (prev != null && t - prev <= 2) {
                return;
            }
            lastTotemTick.put(entity.getId(), t);
            OppData data = getOpponent(p.getName().getString());
            data.totems++;
            markDirty();
        }
    }

    private static void checkEatCompletion(Entity entity, ItemStack active) {
        if (!(entity instanceof PlayerEntity p) || active == null || active.isEmpty()) {
            return;
        }
        net.minecraft.item.Item item = active.getItem();
        boolean gap = item == Items.GOLDEN_APPLE;
        boolean egap = item == Items.ENCHANTED_GOLDEN_APPLE;
        boolean heal = isInstantHealthPotion(active);
        if (!gap && !egap && !heal) {
            return;
        }
        ModConfig config = ConfigLoader.get();
        boolean countGap = gap && config.trackGoldenApple
                && config.modules.oppInfo.enabled && config.modules.oppInfo.showGaps;
        boolean countEgap = egap && config.trackEnchantedGoldenApple
                && config.modules.oppInfo.enabled && config.modules.oppInfo.showEGaps;
        boolean countHeal = heal && config.trackInstaHealth && config.modules.oppInfo.enabled
                && config.modules.oppInfo.showInstaHeal;
        if (!countGap && !countEgap && !countHeal) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return;
        }
        long t = client.world.getTime();
        int id = entity.getId();
        Long prevTick = lastEatTickById.get(id);
        if (prevTick != null && t - prevTick <= 8 && item == lastEatItemById.get(id)) {
            return;
        }
        lastEatTickById.put(id, t);
        lastEatItemById.put(id, item);
        OppData data = getOpponent(p.getName().getString());
        if (countGap) {
            data.goldenApples++;
        } else if (countEgap) {
            data.enchantedGoldenApples++;
        } else {
            data.instaHealth++;
        }
        markDirty();
    }

    public static void onBlockUpdate(BlockUpdateS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || !ConfigLoader.get().trackCobweb
                || !ConfigLoader.get().modules.oppInfo.enabled || !ConfigLoader.get().modules.oppInfo.showWebs) {
            return;
        }
        if (packet.getState().isOf(net.minecraft.block.Blocks.COBWEB)) {
            attributeCobweb(client, packet.getPos());
        }
    }

    public static void onChunkDeltaUpdate(ChunkDeltaUpdateS2CPacket packet) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.player == null || !ConfigLoader.get().trackCobweb
                || !ConfigLoader.get().modules.oppInfo.enabled || !ConfigLoader.get().modules.oppInfo.showWebs) {
            return;
        }
        packet.visitUpdates((pos, state) -> {
            if (state.isOf(net.minecraft.block.Blocks.COBWEB)) {
                attributeCobweb(client, pos);
            }
        });
    }

    private static void attributeCobweb(MinecraftClient client, BlockPos pos) {
        long t = client.world.getTime();
        Long prev = webPlacementTick.get(pos);
        if (prev != null && t - prev <= 2) {
            return;
        }
        webPlacementTick.put(pos, t);
        PlayerEntity closest = client.player;
        double best = client.player.getBlockPos().getSquaredDistance(pos);
        for (Entity entity : client.world.getEntities()) {
            if (entity instanceof PlayerEntity p && p != client.player) {
                double d = p.getBlockPos().getSquaredDistance(pos);
                if (d < best) {
                    best = d;
                    closest = p;
                }
            }
        }
        if (closest == client.player) {
            ModConfig.Stats s = ConfigLoader.get().stats;
            s.cobwebs++;
        } else if (closest != null) {
            OppData data = getOpponent(closest.getName().getString());
            data.cobwebs++;
        }
        markDirty();
    }

    private static void sendActionBar(int result, int ticks) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }
        String text;
        int color;
        if (result == R_PERFECT) {
            text = "Perfect Jump Reset";
            color = 0xFF55FF55;
        } else if (result == R_EARLY) {
            text = "Jump Reset: Early by " + ticks + " tick" + (ticks == 1 ? "" : "s");
            color = 0xFFFFFF55;
        } else if (result == R_LATE) {
            text = "Jump Reset: Late by " + ticks + " tick" + (ticks == 1 ? "" : "s");
            color = 0xFFFF5555;
        } else {
            text = "Jump Reset: Missed";
            color = 0xFFFF5252;
        }
        client.player.sendMessage(Text.literal(text).withColor(color), true);
    }

    private static String shortenTool(String name) {
        if (name.length() <= 24) {
            return name;
        }
        return name.substring(0, 24);
    }

    public static OppData getOpponent(String name) {
        Map<String, OppData> opponents = ConfigLoader.get().opponents;
        String key = name.toLowerCase();
        synchronized (opponents) {
            OppData data = opponents.get(key);
            if (data == null) {
                data = new OppData();
                data.name = name;
                opponents.put(key, data);
            }
            return data;
        }
    }

    public static final class SlamResult {
        public float hearts;
        public int totalDurability;
        public String perPiece = "";
    }

    public static final class DamageEvent {
        public String attackerName;
        public String attackerTool;
        public String victimName;
        public String cause;
        public long timeMs;
        public boolean attackerIsPlayer;
    }
}

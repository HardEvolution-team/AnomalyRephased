package com.electrifiedded.anomaly_rephased;

import com.electrifiedded.archaiclib.modern.data.ModernVars;
import com.electrifiedded.archaiclib.modern.data.PlayerVars;
import com.electrifiedded.archaiclib.modern.world.ModernWorld;
import com.electrifiedded.anomaly_rephased.entity.EntityAnomaly;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import java.util.List;
import java.util.Random;

/**
 * The original's MapVariables / WorldVariables / PlayerVariables and the shared procedures (GeneralSpawnCheck,
 * SuitableSpawn, DespawnAnomaly, LookNearPlayer ...), kept in one place so the fifteen entities read like the originals.
 */
public final class A {
    public static final Random RND = new Random();
    /** DamageTypes.FELL_OUT_OF_WORLD: ignores armour and potions */
    public static final DamageSource FELL = new DamageSource("fell_out_of_world").setDamageBypassesArmor().setDamageIsAbsolute();
    public static final DamageSource DROWN_ABS = new DamageSource("drown").setDamageBypassesArmor().setDamageIsAbsolute();

    private A() {}

    // ------------------------------------------------------------------ MapVariables (whole map, saved with the overworld)
    public static ModernVars map(World w) {
        World ow = DimensionManager.getWorld(0);
        return ModernVars.get(ow != null ? ow : w, "anomaly_rephased_map");
    }

    public static double phase(World w) { return map(w).getDouble("Phase"); }
    public static boolean reset(World w) { return map(w).getBool("Reset"); }
    public static double event(World w) { return map(w).getDouble("Event"); }

    /** MapVariables.SleepEventProbability += amount * probability_multiplier */
    public static void prob(World w, double amount) { map(w).add("SleepEventProbability", amount * AnomalyConfig.probability_multiplier); }

    // ------------------------------------------------------------------ WorldVariables (per dimension, reset on load)
    static final java.util.Map<Integer, Boolean> HAS = new java.util.HashMap<>();

    public static boolean hasSpawned(World w) { return HAS.getOrDefault(w.provider.getDimension(), false); }
    public static void setSpawned(World w, boolean v) { HAS.put(w.provider.getDimension(), v); }
    static void clearAll() { HAS.clear(); }

    /** WorldVariables.PlayerSeeingAnomaly: players of this world whose CanPlayerSeeAnomaly flag is set */
    public static int seeing(World w) {
        int n = 0;
        for (EntityPlayer p : w.playerEntities) if (PlayerVars.of(p, AnomalyMod.MODID).getBool("CanPlayerSeeAnomaly")) n++;
        return n;
    }

    public static boolean seen(World w) { return seeing(w) > 0; }

    public static void clearSeeing(World w) {
        for (EntityPlayer p : w.playerEntities) PlayerVars.of(p, AnomalyMod.MODID).setBool("CanPlayerSeeAnomaly", false);
    }

    // ------------------------------------------------------------------ shared procedures
    public static boolean isDay(World w) { return ModernWorld.isDay(w); }

    public static boolean sky(World w, double x, double y, double z) { return w.canSeeSky(new BlockPos(x, y, z)); }

    /** GeneralSpawnCheck */
    public static boolean generalSpawn(World w) {
        ModernVars m = map(w);
        if (m.getBool("Reset") || hasSpawned(w) || m.getDouble("EncounterCooldown") > 0) return false;
        int d = w.provider.getDimension();
        return d == 0 && AnomalyConfig.overworld_spawning || d == -1 && AnomalyConfig.nether_spawning || d == 1 && AnomalyConfig.end_spawning;
    }

    /** SuitableSpawn */
    public static boolean suitableSpawn(World w, double x, double y, double z) {
        return !reset(w) && !(isDay(w) && (sky(w, x, y, z) || !(y < 55)));
    }

    /** SuitablePlace: dark enough and not in daylight */
    public static boolean suitablePlace(World w, double x, double y, double z) {
        BlockPos p = new BlockPos(x, y, z);
        return !(isDay(w) && sky(w, x, y, z)) && w.getLightFor(net.minecraft.world.EnumSkyBlock.BLOCK, p) <= 10 && w.getLight(p) <= 10;
    }

    public static boolean suitablePlacePermissive(World w, double x, double y, double z) { return !(isDay(w) && sky(w, x, y, z)); }

    public static EntityPlayer player(Entity e, double size) { return ModernWorld.nearest(e.world, EntityPlayer.class, e.posX, e.posY, e.posZ, size); }

    public static EntityPlayer player(World w, double x, double y, double z, double size) { return ModernWorld.nearest(w, EntityPlayer.class, x, y, z, size); }

    public static boolean none(Entity e, double size) { return !ModernWorld.any(e.world, EntityPlayer.class, e.posX, e.posY, e.posZ, size); }

    /** nearest player in an AABB.ofSize cube around a point, spectators included (MCreator does not filter) */
    public static List<EntityPlayer> players(World w) { return w.playerEntities; }

    /** CanAnomalySeePlayer: the player stands in front of the anomaly (cardinal facing half-plane) */
    public static boolean canSeePlayer(Entity e) {
        EntityPlayer p = player(e, 100);
        if (p == null) return false;
        EnumFacing d = e.getHorizontalFacing();
        return d == EnumFacing.NORTH && p.posZ < e.posZ || d == EnumFacing.SOUTH && p.posZ > e.posZ
                || d == EnumFacing.WEST && p.posX < e.posX || d == EnumFacing.EAST && p.posX > e.posX;
    }

    /** LookNearPlayer */
    public static void lookNear(Entity e) {
        EntityPlayer p = player(e, 100);
        if (p != null) com.electrifiedded.archaiclib.modern.entity.ModernMobs.lookAt(e, p.posX, p.posY + p.getEyeHeight(), p.posZ);
    }

    /** AscendIfStuck: a full block at the head -> hop one up */
    public static void ascendIfStuck(Entity e) {
        net.minecraft.block.state.IBlockState s = e.world.getBlockState(new BlockPos(e.posX, e.posY + 0.55, e.posZ));
        if (s.isOpaqueCube() && s.isFullCube()) e.setPositionAndUpdate(e.posX, e.posY + 1.0, e.posZ);
    }

    public static void sound(Entity e, String id, float vol) { ModernWorld.sound(e.world, e.posX, e.posY, e.posZ, id.indexOf(':') < 0 ? AnomalyMod.MODID + ":" + id : id, SoundCategory.NEUTRAL, vol, 1f); }

    public static void soundAt(World w, double x, double y, double z, String id, SoundCategory c, float vol, float pitch) {
        ModernWorld.sound(w, x, y, z, id.indexOf(':') < 0 ? AnomalyMod.MODID + ":" + id : id, c, vol, pitch);
    }

    public static void effect(EntityLivingBase e, Potion p, int ticks, int amp) { if (e != null && !e.world.isRemote && p != null) e.addPotionEffect(new PotionEffect(p, ticks, amp, false, false)); }

    /** ServerLevel.sendParticles(type, x, y, z, count, dx, dy, dz, speed) */
    public static void particles(World w, String id, double x, double y, double z, int n, double dx, double dy, double dz, double speed) {
        com.electrifiedded.archaiclib.modern.net.ModernNet.particles(w, id, x, y, z, n, dx, dy, dz, speed);
    }

    /** EntityType.spawn(level, pos, MOB_SUMMONED): initial spawn (runs the kind's *Spawn procedure) then add */
    public static <T extends net.minecraft.entity.EntityLiving> T spawn(World w, T e, double x, double y, double z) {
        e.setLocationAndAngles(x, y, z, RND.nextFloat() * 360f, 0f);
        e.onInitialSpawn(w.getDifficultyForLocation(new BlockPos(x, y, z)), null);
        w.spawnEntity(e);
        e.motionX = 0; e.motionY = 0; e.motionZ = 0;
        return e;
    }

    public static int rnd(int a, int b) { return a + RND.nextInt(Math.max(1, b - a + 1)); }

    /** DespawnAnomaly: remove this anomaly (and any other within 75 blocks), clear the world flags, restart the cooldown, maybe start a night event */
    public static void despawn(Entity e) {
        World w = e.world;
        if (w.isRemote) return;
        e.setDead();
        setSpawned(w, false);
        clearSeeing(w);
        for (EntityAnomaly o : w.getEntitiesWithinAABB(EntityAnomaly.class, new net.minecraft.util.math.AxisAlignedBB(e.posX - 75, e.posY - 75, e.posZ - 75, e.posX + 75, e.posY + 75, e.posZ + 75))) {
            if (o.isDead) continue;
            o.setDead();
        }
        ModernVars m = map(w);
        if (!m.getBool("DeathMode"))
            m.setDouble("EncounterCooldown", rnd((int) AnomalyConfig.min_spawn_cooldown, (int) AnomalyConfig.max_spawn_cooldown));
        randomEvent(w);
    }

    /** RandomEventChance */
    public static void randomEvent(World w) {
        ModernVars m = map(w);
        if (AnomalyConfig.night_events && !w.isRemote && isDay(w) && m.getDouble("Phase") >= 5 && m.getDouble("Event") == 0
                && Math.random() < AnomalyConfig.night_event_chance) setupEvent(w, rnd(1, 3));
    }

    /** SetupEvent1/2/3 */
    public static void setupEvent(World w, int n) {
        ModernVars m = map(w);
        m.setBool("EventCanFinish", false);
        m.setDouble("Event", n);
        sleepLock = true;
        net.minecraft.server.MinecraftServer s = w.getMinecraftServer();
        if (s != null && n == 3) s.getWorld(0).getGameRules().setOrCreateGameRule("doMobSpawning", "false");
    }

    /** playersSleepingPercentage 110 (1.17+): the night cannot be slept through. 1.12 has no such rule, the director holds the sleep timer instead. */
    public static boolean sleepLock;

    /** every distinct player-visible world of the server, overworld first */
    public static WorldServer[] worlds(net.minecraft.server.MinecraftServer s) { return s.worlds; }
}

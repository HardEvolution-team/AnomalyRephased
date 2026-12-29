package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyDirector;
import com.electrifiedded.archaiclib.modern.entity.EntityGeoMob;
import com.electrifiedded.archaiclib.modern.entity.ModernMobs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.EntityAreaEffectCloud;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;

/**
 * Common part of the fifteen anomalies: the MCreator entity shell (persistent, 1024 hp, immune to the usual list),
 * the persistent-data flags the procedures kept in entity.getPersistentData() and in synced entity data (here all in
 * the Forge data tag, saved with the entity) and the despawn / spawn bookkeeping. The per-kind *Tick procedures are tickAnomaly().
 */
public abstract class EntityAnomaly extends EntityGeoMob {
    /** direct damage from a player is ignored (the kinds whose hurt() has the Player branch) */
    protected boolean playerImmune = true;
    protected boolean filtered = true;
    private String lastAnim = "";

    protected EntityAnomaly(World w) {
        super(w);
        setSize(0.6f, 1.8f);
        stepHeight = 0.6f;
        experienceValue = 0;
        enablePersistence();
        immuneTo("in_fire", "fall", "cactus", "drown", "lightning_bolt", "explosion", "trident", "falling_anvil", "dragon_breath", "wither", "wither_skull");
    }

    // ------------------------------------------------------------ flags (entity.getPersistentData() / DATA_* of the original)
    public boolean b(String k) { return getEntityData().getBoolean(k); }
    public void set(String k, boolean v) { getEntityData().setBoolean(k, v); }
    public double d(String k) { return getEntityData().getDouble(k); }
    public void set(String k, double v) { getEntityData().setDouble(k, v); }

    /** SET(DATA_DespawnCalled, true) + DespawnAnomaly */
    public void despawnNow() {
        set("DespawnCalled", true);
        A.despawn(this);
    }

    /** once-only despawn guard used all over the procedures */
    public void despawnOnce(double probability) {
        if (b("DespawnCalled")) return;
        if (probability != 0) A.prob(world, probability);
        despawnNow();
    }

    /** MCreator setAnimation(name): a clip that plays once; the same name again does nothing; "empty" stops */
    public void anim(String name) { anim(name, false); }

    public void anim(String name, boolean loop) {
        if (name.equals(lastAnim)) return;
        lastAnim = name;
        if (name.equals("empty")) { setStateAnimation(""); return; }
        if (loop) setStateAnimation(name);
        else { setStateAnimation(""); playAnimation(name); }
    }

    // ------------------------------------------------------------ entity shell
    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.3);
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(1024);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(100);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(3);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(16);
        getEntityAttribute(SharedMonsterAttributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
    }

    @Override protected void initEntityAI() {}
    @Override protected boolean canDespawn() { return false; }
    @Override public boolean isNonBoss() { return true; }
    @Override public boolean getCanSpawnHere() { return true; }
    @Override public float getEyeHeight() { return 1.65f; }
    @Override protected boolean isValidLightLevel() { return true; }

    /** the *EntityIsHurt procedure of the kinds that have one, run before the damage filter */
    protected void onHurt(DamageSource src, float amount) {}

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        if (!world.isRemote) onHurt(src, amount);
        if (filtered) {
            Entity d = src.getImmediateSource();
            if (d instanceof EntityArrow || d instanceof EntityPotion || d instanceof EntityAreaEffectCloud) return false;
            if (playerImmune && d instanceof EntityPlayer) return false;
        }
        boolean r = super.attackEntityFrom(src, amount);
        // EntityHurt procedure: a hit of 3 or more arms the Hunt kinds' "enoughDamage"
        if (r && !world.isRemote && amount >= 3) set("enoughDamage", true);
        return r;
    }

    @Override
    public void onDeath(DamageSource s) {
        super.onDeath(s);
        if (!world.isRemote) { A.setSpawned(world, false); A.clearSeeing(world); }
    }

    /** tickDeath: gone at once */
    @Override protected void onDeathUpdate() { setDead(); }

    @Override
    public IEntityLivingData onInitialSpawn(DifficultyInstance di, IEntityLivingData data) {
        data = super.onInitialSpawn(di, data);
        if (!world.isRemote) {
            spawnedInit();
        }
        return data;
    }

    /** WarnSpawn + HasAnomalySpawned + AnomalyUUID, then the kind's own *Spawn procedure body */
    protected void spawnedInit() {
        AnomalyDirector.warnSpawn(this);
        A.setSpawned(world, true);
        A.map(world).setString("AnomalyUUID", getUniqueID().toString());
        onSpawn();
    }

    protected void onSpawn() {}

    /** SelectRandomTexture1 */
    protected void randomTexture() { if (Math.random() < 0.5) set("texture", 1.0); }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote || isDead) return;
        if (isRiding()) dismountRidingEntity();
        tickAnomaly();
    }

    protected abstract void tickAnomaly();

    // ------------------------------------------------------------ helpers shared by several kinds
    /** hurt(FELL_OUT_OF_WORLD, dmg) */
    protected void fell(EntityLivingBase p, float dmg) { if (p != null) p.attackEntityFrom(A.FELL, dmg); }

    protected void moveTo(EntityPlayer p, double speed) { if (p != null) ModernMobs.moveTo(this, p.posX, p.posY, p.posZ, speed); }

    protected void moveTo(double x, double y, double z, double speed) { ModernMobs.moveTo(this, x, y, z, speed); }

    protected void stopNav() { getNavigator().clearPath(); }

    protected void lookDir(double scale) {
        net.minecraft.util.math.Vec3d l = getLookVec();
        motionX = l.x * scale; motionY = l.y * scale; motionZ = l.z * scale;
    }

}

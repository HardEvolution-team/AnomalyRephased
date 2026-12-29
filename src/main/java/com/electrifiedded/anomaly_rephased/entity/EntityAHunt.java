package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.anomaly_rephased.AnomalyContent;
import com.electrifiedded.archaiclib.modern.data.PlayerVars;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import com.electrifiedded.archaiclib.modern.world.ModernWorld;
import com.electrifiedded.anomaly_rephased.AnomalyMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

/**
 * AHunt: appears behind you, follows you; if you look at it and stand close it paralyses you and kills you unless you hit it
 * hard (two hits of 3+) to interrupt. AHuntShadow is the same hunter without the second chase phase.
 */
public class EntityAHunt extends EntityAnomaly {
    public EntityAHunt(World w) { super(w); setSize(0.6f, 2.7f); playerImmune = false; }

    @Override protected String defaultTexture() { return "anomaly_hunt_new"; }

    /** AHuntShadow overrides these */
    protected boolean shadow() { return false; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !AnomalyConfig.anomaly_hunt || !(A.phase(w) >= 6) || !A.suitableSpawn(w, x, y, z)) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && (y <= 50 || A.phase(w) >= 6) && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override
    protected void onSpawn() {
        int time = A.rnd(200, 600);
        EntityPlayer p = A.player(this, 100);
        if (p != null) {
            Vec3d l = p.getLookVec();
            setPositionAndUpdate(p.posX + l.x * -1.5, p.posY, p.posZ + l.z * -1.5);
        }
        ServerWork.later(time, () -> { if (!isDead) A.despawn(this); });
    }

    @Override
    protected void onHurt(DamageSource s, float amount) {
        if (!b("Interrupted") && b("enoughDamage") && !b("Jumpscare2")) {
            anim("empty");
            stopNav();
            set("Interrupted", true);
            addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 100, 127, false, false));
            ServerWork.later(1, () -> { A.soundAt(world, posX, posY, posZ, "a_hurt", SoundCategory.HOSTILE, 2f, 1f); if (!isDead) anim("hurt"); });
            ServerWork.later(100, () -> {
                set("Interrupted", false);
                set("Decision", false);
                set("Jumpscare", false);
                set("Jumpscare2", true);
            });
            release();
        }
    }

    /** removes the paralysis from everything within 2.5 blocks */
    protected void release() {
        for (Entity e : world.getEntitiesWithinAABB(Entity.class, getEntityBoundingBox().grow(2.5))) {
            if (!(e instanceof EntityLivingBase)) continue;
            EntityLivingBase l = (EntityLivingBase) e;
            l.removePotionEffect(MobEffects.SLOWNESS);
            l.removePotionEffect(MobEffects.JUMP_BOOST);
            l.removePotionEffect(AnomalyContent.PARALIZED);
            l.removePotionEffect(MobEffects.LEVITATION);
            l.removePotionEffect(AnomalyContent.PETRIFIED);
        }
    }

    boolean alive() { return !b("Interrupted") && getHealth() > 0 && !isDead; }

    void attackIt(EntityPlayer p) { if (p != null) p.sendStatusMessage(new TextComponentString("§4ATTACK IT"), true); }

    @Override
    protected void tickAnomaly() {
        A.lookNear(this);
        EntityPlayer p45 = A.player(this, 45);
        if (p45 != null && (shadow() || !b("Interrupted") && !b("Jumpscare2"))) {
            Vec3d l = p45.getLookVec();
            moveTo(p45.posX + l.x * -2.5, p45.posY, p45.posZ + l.z * -2.5, 1.5);
        }
        if (A.seen(world) && !b("Decision") && (shadow() || !b("Jumpscare2"))) {
            set("Decision", true);
            if (Math.random() < 0.85) {
                if (!b("Jumpscare")) {
                    EntityPlayer p = A.player(this, 100);
                    if (p != null && PlayerVars.of(p, AnomalyMod.MODID).getBool("CanPlayerSeeAnomaly")) {
                        if (A.player(this, 3) != null && p.posY < posY + 0.15 && p.posY > posY - 0.15) {
                            if (alive()) startJumpscare(p);
                        } else set("Decision", false);
                    } else { A.prob(world, 0.01); A.despawn(this); }
                }
            } else if (!b("Jumpscare")) { A.prob(world, 0.05); A.despawn(this); }
        } else if (Math.random() < 0.005) A.sound(this, "a_breath", 1f);
        if (!shadow()) secondPhase();
        if (shadow() ? (A.none(this, 100) || !A.suitablePlace(world, posX, posY, posZ) || A.phase(world) < 3 || A.reset(world))
                : (A.none(this, 100) || A.map(world).getBool("IsDay") && A.sky(world, posX, posY, posZ) || A.phase(world) < 6 || A.reset(world))) {
            if (!shadow()) set("DespawnCalled", true);
            A.despawn(this);
        }
    }

    /** the ATTACK IT sequence: lock the player, petrify, levitate, paralyse, kill */
    void startJumpscare(EntityPlayer p) {
        if (!shadow()) anim("empty");
        set("Jumpscare", true);
        attackIt(p);
        addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 80, 127, false, false));
        anim("jumpscare");
        A.effect(p, MobEffects.SLOWNESS, 80, 127);
        A.effect(p, MobEffects.JUMP_BOOST, 80, 128);
        ServerWork.later(15, () -> {
            if (!alive()) return;
            if (A.none(this, 5)) { set("Jumpscare", false); return; }
            EntityPlayer p1 = A.player(this, 100);
            attackIt(p1);
            A.effect(p1, AnomalyContent.PETRIFIED, 65, 0);
            A.effect(p1, MobEffects.LEVITATION, 35, 1);
            ServerWork.later(30, () -> {
                if (!alive()) return;
                if (A.none(this, 5)) { set("Jumpscare", false); return; }
                EntityPlayer p2 = A.player(this, 100);
                attackIt(p2);
                A.effect(p2, AnomalyContent.PARALIZED, shadow() ? 25 : 30, 0);
                ServerWork.later(5, () -> {
                    if (!alive()) return;
                    if (world.getEntitiesWithinAABB(EntityPlayer.class, ModernWorld.box(posX, posY, posZ, shadow() ? 5 : 6)).isEmpty()) { set("Jumpscare", false); return; }
                    A.sound(this, "a_jumpscare2", 5f);
                    EntityPlayer victim = A.player(this, 100);
                    if (victim != null) victim.onKillCommand();
                    ServerWork.later(40, () -> {
                        set("Jumpscare", false);
                        if (!shadow()) set("Jumpscare2", true);
                        A.prob(world, 0.1);
                        if (shadow()) { if (!isDead) A.despawn(this); }
                        else if (Math.random() < 0.45) { set("DespawnCalled", true); if (!isDead) A.despawn(this); }
                        else set("Decision", true);
                    });
                });
            });
        });
    }

    /** after a survived attempt (or an interrupt) it runs at you for the jumpscare2 */
    void secondPhase() {
        if (!A.none(this, 100) && b("Jumpscare2")) moveTo(A.player(this, 100), 1.5);
        if (!A.none(this, 15) && b("Jumpscare2") && !b("Decision")) {
            set("Decision", true);
            anim("jumpscare2");
            Vec3d l = getLookVec();
            motionX = l.x * 1.5; motionY = 0.46; motionZ = l.z * 1.5;
            ServerWork.later(100, () -> { if (!isDead && !b("DespawnCalled")) { set("DespawnCalled", true); A.despawn(this); } });
        }
        if (!A.none(this, 3) && b("Jumpscare2") && b("Decision")) {
            A.sound(this, "a_jumpscare1", 1f);
            EntityPlayer p = A.player(this, 3);
            A.effect(p, MobEffects.BLINDNESS, 40, 1);
            fell(p, 8f);
            A.prob(world, 0.1);
            set("DespawnCalled", true);
            A.despawn(this);
        }
    }
}

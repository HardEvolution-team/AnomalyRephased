package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.archaiclib.modern.world.ModernWorld;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/** ACow (the possessed cow): wanders, watches you, turns on you when you look at it. */
public class EntityACow extends EntityAnomaly {
    public EntityACow(World w) { super(w); setSize(0.8f, 1.8f); playerImmune = false; }

    @Override protected String defaultTexture() { return "posessed_cow"; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !com.electrifiedded.anomaly_rephased.AnomalyConfig.anomaly_cow || !(A.phase(w) >= 2)) return false;
        if (!A.sky(w, x, y, z) || A.isDay(w)) return false;
        EntityPlayer p = A.player(w, x, y, z, 100);
        return p != null && A.player(w, x, y, z, 40) == null && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override
    protected void initEntityAI() {
        // WanderCondition: only while the nearest player (25) cannot see it
        tasks.addTask(1, new EntityAIWanderAvoidWater(this, 0.8) {
            @Override public boolean shouldExecute() { return wander() && super.shouldExecute(); }
            @Override public boolean shouldContinueExecuting() { return wander() && super.shouldContinueExecuting(); }
        });
        tasks.addTask(2, new EntityAILookIdle(this) {
            @Override public boolean shouldExecute() { return wander() && super.shouldExecute(); }
        });
    }

    boolean wander() {
        EntityPlayer p = A.player(this, 25);
        return p == null || !canEntityBeSeen(p);
    }

    @Override
    protected void onHurt(DamageSource s, float amount) {
        A.particles(world, "anomaly_rephased:antimatter", posX, posY + 1.2, posZ, 175, 0.5, 0.5, 0.5, 0.2);
        A.sound(this, "a_explode", 1f);
        despawnOnce(0);
    }

    @Override
    protected void tickAnomaly() {
        EntityPlayer p20 = A.player(this, 20);
        if (!A.none(this, 100) && p20 != null && canEntityBeSeen(p20)) A.lookNear(this);
        if (!A.none(this, 100) && A.seen(world) && !b("Chasing") && !b("attack")) {
            if (Math.random() < 0.5) set("attack", true);
            else despawnNow();
        }
        if (!A.none(this, 8) && A.seen(world) && b("attack")) {
            set("Chasing", true);
            set("attack", false);
            A.sound(this, "a_scream", 3f);
            addPotionEffect(new net.minecraft.potion.PotionEffect(MobEffects.SLOWNESS, 20, 200, false, false));
            anim("transform");
        }
        if (b("Chasing")) {
            EntityPlayer p50 = A.player(this, 50);
            if (p50 != null) {
                moveTo(p50, 1.2);
                setSneaking(false);
                setSprinting(true);
            } else {
                addPotionEffect(new net.minecraft.potion.PotionEffect(MobEffects.SLOWNESS, 10, 200, false, false));
                setSprinting(false);
                setSneaking(true);
                stopNav();
            }
        }
        EntityPlayer p2 = A.player(this, 2);
        if (p2 != null && !b("DespawnCalled") && canEntityBeSeen(A.player(this, 3)) && A.canSeePlayer(this)) {
            A.sound(this, "a_jumpscare1", 2f);
            EntityPlayer p3 = A.player(this, 3);
            fell(p3, A.rnd(4, 10));
            A.effect(p3, com.electrifiedded.archaiclib.modern.potion.ModernEffects.DARKNESS, 60, 1);
            A.effect(p3, com.electrifiedded.anomaly_rephased.AnomalyContent.ANXIETY, 60, 1);
            despawnOnce(0.1);
        }
        if (motionX * motionX + motionZ * motionZ > 1.0E-6 && !b("Chasing")) anim("walk");
        if (A.none(this, 100) || A.isDay(world) || A.phase(world) < 2 || A.reset(world)) despawnNow();
    }
}

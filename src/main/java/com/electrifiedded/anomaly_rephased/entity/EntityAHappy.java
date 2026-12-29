package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import com.electrifiedded.archaiclib.modern.world.ModernWorld;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackMelee;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** AHappy: clings to the ceiling above you, drops when you look at it (or stand under it) and hunts you down. */
public class EntityAHappy extends EntityAnomaly {
    public EntityAHappy(World w) { super(w); setSize(0.9f, 0.9f); playerImmune = false; }

    @Override protected String defaultTexture() { return "anomaly_happy"; }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.5);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(0);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(6);
    }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !AnomalyConfig.anomaly_happy || !(A.phase(w) >= 4) || !A.suitableSpawn(w, x, y, z)) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && A.player(w, x, y, z, 10) == null && y <= 55 && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override
    protected void initEntityAI() {
        // AHappyCondition: only after it has dropped
        tasks.addTask(1, new EntityAIAttackMelee(this, 1.2, false) {
            @Override public boolean shouldExecute() { return b("hasDropped") && super.shouldExecute(); }
            @Override public boolean shouldContinueExecuting() { return b("hasDropped") && super.shouldContinueExecuting(); }
        });
        targetTasks.addTask(2, new EntityAINearestAttackableTarget<EntityPlayer>(this, EntityPlayer.class, false, false) {
            @Override public boolean shouldExecute() { return b("hasDropped") && super.shouldExecute(); }
            @Override public boolean shouldContinueExecuting() { return b("hasDropped") && super.shouldContinueExecuting(); }
        });
    }

    @Override protected void onSpawn() { stepHeight = 1.5f; }

    @Override
    protected void onHurt(DamageSource s, float amount) {
        if (getHealth() <= 1004f) {
            set("DespawnCalled", true);
            A.particles(world, "anomaly_rephased:antimatter", posX, posY + 0.4, posZ, 175, 0.5, 0.5, 0.5, 0.2);
            A.sound(this, "a_explode", 1f);
            A.prob(world, 0.05);
            A.despawn(this);
        }
    }

    @Override
    protected void tickAnomaly() {
        A.lookNear(this);
        if (!b("hasDropped")) {
            motionX = 0; motionY = 0.9; motionZ = 0;
            setEntityInvulnerable(true);
            if (A.seen(world)) {
                if (!b("hasDropped")) {
                    set("seen", true);
                    ServerWork.later(40, () -> { if (A.seen(world)) set("seen", true); });
                }
            } else if (b("seen")) {
                if (Math.random() < 0.75) set("autodrop", true);
                else if (!b("autodrop") && !b("DespawnCalled")) despawnNow();
            }
        }
        if (A.seen(world) && !b("hasDropped") && (!A.none(this, 10) || !world.getEntitiesWithinAABB(EntityPlayer.class, ModernWorld.box(posX, ModernWorld.rayBlock(this, 25).getY(), posZ, 7)).isEmpty())
                || !A.seen(world) && !b("hasDropped") && b("seen")) {
            set("hasDropped", true);
            if (!b("autodrop") || !A.none(this, 20)) A.sound(this, "a_jumpscare2", 1f);
            set("seen", false);
            set("autodrop", false);
            setEntityInvulnerable(false);
            lookDir(1.3);
            A.prob(world, 0.02);
        }
        if (b("hasDropped") && !A.none(this, 50)) {
            EntityPlayer p = A.player(this, 50);
            moveTo(p, 1.0);
            if (!b("autodrop")) {
                if (Math.random() < 0.03) A.sound(this, "a_laugh", 1f);
            } else if (!A.none(this, 16)) {
                set("seen", false);
                set("autodrop", false);
                net.minecraft.util.math.Vec3d l = getLookVec();
                motionX = l.x * 1.3; motionY = l.y * 1.3 + 0.5; motionZ = l.z * 1.3;
                A.sound(this, "a_jumpscare2", 1f);
            }
        }
        if (A.none(this, 100) || A.phase(world) < 1 || A.reset(world)) despawnNow();
    }
}

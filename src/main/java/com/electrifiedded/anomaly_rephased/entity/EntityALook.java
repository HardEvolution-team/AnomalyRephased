package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.anomaly_rephased.AnomalyContent;
import com.electrifiedded.anomaly_rephased.block.BlockUnlitTorch;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** ALook: crouches staring at the ground; once seen it puts out the lights around, then crawls to you and climbs walls. */
public class EntityALook extends EntityAnomaly {
    public EntityALook(World w) { super(w); }

    @Override protected String defaultTexture() { return "anomaly_look"; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !AnomalyConfig.anomaly_look || !(A.phase(w) >= 4) || !A.suitableSpawn(w, x, y, z)) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && y <= 55 && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override
    protected void tickAnomaly() {
        A.lookNear(this);
        stepHeight = 3.0f;
        Vec3d l = getLookVec();
        double xLook = posX + l.x * 1.5, zLook = posZ + l.z * 1.5;
        if (A.seen(world) && !b("seen")) {
            A.soundAt(world, posX, posY, posZ, "minecraft:ambient.cave", SoundCategory.NEUTRAL, 10f, 1f);
            set("seen", true);
            for (int i = -9; i <= 9; i++)
                for (int xi = -24; xi <= 24; xi++)
                    for (int zi = -24; zi <= 24; zi++)
                        BlockUnlitTorch.extinguish(world, new BlockPos(posX + xi, posY + i, posZ + zi), AnomalyContent.UNLIT_TORCH, 0.25f);
        }
        if (b("Escape")) {
            if (!b("Decision")) {
                getEntityData().setString("torch", "off");
                set("Decision", true);
                ServerWork.later(A.rnd(0, 600), () -> {
                    if (isDead) return;
                    EntityPlayer p = A.player(this, 50);
                    if (p != null) {
                        if (Math.random() < 0.5) {
                            if (!b("DespawnCalled")) despawnOnce(0.1);
                        } else {
                            set("attack", true);
                            A.sound(this, "a_scream_alt", 3f);
                            moveTo(p, 2.0);
                        }
                    } else if (!b("DespawnCalled")) {
                        set("DespawnCalled", true);
                        A.prob(world, 0.01);
                        getEntityData().setString("torch", "on");
                        A.despawn(this);
                    }
                });
            }
        } else if (!A.none(this, 20) || A.seen(world)) set("Escape", true);
        if (b("attack") && b("Decision")) {
            getEntityData().setString("torch", "off");
            if (Math.random() < 0.01 && !A.none(this, 50)) {
                if (Math.random() < 0.5 && A.seen(world)) A.sound(this, "a_scream_alt", 3f);
                EntityPlayer p70 = A.player(this, 70);
                if (p70 != null && p70.getEntityData().getBoolean("moving")) moveTo(p70.posX + A.rnd(1, 2), p70.posY, p70.posZ + A.rnd(1, 2), 2.0);
            }
            if (world.getBlockState(new BlockPos(xLook, posY + 0.5, zLook)).isOpaqueCube()) {
                anim("climb");
                motionX = l.x * 0.4; motionY += 0.18; motionZ = l.z * 0.4;
            } else if (!onGround) {
                motionX = l.x * 0.4; motionZ = l.z * 0.4;
            }
        }
        EntityPlayer p3 = A.player(this, 3);
        if (p3 != null && b("Decision") && p3.posY > posY - 0.12 && p3.posY < posY + 0.12) {
            p3.setHealth(1f);
            A.particles(world, "large_smoke", posX, posY + 1.5, posZ, 50, 0.5, 1.5, 0.5, 1.0);
            if (!b("DespawnCalled")) {
                set("DespawnCalled", true);
                A.prob(world, 0.1);
                getEntityData().setString("torch", "on");
                A.despawn(this);
            }
        }
        if (A.none(this, 100) || A.reset(world) || A.phase(world) < 4) {
            set("DespawnCalled", true);
            getEntityData().setString("torch", "on");
            A.despawn(this);
        }
    }
}

package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.archaiclib.modern.entity.EntityGeoMob;
import com.electrifiedded.archaiclib.modern.world.ModernWorld;
import net.minecraft.block.BlockDoor;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** AStatue (the red moon event): runs at players standing under the open sky and smashes doors. Plain 20 hp mob, not one of the anomalies. */
public class EntityAStatue extends EntityGeoMob {
    public EntityAStatue(World w) {
        super(w);
        setSize(0.6f, 1.8f);
        stepHeight = 0f;
        experienceValue = 0;
    }

    @Override protected String defaultTexture() { return "deceitful_anomaly"; }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.5);
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).setBaseValue(3);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(128);
    }

    @Override protected void initEntityAI() {}
    @Override protected boolean canDespawn() { return false; }
    @Override public boolean getCanSpawnHere() { return true; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        return A.event(w) == 2 && A.sky(w, x, y, z) && AnomalyConfig.anomaly_statue;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote || isDead) return;
        if (!A.none(this, 45)) {
            for (EntityPlayer p : world.getEntitiesWithinAABB(EntityPlayer.class, ModernWorld.box(posX, posY, posZ, 22.5))) {
                if (!A.sky(world, p.posX, p.posY, p.posZ)) continue;
                getNavigator().tryMoveToXYZ(p.posX, p.posY, p.posZ, 1.4);
                if (world.getBlockState(new BlockPos(posX, posY - 0.5, posZ)).isOpaqueCube()) motionY = 0.42;
            }
            EntityPlayer p2 = A.player(this, 2);
            if (p2 != null) p2.attackEntityFrom(A.FELL, 4f);
            for (int i = -1; i <= 1; i++)
                for (int xi = -1; xi <= 1; xi++)
                    for (int zi = -1; zi <= 1; zi++) {
                        if (xi * xi + i * i + zi * zi > 1) continue;
                        BlockPos bp = new BlockPos(posX + xi, posY + i, posZ + zi);
                        if (world.getBlockState(bp).getBlock() instanceof BlockDoor) world.destroyBlock(bp, true);
                    }
        }
        if (A.isDay(world) || A.reset(world)) setDead();
        if (isRiding()) dismountRidingEntity();
    }
}

package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import net.minecraft.block.BlockLiquid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** APeek: appears next to you, follows you, runs backwards away when seen. */
public class EntityAPeek extends EntityAnomaly {
    public EntityAPeek(World w) { super(w); }

    @Override protected String defaultTexture() { return "anomaly_shadow"; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        return A.generalSpawn(w) && AnomalyConfig.anomaly_peek && A.phase(w) >= 1 && A.suitableSpawn(w, x, y, z) && A.player(w, x, y, z, 50) != null;
    }

    @Override
    protected void onSpawn() {
        EntityPlayer p = A.player(this, 100);
        if (p == null) return;
        setAttackTarget(p);
        set("Xpos", p.posX); set("Ypos", p.posY); set("Zpos", p.posZ);
        ServerWork.later(80, () -> {
            if (isDead) return;
            if (!world.getEntitiesWithinAABB(EntityPlayer.class, com.electrifiedded.archaiclib.modern.world.ModernWorld.box(d("Xpos"), d("Ypos"), d("Zpos"), 3)).isEmpty()) {
                EntityPlayer t = getAttackTarget() instanceof EntityPlayer ? (EntityPlayer) getAttackTarget() : null;
                if (A.player(this, 100) != null && t != null && !t.isInWater()) {
                    Vec3d l = t.getLookVec();
                    setPositionAndUpdate(t.posX + l.x * -2.0, t.posY, t.posZ + l.z * -2.0);
                }
            } else if (!(world.getBlockState(new BlockPos(d("Xpos"), d("Ypos"), d("Zpos"))).getBlock() instanceof BlockLiquid)
                    && !(world.getBlockState(new BlockPos(d("Xpos"), d("Ypos") - 1, d("Zpos"))).getBlock() instanceof BlockLiquid)) {
                setPositionAndUpdate(d("Xpos"), d("Ypos"), d("Zpos"));
            }
        });
    }

    @Override
    protected void tickAnomaly() {
        A.lookNear(this);
        if (A.seen(world) && !b("Action")) { set("Action", true); set("Escape", true); }
        if (b("Escape")) {
            Vec3d l = getLookVec();
            motionX = l.x * -2.0; motionY = -0.2; motionZ = l.z * -2.0;
            noClip = true;
            setNoGravity(true);
            if (A.seeing(world) <= 0) ServerWork.later(10, () -> { if (!isDead && !b("DespawnCalled")) despawnOnce(0.1); });
        } else {
            A.ascendIfStuck(this);
            EntityPlayer p = A.player(this, 50);
            if (p != null) {
                Vec3d l = p.getLookVec();
                moveTo(p.posX + l.x * -2.0, p.posY + l.y * -2.0, p.posZ + l.z * -2.0, 0.5);
            }
        }
        if (A.none(this, 100) || !A.suitablePlace(world, posX, posY, posZ) || A.phase(world) < 1 || A.reset(world)) A.despawn(this);
        if (d("texture") == 1.0) setTexture("anomaly_shadow");
    }
}

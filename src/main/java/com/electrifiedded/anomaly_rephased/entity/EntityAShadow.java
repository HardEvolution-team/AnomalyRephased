package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;

/** AShadow: a figure in the dark that runs away along your line of sight once you light it up. */
public class EntityAShadow extends EntityAnomaly {
    public EntityAShadow(World w) { super(w); }

    @Override protected String defaultTexture() { return "anomaly_faceless"; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !AnomalyConfig.anomaly_shadow || !(A.phase(w) >= 1) || !A.suitableSpawn(w, x, y, z)) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && A.player(w, x, y, z, 10) == null && y <= 55 && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override protected void onSpawn() { randomTexture(); }

    @Override
    protected void tickAnomaly() {
        A.lookNear(this);
        if (b("Escape")) {
            if (b("steps") && Math.random() < 0.5) world.playSound(null, getPosition(), net.minecraft.init.SoundEvents.BLOCK_STONE_BREAK, SoundCategory.NEUTRAL, 5f, 1f);
            motionX = d("VZ") * 2.0; motionY = -0.2; motionZ = d("VX") * 2.0;
            noClip = true;
            setNoGravity(true);
            ServerWork.later(60, () -> { if (!isDead && !b("DespawnCalled")) despawnOnce(0.1); });
        } else if (A.seen(world) && (world.getLight(getPosition()) > 0 || !AnomalyConfig.true_darkness_compat)) {
            ServerWork.later(A.rnd(10, 60), () -> set("Escape", true));
            EntityPlayer p = A.player(this, 200);
            if (p != null) { set("VX", p.getLookVec().x); set("VY", p.getLookVec().y); set("VZ", p.getLookVec().z); }
            if (!b("Decision")) {
                if (Math.random() < 0.25) set("steps", true);
                if (Math.random() < 0.25) A.soundAt(world, posX, posY, posZ, "minecraft:ambient.cave", SoundCategory.NEUTRAL, 5f, 0.5f);
                set("Decision", true);
            }
        }
        if (A.none(this, 100) || !A.suitablePlace(world, posX, posY, posZ) || A.phase(world) < 1 || A.reset(world)) despawnNow();
        if (d("texture") == 1.0) setTexture("anomaly_pixel");
    }
}

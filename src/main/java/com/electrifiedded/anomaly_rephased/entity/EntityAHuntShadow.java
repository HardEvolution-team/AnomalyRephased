package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.World;

/** AHuntShadow: the hunter without the second phase; hurting it makes it vanish. */
public class EntityAHuntShadow extends EntityAHunt {
    public EntityAHuntShadow(World w) { super(w); }

    @Override protected String defaultTexture() { return "anomaly_hunt_shadow"; }
    @Override protected boolean shadow() { return true; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !AnomalyConfig.anomaly_hunt_shadow || !(A.phase(w) >= 3) || !A.suitableSpawn(w, x, y, z)) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && (y <= 50 || A.phase(w) >= 5) && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override
    protected void onHurt(DamageSource s, float amount) {
        set("Interrupted", true);
        A.soundAt(world, posX, posY, posZ, "a_dissapear", SoundCategory.HOSTILE, 1f, 1f);
        A.particles(world, "large_smoke", posX, posY + 1.5, posZ, 100, 0.25, 1.5, 0.25, 0.0);
        A.despawn(this);
        release();
    }
}

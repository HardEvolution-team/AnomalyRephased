package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.anomaly_rephased.AnomalyContent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/** AFind: stares at you from the dark; when you see it, it throws its head back and flies into you. */
public class EntityAFind extends EntityAnomaly {
    public EntityAFind(World w) { super(w); }

    @Override protected String defaultTexture() { return "anomaly_new"; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !AnomalyConfig.anomaly_find || !(A.phase(w) >= 3) || !A.suitableSpawn(w, x, y, z)) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && y <= 50 && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override
    protected void tickAnomaly() {
        A.lookNear(this);
        if (!A.none(this, 10) && A.seen(world) && !b("Action")) {
            set("Action", true);
            A.sound(this, "a_neck", 1f);
            anim("headback");
            com.electrifiedded.archaiclib.modern.util.ServerWork.later(20, () -> set("Escape", true));
        }
        if (A.seen(world)) set("seen", true);
        else if (b("seen") && !b("DespawnCalled")) despawnNow();
        if (b("Escape")) {
            lookDir(0.85);
            noClip = true;
            A.effect(A.player(this, 10), AnomalyContent.ANXIETY, 2, 1);
        }
        if (A.none(this, 100) || !A.suitablePlace(world, posX, posY, posZ) || A.phase(world) < 3 || A.reset(world)) A.despawn(this);
        if (!b("DespawnCalled") && !A.none(this, 1.5) && b("Action")) {
            set("DespawnCalled", true);
            for (EntityPlayer p : world.getEntitiesWithinAABB(EntityPlayer.class, getEntityBoundingBox().grow(1.0))) fell(p, 4f);
            A.sound(this, "a_dissapear", 1f);
            A.prob(world, 0.1);
            A.despawn(this);
        }
    }
}

package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.anomaly_rephased.AnomalyContent;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** ASpectator: watches from afar; when looked at it vanishes and may leave a Haunt behind you or a Darkness around you. Some run at you. */
public class EntityASpectator extends EntityAnomaly {
    public EntityASpectator(World w) { super(w); }

    @Override protected String defaultTexture() { return "anomaly_new"; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        return A.generalSpawn(w) && AnomalyConfig.anomaly_spectator && A.phase(w) >= 1 && A.suitableSpawn(w, x, y, z)
                && A.player(w, x, y, z, 50) != null && A.player(w, x, y, z, 10) == null;
    }

    @Override
    protected void onSpawn() {
        randomTexture();
        stepHeight = 1.0f;
        if (A.phase(world) >= 2) { if (Math.random() < 0.4) set("aggressive", true); }
        else if (Math.random() < 0.15) set("aggressive", true);
    }

    void darkness() {
        ServerWork.later(A.rnd(10, 40), () -> {
            EntityPlayer p = A.player(world, posX, posY, posZ, 50);
            if (p != null) A.spawn(world, new EntityADarkness(world), p.posX, p.posY, p.posZ);
        });
    }

    @Override
    protected void tickAnomaly() {
        A.lookNear(this);
        int seeing = A.seeing(world);
        if (seeing > 0) set("canDisappear", true);
        if ((seeing <= 0 && b("canDisappear") || seeing >= 1 && !A.none(this, 13)) && !(b("aggressive") && b("Decision"))) {
            set("DespawnCalled", true);
            double px = posX, py = posY, pz = posZ;
            A.despawn(this);
            double probability = 0.25;
            if (A.phase(world) >= 3 && A.phase(world) < 5) probability = 0.4;
            else if (A.phase(world) >= 5) probability = 0.6;
            if (Math.random() < probability) {
                EntityPlayer p = A.player(world, px, py, pz, 50);
                if (p != null) {
                    if (A.phase(world) >= 2) {
                        if (Math.random() < 0.8) {
                            Vec3d l = p.getLookVec();
                            A.spawn(world, new EntityAHaunt(world), p.posX + l.x * -2.0, p.posY, p.posZ + l.z * -2.0);
                        } else darkness();
                    } else darkness();
                }
            } else A.prob(world, 0.01);
        }
        if (!isDead && (A.seeing(world) >= 1 && !A.none(this, 20) && b("aggressive") || !A.none(this, 20) && b("Decision"))) {
            if (!b("Decision")) set("Decision", true);
            EntityPlayer p20 = A.player(this, 20);
            moveTo(p20, 1.9);
            A.effect(p20, AnomalyContent.ANXIETY, 2, 1);
            EntityPlayer p2 = A.player(this, 2);
            if (p2 != null) {
                A.sound(this, "a_jumpscare3", 0.8f);
                A.effect(p2, MobEffects.BLINDNESS, 60, 1);
                p2.attackEntityFrom(A.DROWN_ABS, 4f);
                set("DespawnCalled", true);
                A.prob(world, 0.05);
                A.despawn(this);
            }
        }
        if (isDead) return;
        if (A.none(this, 100) || !A.suitablePlacePermissive(world, posX, posY, posZ) || A.phase(world) < 1 || A.reset(world)) { set("DespawnCalled", true); A.despawn(this); }
        if (d("texture") == 1.0) setTexture("anomaly_shadow");
    }
}

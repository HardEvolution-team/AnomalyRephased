package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.init.MobEffects;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** AChase (the Faces): walks to the nearest player until looked at, then runs to the spot it was seen from, phasing through walls if stuck. */
public class EntityAChase extends EntityAnomaly {
    public EntityAChase(World w) { super(w); getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(128); }

    @Override protected String defaultTexture() { return "anomaly_pale"; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !(A.phase(w) >= 5) || !A.suitableSpawn(w, x, y, z)) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && y > p.posY - 10 && y < p.posY + 10 && y < 50;
    }

    @Override
    protected void onSpawn() {
        EntityPlayer p = A.player(this, 50);
        if (p == null) return;
        set("Xpos", p.posX); set("Ypos", p.posY); set("Zpos", p.posZ);
        com.electrifiedded.archaiclib.modern.util.ServerWork.later(40, () -> {
            if (Math.random() < 0.05 && !isDead && world.getEntitiesWithinAABB(EntityPlayer.class,
                    com.electrifiedded.archaiclib.modern.world.ModernWorld.box(d("Xpos"), d("Ypos"), d("Zpos"), 10)).isEmpty())
                setPositionAndUpdate(d("Xpos"), d("Ypos"), d("Zpos"));
        });
    }

    @Override
    protected void tickAnomaly() {
        EntityPlayer p35 = A.player(this, 35);
        boolean seen = A.seen(world), chasing = b("Chasing");
        if (p35 != null && seen && !chasing) {
            set("Chasing", true);
            set("XTarget", p35.posX); set("YTarget", p35.posY); set("ZTarget", p35.posZ);
            set("ID", 0.0);
        }
        chasing = b("Chasing");
        if (A.none(this, 100) || seen || chasing) {
            if (p35 == null && seen && !chasing) stopNav();
        } else moveTo(A.player(this, 100), 0.8);
        if (chasing) {
            anim("face2", true);
            Vec3d at = new Vec3d(d("XTarget"), d("YTarget"), d("ZTarget"));
            if (new Vec3d(posX, posY, posZ).distanceTo(at) <= 2.0) {
                if (p35 != null) {
                    set("XTarget", p35.posX); set("YTarget", p35.posY); set("ZTarget", p35.posZ);
                    set("ID", d("ID") + 1);
                    set("Noclip", false);
                    setNoGravity(false);
                    set("noclipAsked", false);
                } else if (A.none(this, 50) && !b("DespawnCalled")) {
                    despawnOnce(0.05);
                }
            } else if (!b("Noclip")) {
                moveTo(d("XTarget"), d("YTarget"), d("ZTarget"), 1.6);
                set("tempID", d("ID"));
                if (!b("noclipAsked")) {
                    set("noclipAsked", true);
                    com.electrifiedded.archaiclib.modern.util.ServerWork.later(200, () -> {
                        if (!isDead && new Vec3d(posX, posY, posZ).distanceTo(new Vec3d(d("XTarget"), d("YTarget"), d("ZTarget"))) > 2.0
                                && d("tempID") == d("ID")) set("Noclip", true);
                    });
                }
            }
        }
        if (b("Noclip")) {
            noClip = true;
            setNoGravity(true);
            com.electrifiedded.archaiclib.modern.entity.ModernMobs.lookAt(this, d("XTarget"), d("YTarget") , d("ZTarget"));
            lookDir(0.4);
        } else {
            noClip = false;
            A.lookNear(this);
        }
        if (motionX * motionX + motionZ * motionZ > 1.0E-6) {
            if (Math.random() < (chasing ? 0.5 : 0.05)) world.playSound(null, getPosition(), net.minecraft.init.SoundEvents.BLOCK_STONE_BREAK, net.minecraft.util.SoundCategory.NEUTRAL, 5f, 1f);
        }
        EntityPlayer p3 = A.player(this, 3);
        if (p3 != null) {
            fell(p3, 12f);
            A.sound(this, "a_jumpscare3", 3f);
            A.effect(p3, MobEffects.BLINDNESS, 60, 1);
            despawnOnce(0.1);
        }
        if (A.none(this, 100) || A.sky(world, posX, posY, posZ) && A.isDay(world) || A.reset(world) || A.phase(world) < 5) despawnNow();
    }
}

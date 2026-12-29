package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.anomaly_rephased.AnomalyContent;
import com.electrifiedded.archaiclib.modern.potion.ModernEffects;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** AHaunt: follows two steps behind you; when you turn around it screams and sinks into the floor. */
public class EntityAHaunt extends EntityAnomaly {
    public EntityAHaunt(World w) { super(w); }

    @Override protected String defaultTexture() { return "anomaly_faceless"; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !AnomalyConfig.anomaly_haunt || !(A.phase(w) >= 2) || (A.isDay(w) && !A.suitableSpawn(w, x, y, z))) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override
    protected void tickAnomaly() {
        A.lookNear(this);
        EntityPlayer p50 = A.player(this, 50);
        if (p50 != null && !b("Action")) {
            Vec3d l = p50.getLookVec();
            moveTo(p50.posX + l.x * -2.0, p50.posY, p50.posZ + l.z * -2.0, 1.2);
            A.ascendIfStuck(this);
        } else stopNav();
        if (b("Action") && A.player(this, 12) != null) set("Escape", true);
        if (b("Escape")) { noClip = true; motionX = 0; motionY = -2.0; motionZ = 0; }
        if (A.seen(world) && !b("Action")) {
            stopNav();
            if (!A.none(this, 8)) {
                set("Action", true);
                A.sound(this, "a_jumpscare1", 1f);
                for (EntityPlayer p : world.getEntitiesWithinAABB(EntityPlayer.class, getEntityBoundingBox().grow(4.5))) {
                    A.effect(p, ModernEffects.DARKNESS, 60, 1);
                    A.effect(p, AnomalyContent.ANXIETY, 60, 1);
                }
                if (A.phase(world) == 6 && Math.random() < 0.2) {
                    ItemStack paper = new ItemStack(Items.PAPER);
                    paper.setStackDisplayName("00.000.00.000");
                    world.spawnEntity(new EntityItem(world, posX, posY, posZ, paper));
                }
                ServerWork.later(75, () -> { if (!isDead && !b("DespawnCalled")) despawnOnce(0.1); });
            } else {
                set("Action", true);
                if (Math.random() < 0.4) ServerWork.later(60, () -> { if (!isDead && !b("DespawnCalled")) despawnOnce(0.1); });
                else despawnOnce(0.1);
            }
        }
        if (A.none(this, 100) || A.phase(world) < 2 || A.sky(world, posX, posY, posZ) && A.isDay(world)) despawnNow();
    }
}

package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.anomaly_rephased.AnomalyContent;
import com.electrifiedded.anomaly_rephased.block.BlockUnlitTorch;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** ADarkness: an invisible presence that puts out every light around the player and freezes nearby creatures. */
public class EntityADarkness extends EntityAnomaly {
    public EntityADarkness(World w) { super(w); setSize(0.6f, 0.6f); }

    @Override protected String defaultTexture() { return "anomaly_invisible"; }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !AnomalyConfig.anomaly_darkness || !(A.phase(w) >= 1) || !A.suitableSpawn(w, x, y, z) || y > 50) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override
    protected void onSpawn() {
        EntityPlayer p = A.player(this, 100);
        if (p != null) setPositionAndUpdate(p.posX, p.posY, p.posZ);
        if (Math.random() < 0.15) set("hallucination", true);
    }

    @Override
    protected void tickAnomaly() {
        if (!A.none(this, 10) || b("activated")) {
            if (posY < 55) {
                set("activated", true);
                EntityPlayer pl = A.player(this, 100);
                if (pl != null) {
                    for (Entity e : world.getEntitiesWithinAABB(Entity.class, getEntityBoundingBox().grow(50))) {
                        if (!(e instanceof EntityPlayer)) {
                            if (e instanceof EntityLivingBase) ((EntityLivingBase) e).addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 5, 127, false, false));
                            if (e instanceof EntityLiving) ((EntityLiving) e).getNavigator().clearPath();
                            com.electrifiedded.archaiclib.modern.entity.ModernMobs.lookAt(e, pl.posX, pl.posY + pl.getEyeHeight(), pl.posZ);
                        } else if (b("hallucination") && e instanceof EntityLivingBase) {
                            ((EntityLivingBase) e).addPotionEffect(new PotionEffect(AnomalyContent.HALLUCINATIONS, 2, 1, false, false));
                        }
                        if (b("hallucination") && e instanceof EntityLivingBase && !(e instanceof EntityAnomaly))
                            ((EntityLivingBase) e).addPotionEffect(new PotionEffect(MobEffects.INVISIBILITY, 2, 1, false, false));
                    }
                }
                for (int i = -7; i <= 7; i++)
                    for (int xi = -7; xi <= 7; xi++)
                        for (int zi = -7; zi <= 7; zi++)
                            BlockUnlitTorch.extinguish(world, new BlockPos(posX + xi, posY + i, posZ + zi), AnomalyContent.UNLIT_TORCH, 0.75f);
                if (!b("DespawnCalled")) {
                    if (Math.random() < 0.3 || b("hallucination")) A.soundAt(world, posX, posY, posZ, "minecraft:ambient.cave", SoundCategory.NEUTRAL, 1f, 0.5f);
                    set("DespawnCalled", true);
                    ServerWork.later(A.rnd(100, 300), () -> { A.prob(world, 0.01); if (!isDead) A.despawn(this); });
                }
            } else {
                set("DespawnCalled", true);
                A.despawn(this);
            }
        }
        if (A.reset(world) || A.phase(world) < 1) { set("DespawnCalled", true); A.prob(world, 0.01); A.despawn(this); }
    }
}

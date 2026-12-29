package com.electrifiedded.anomaly_rephased.entity;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.anomaly_rephased.AnomalyContent;
import com.electrifiedded.archaiclib.modern.potion.ModernEffects;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.init.MobEffects;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** AFool (Deceitful Anomaly): wears a random player's skin and wanders; once you see it up close it transforms and hunts you by sound. */
public class EntityAFool extends EntityAnomaly {
    static final DataParameter<Boolean> TRANSFORMED = EntityDataManager.createKey(EntityAFool.class, DataSerializers.BOOLEAN);
    static final DataParameter<String> CLONED = EntityDataManager.createKey(EntityAFool.class, DataSerializers.STRING);

    public EntityAFool(World w) { super(w); }

    @Override protected String defaultTexture() { return "deceitful_anomaly"; }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(TRANSFORMED, false);
        dataManager.register(CLONED, "");
    }

    public boolean transformed() { return dataManager.get(TRANSFORMED); }
    public String clonedPlayer() { return dataManager.get(CLONED); }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(20);
        getEntityAttribute(SharedMonsterAttributes.ARMOR).setBaseValue(0);
    }

    public static boolean canSpawn(World w, double x, double y, double z) {
        if (!A.generalSpawn(w) || !AnomalyConfig.anomaly_fool || !(A.phase(w) >= 6) || !A.suitableSpawn(w, x, y, z)) return false;
        EntityPlayer p = A.player(w, x, y, z, 50);
        return p != null && y > p.posY - 10 && y < p.posY + 10;
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(1, new EntityAIWanderAvoidWater(this, 1.0));
        tasks.addTask(2, new EntityAILookIdle(this));
    }

    @Override
    protected void onSpawn() {
        List<EntityPlayer> ps = world.playerEntities;
        if (!ps.isEmpty()) dataManager.set(CLONED, ps.get(rand.nextInt(ps.size())).getGameProfile().getName());
    }

    @Override
    protected void tickAnomaly() {
        EntityPlayer p75 = A.player(this, 75);
        if (p75 != null && canEntityBeSeen(p75) && !b("Lost")) {
            if (A.seen(world)) {
                set("seen", true);
                A.lookNear(this);
                if (!A.none(this, 10) && !b("Chasing")) {
                    set("Chasing", true);
                    A.sound(this, "a_scream", 3f);
                    addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 40, 127, false, false));
                    anim("transform");
                    ServerWork.later(40, () -> dataManager.set(TRANSFORMED, true));
                }
            } else if (b("seen") && !b("Chasing")) despawnNow();
            if (!b("Chasing") && !A.none(this, 50) && A.seen(world)) {
                if (Math.random() < 0.3 && onGround) motionY = 0.42;
            }
        }
        if (b("Chasing") && transformed()) anim("empty");
        if (transformed()) setSprinting(true);
        if (b("Chasing")) {
            if (p75 != null && canEntityBeSeen(p75) && A.canSeePlayer(this)) {
                set("Lost", false);
                moveTo(p75, 1.35);
                set("XTarget", p75.posX); set("YTarget", p75.posY); set("ZTarget", p75.posZ);
            } else {
                set("Lost", true);
                if (!b("Search")) moveTo(d("XTarget"), d("YTarget"), d("ZTarget"), 1.35);
                if (new Vec3d(posX, posY, posZ).distanceTo(new Vec3d(d("XTarget"), d("YTarget"), d("ZTarget"))) < 5.0) set("Search", true);
                EntityPlayer p25 = A.player(this, 25);
                if (p25 != null && p25.getEntityData().getBoolean("moving") && !p25.isSneaking() && p25.onGround) {
                    if (d("sound") <= 0 && b("Search")) {
                        A.sound(this, "a_warning", 3f);
                        set("sound", 60.0);
                        set("Search", false);
                        set("XTarget", p25.posX + A.rnd(-2, 2)); set("YTarget", p25.posY + A.rnd(-2, 2)); set("ZTarget", p25.posZ + A.rnd(-2, 2));
                    }
                }
            }
        }
        EntityPlayer p3 = A.player(this, 3);
        if (p3 != null && !b("DespawnCalled") && canEntityBeSeen(p3) && A.canSeePlayer(this)) {
            A.sound(this, "a_jumpscare1", 2f);
            fell(p3, A.rnd(10, 20));
            A.effect(p3, ModernEffects.DARKNESS, 60, 1);
            A.effect(p3, AnomalyContent.ANXIETY, 60, 1);
            despawnOnce(0.1);
        }
        if (A.none(this, 100) || A.sky(world, posX, posY, posZ) && A.isDay(world) || A.reset(world) || A.phase(world) < 6) despawnNow();
        if (d("sound") > 0) set("sound", d("sound") - 2.0);
    }

    @Override public void writeEntityToNBT(net.minecraft.nbt.NBTTagCompound n) { super.writeEntityToNBT(n); n.setBoolean("Transformed", transformed()); n.setString("ClonedPlayer", clonedPlayer()); }
    @Override public void readEntityFromNBT(net.minecraft.nbt.NBTTagCompound n) { super.readEntityFromNBT(n); dataManager.set(TRANSFORMED, n.getBoolean("Transformed")); dataManager.set(CLONED, n.getString("ClonedPlayer")); }
}

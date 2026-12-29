package com.electrifiedded.anomaly_rephased.client;

import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.anomaly_rephased.AnomalyContent;
import com.electrifiedded.anomaly_rephased.AnomalyMod;
import com.electrifiedded.anomaly_rephased.CommonProxy;
import com.electrifiedded.anomaly_rephased.entity.*;
import com.electrifiedded.archaiclib.modern.client.ModernOverlays;
import com.electrifiedded.archaiclib.modern.client.ModernParticles;
import com.electrifiedded.archaiclib.modern.entity.EntityGeoMob;
import com.electrifiedded.archaiclib.modern.geo.GeoAnimator;
import com.electrifiedded.archaiclib.modern.geo.GeoAnimator.Request;
import com.electrifiedded.archaiclib.modern.geo.client.RenderGeoEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.function.BiFunction;

public class ClientProxy extends CommonProxy {
    static final String NS = AnomalyMod.MODID;

    static ResourceLocation rl(String p) { return new ResourceLocation(NS, p); }

    static boolean moving(EntityLivingBase e) { return e.limbSwingAmount > 0.15f || e.limbSwingAmount < -0.15f; }

    /** one geo renderer: model + animation file share a name, texture comes from the entity (textures/entities/&lt;name&gt;.png) */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static <T extends EntityGeoMob> void reg(Class<T> cls, String geo, BiFunction<T, GeoAnimator.Controller, Request> movement, String glow, float shadow) {
        GeoAnimator<T> an = new GeoAnimator<T>()
                .controller("movement", 4, (e, c) -> movement.apply(e, c))
                .controller("procedure", 4, (e, c) -> e.stateAnim(c));
        RenderingRegistry.registerEntityRenderingHandler(cls, rm -> {
            RenderGeoEntity<T> r = new RenderGeoEntity<>(rm, rl("geo/" + geo + ".geo.json"), rl("animations/" + geo + ".animation.json"), an,
                    e -> rl("textures/entities/" + e.getTexture() + ".png"), shadow).translucent();
            if (glow != null) r.glow(rl("textures/entities/" + glow + ".png"));
            return r;
        });
    }

    @Override
    public void preInit() {
        ModernParticles.type(NS, "antimatter", "antimatter").size(0.5f).lifetime(50).gravity(0.8f);
        // the anomalies; AFool shows the player's skin once it has copied one - not ported (keeps its own texture)
        reg(EntityAChase.class, "anomaly_faces", (e, c) -> e.hasStateAnimation() ? null : Request.loop("face0"), null, 0.5f);
        reg(EntityACow.class, "posessed_cow", (e, c) -> e.hasStateAnimation() ? null : e.isSneaking() ? Request.loop("idle_attack") : e.isSprinting() || moving(e) && e.isAggressive() ? Request.loop("run") : Request.loop("idle"), null, 0.5f);
        reg(EntityADarkness.class, "anomaly_passive", (e, c) -> e.hasStateAnimation() ? null : Request.loop("idle"), null, 0.0f);
        reg(EntityAFind.class, "anomaly_passive", (e, c) -> e.hasStateAnimation() ? null : Request.loop("idlebackwards"), "anomaly_new_glow", 0.5f);
        reg(EntityAFool.class, "anomaly_blight", (e, c) -> e.hasStateAnimation() ? null : Request.loop((moving(e) ? "walk" : "idle") + (e.transformed() ? "_transform" : "")), null, 0.5f);
        reg(EntityAHappy.class, "anomaly_happy", (e, c) -> e.hasStateAnimation() ? null : !e.onGround ? Request.loop("ceiling") : moving(e) ? Request.loop("run") : Request.loop("idle_ground"), "anomaly_happy_glow", 0.5f);
        reg(EntityAHaunt.class, "anomaly_passive", (e, c) -> e.hasStateAnimation() ? null : Request.loop(moving(e) ? "run" : "idle"), null, 0.5f);
        reg(EntityAHunt.class, "anomaly_hunt", (e, c) -> e.hasStateAnimation() ? null : Request.loop(moving(e) ? "run" : "idle"), null, 0.5f);
        reg(EntityAHuntShadow.class, "anomaly_hunt", (e, c) -> e.hasStateAnimation() ? null : Request.loop(moving(e) ? "run" : "idle"), "anomaly_hunt_shadow", 0.5f);
        reg(EntityALook.class, "anomaly_look", (e, c) -> e.hasStateAnimation() ? null : Request.loop(moving(e) ? "runstand" : "lookground"), null, 0.5f);
        reg(EntityAPeek.class, "anomaly_passive", (e, c) -> e.hasStateAnimation() ? null : Request.loop("idle"), "anomaly_new_glow", 0.5f);
        reg(EntityAShadow.class, "anomaly_passive", (e, c) -> e.hasStateAnimation() ? null : Request.loop("idle"), null, 0.5f);
        reg(EntityASpectator.class, "anomaly_passive", (e, c) -> e.hasStateAnimation() ? null : Request.loop("idle"), "anomaly_new_glow", 0.5f);
        reg(EntityAStatue.class, "oldsteve", (e, c) -> e.hasStateAnimation() ? null : Request.loop(moving(e) ? "walkold" : "idle"), null, 0.5f);
        reg(EntityAStatueAlt.class, "oldsteve", (e, c) -> e.hasStateAnimation() ? null : Request.loop(moving(e) ? "walkold" : "idle"), null, 0.5f);
        ModernOverlays.fullscreen(rl("textures/screens/jumpscare_deathmode.png"), p -> p.isPotionActive(AnomalyContent.JUMPSCARE));
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** Petrified / Paralized / Anti-escape on the client side */
    @SubscribeEvent
    public void living(LivingEvent.LivingUpdateEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayerSP)) return;
        EntityPlayerSP p = (EntityPlayerSP) e.getEntityLiving();
        if (p.isPotionActive(AnomalyContent.PARALIZED)) { p.motionX = 0; p.motionY = 0; p.motionZ = 0; p.movementInput.moveForward = 0; p.movementInput.moveStrafe = 0; p.movementInput.jump = false; }
        else if (p.isPotionActive(AnomalyContent.PETRIFIED)) { p.motionX = 0; p.motionZ = 0; p.movementInput.moveForward = 0; p.movementInput.moveStrafe = 0; }
    }

    @SubscribeEvent
    public void gui(GuiOpenEvent e) {
        EntityPlayerSP p = Minecraft.getMinecraft().player;
        if (e.getGui() instanceof GuiIngameMenu && p != null && p.isPotionActive(AnomalyContent.ANTI_ESCAPE)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void models(ModelRegistryEvent e) {
        ModelLoader.setCustomModelResourceLocation(AnomalyContent.TOTEM, 0, new ModelResourceLocation(AnomalyContent.TOTEM.getRegistryName(), "inventory"));
    }

    @Override
    public void openLimbo() {
        Minecraft.getMinecraft().addScheduledTask(() -> Minecraft.getMinecraft().displayGuiScreen(new GuiLimbo()));
    }
}

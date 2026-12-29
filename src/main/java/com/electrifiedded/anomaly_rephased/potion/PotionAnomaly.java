package com.electrifiedded.anomaly_rephased.potion;

import com.electrifiedded.anomaly_rephased.AnomalyConfig;
import com.electrifiedded.anomaly_rephased.AnomalyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.AbstractAttributeMap;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ReportedException;
import net.minecraft.crash.CrashReport;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** paralized / petrified / anxiety / jumpscare / hallucinations / anti_escape (MobEffects of the original). */
public class PotionAnomaly extends Potion {
    public enum Kind { PARALIZED, PETRIFIED, ANXIETY, JUMPSCARE, HALLUCINATIONS, ANTI_ESCAPE }

    public final Kind kind;
    final ResourceLocation icon;

    public PotionAnomaly(Kind kind, boolean bad) {
        super(bad, 0xFFFFFF);
        this.kind = kind;
        String n = kind.name().toLowerCase();
        setRegistryName(AnomalyMod.MODID, n);
        setPotionName("effect." + AnomalyMod.MODID + "." + n);
        icon = new ResourceLocation(AnomalyMod.MODID, "textures/mob_effect/" + n + ".png");
    }

    /** the original shows only paralized and petrified in the inventory */
    boolean visible() { return kind == Kind.PARALIZED || kind == Kind.PETRIFIED; }

    @Override public boolean hasStatusIcon() { return false; }
    @Override public boolean isReady(int duration, int amplifier) { return true; }

    @Override
    public void performEffect(EntityLivingBase e, int amp) {
        // PetrifiedOnEffectActiveTick / ParalizedActiveTickCondition (players move client side, see AnomalyDirector)
        if (kind == Kind.PETRIFIED) { e.motionX = 0; e.motionZ = 0; }
        else if (kind == Kind.PARALIZED) { e.motionX = 0; e.motionY = 0; e.motionZ = 0; e.velocityChanged = true; }
    }

    /** JumpscareExpires: amplifier 1 = the totem's deathmode jumpscare ends the game */
    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase e, AbstractAttributeMap map, int amp) {
        super.removeAttributesModifiersFromEntity(e, map, amp);
        if (kind != Kind.JUMPSCARE || amp != 1 || !AnomalyConfig.totem_crash) return;
        if (!e.world.isRemote) {
            if (e.world.getMinecraftServer() != null) e.world.getMinecraftServer().initiateShutdown();
        } else {
            String m = "You have met with a terrible fate, haven't you?";
            throw new ReportedException(new CrashReport(m, new RuntimeException(m)));
        }
    }

    @Override public boolean shouldRender(PotionEffect effect) { return visible(); }
    @Override public boolean shouldRenderInvText(PotionEffect effect) { return visible(); }
    @Override public boolean shouldRenderHUD(PotionEffect effect) { return visible(); }

    @SideOnly(Side.CLIENT)
    @Override
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) { icon(mc, x + 6, y + 7); }

    @SideOnly(Side.CLIENT)
    @Override
    public void renderHUDEffect(int x, int y, PotionEffect effect, Minecraft mc, float alpha) { icon(mc, x + 3, y + 3); }

    @SideOnly(Side.CLIENT)
    private void icon(Minecraft mc, int x, int y) {
        mc.getTextureManager().bindTexture(icon);
        GlStateManager.color(1, 1, 1, 1);
        net.minecraft.client.gui.Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 18, 18, 18, 18);
    }
}

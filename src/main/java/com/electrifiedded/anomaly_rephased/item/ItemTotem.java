package com.electrifiedded.anomaly_rephased.item;

import com.electrifiedded.anomaly_rephased.AnomalyDirector;
import com.electrifiedded.anomaly_rephased.AnomalyMod;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

/** TotemItem: "Activates Deathmode" when eaten (60 ticks). */
public class ItemTotem extends Item {
    public ItemTotem() {
        setRegistryName(AnomalyMod.MODID, "totem");
        setTranslationKey(AnomalyMod.MODID + ".totem");
        setMaxStackSize(1);
        setCreativeTab(CreativeTabs.MISC);
    }

    @Override public int getMaxItemUseDuration(ItemStack s) { return 60; }
    @Override public EnumAction getItemUseAction(ItemStack s) { return EnumAction.EAT; }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand h) {
        p.setActiveHand(h);
        return new ActionResult<>(EnumActionResult.SUCCESS, p.getHeldItem(h));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack s, World w, EntityLivingBase e) {
        if (!w.isRemote) AnomalyDirector.deathMode(w);
        return s;
    }

    @Override
    public void addInformation(ItemStack s, @Nullable World w, List<String> l, ITooltipFlag f) {
        l.add("§8Do you want to be haunted?");
        l.add("§8Use it at your own risk.");
        l.add("§4Activates Deathmode");
    }
}

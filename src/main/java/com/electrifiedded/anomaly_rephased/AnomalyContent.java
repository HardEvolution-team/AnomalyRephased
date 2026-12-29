package com.electrifiedded.anomaly_rephased;

import com.electrifiedded.anomaly_rephased.block.BlockUnlitTorch;
import com.electrifiedded.anomaly_rephased.item.ItemTotem;
import com.electrifiedded.anomaly_rephased.potion.PotionAnomaly;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class AnomalyContent {
    public static final Block UNLIT_TORCH = new BlockUnlitTorch();
    public static final Item TOTEM = new ItemTotem();
    public static final PotionAnomaly PARALIZED = new PotionAnomaly(PotionAnomaly.Kind.PARALIZED, true);
    public static final PotionAnomaly PETRIFIED = new PotionAnomaly(PotionAnomaly.Kind.PETRIFIED, true);
    public static final PotionAnomaly ANXIETY = new PotionAnomaly(PotionAnomaly.Kind.ANXIETY, true);
    public static final PotionAnomaly JUMPSCARE = new PotionAnomaly(PotionAnomaly.Kind.JUMPSCARE, true);
    public static final PotionAnomaly HALLUCINATIONS = new PotionAnomaly(PotionAnomaly.Kind.HALLUCINATIONS, true);
    public static final PotionAnomaly ANTI_ESCAPE = new PotionAnomaly(PotionAnomaly.Kind.ANTI_ESCAPE, false);

    private AnomalyContent() {}

    static void preInit() {}

    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> e) { e.getRegistry().register(UNLIT_TORCH); }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> e) { e.getRegistry().register(TOTEM); }

    @SubscribeEvent
    public static void potions(RegistryEvent.Register<Potion> e) {
        e.getRegistry().registerAll(PARALIZED, PETRIFIED, ANXIETY, JUMPSCARE, HALLUCINATIONS, ANTI_ESCAPE);
    }
}

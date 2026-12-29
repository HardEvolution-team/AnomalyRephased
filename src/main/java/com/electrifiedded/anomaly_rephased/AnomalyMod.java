package com.electrifiedded.anomaly_rephased;

import com.electrifiedded.anomaly_rephased.entity.*;
import com.electrifiedded.archaiclib.legacy.sound.LegacyModSounds;
import com.electrifiedded.archaiclib.legacy.world.LegacySpawns;
import com.electrifiedded.archaiclib.modern.entity.ModernSpawns;
import com.electrifiedded.archaiclib.original.OriginalModAssets;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The Anomaly Rephased 2.0.0b32 by Clorofite (1.20.1, MCreator + GeckoLib, all rights reserved) for 1.12.2.
 * Models, animations, textures and sounds come from the original jar (downloaded by ArchaicLib), never from ours.
 */
@Mod(modid = Reference.MOD_ID, name = Reference.MOD_NAME, version = Reference.VERSION, acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:archaiclib@[2.6.64,)")
public class AnomalyMod {
    public static final String MODID = Reference.MOD_ID;
    public static final String ORIGINAL_NAME = "anomaly_rephased-2.0.0b32-forge-1.20.1.jar - The Anomaly Rephased 2.0.0b32 for 1.20.1 (by Clorofite)";
    public static final String ORIGINAL_URL = "https://modrinth.com/mod/the-anomaly-rephased/version/2.0.0b32";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @Mod.Instance(MODID)
    public static AnomalyMod instance;

    @SidedProxy(clientSide = "com.electrifiedded.anomaly_rephased.client.ClientProxy", serverSide = "com.electrifiedded.anomaly_rephased.CommonProxy")
    public static CommonProxy proxy;

    public AnomalyMod() {
        OriginalModAssets.require(MODID, MODID, ORIGINAL_NAME, ORIGINAL_URL, MODID);
        // the unlit torch blocks keep the original block textures
        OriginalModAssets.alias(MODID, "textures/blocks/unlit_torch.png", "textures/block/unlit_torch.png");
        OriginalModAssets.alias(MODID, "textures/blocks/torch.png", "textures/block/torch.png");
    }

    static int id;

    static void entity(Class<? extends EntityLiving> c, String name, int weight, boolean enabled, EnumCreatureType type, ModernSpawns.Rule rule, Object mod) {
        EntityRegistry.registerModEntity(new ResourceLocation(MODID, name), c, MODID + "." + name, id++, mod, 128, 3, true, 0x101010, 0x400000);
        ModernSpawns.rule(c, rule);
        pending.add(new Object[]{c, weight, type});
    }

    static final java.util.List<Object[]> pending = new java.util.ArrayList<>();

    @EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        LegacyModSounds.autoRegister(MODID);
        AnomalyContent.preInit();
        MinecraftForge.EVENT_BUS.register(AnomalyContent.class);
        MinecraftForge.EVENT_BUS.register(new AnomalyDirector());
        EnumCreatureType M = EnumCreatureType.MONSTER;
        // names/ids and the natural spawn conditions of the *NaturalSpawn procedures; weights of the biome modifiers
        entity(EntityAShadow.class, "a_shadow", 997, AnomalyConfig.anomaly_shadow, M, (w, p, en) -> EntityAShadow.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAHuntShadow.class, "a_hunt_shadow", 1000, AnomalyConfig.anomaly_hunt_shadow, M, (w, p, en) -> EntityAHuntShadow.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAHaunt.class, "a_haunt", 990, AnomalyConfig.anomaly_haunt, M, (w, p, en) -> EntityAHaunt.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAFind.class, "a_find", 975, AnomalyConfig.anomaly_find, M, (w, p, en) -> EntityAFind.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAPeek.class, "a_peek", 990, AnomalyConfig.anomaly_peek, M, (w, p, en) -> EntityAPeek.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityALook.class, "a_look", 945, AnomalyConfig.anomaly_look, M, (w, p, en) -> EntityALook.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAHunt.class, "a_hunt", 1000, AnomalyConfig.anomaly_hunt, M, (w, p, en) -> EntityAHunt.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAChase.class, "a_chase", 970, AnomalyConfig.anomaly_chase, M, (w, p, en) -> EntityAChase.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAFool.class, "a_fool", 990, AnomalyConfig.anomaly_fool, M, (w, p, en) -> EntityAFool.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAStatue.class, "a_statue", 500, AnomalyConfig.anomaly_statue, EnumCreatureType.AMBIENT, (w, p, en) -> EntityAStatue.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAStatueAlt.class, "a_statue_alt", 1000, AnomalyConfig.anomaly_statue, M, (w, p, en) -> EntityAStatue.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityADarkness.class, "a_darkness", 975, AnomalyConfig.anomaly_darkness, M, (w, p, en) -> EntityADarkness.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityACow.class, "a_cow", 400, AnomalyConfig.anomaly_cow, M, (w, p, en) -> EntityACow.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityASpectator.class, "a_spectator", 995, AnomalyConfig.anomaly_spectator, M, (w, p, en) -> EntityASpectator.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        entity(EntityAHappy.class, "a_happy", 990, AnomalyConfig.anomaly_happy, M, (w, p, en) -> EntityAHappy.canSpawn(w, p.getX(), p.getY(), p.getZ()), this);
        proxy.preInit();
    }

    @EventHandler
    @SuppressWarnings("unchecked")
    public void init(FMLInitializationEvent e) {
        for (Object[] o : pending)
            LegacySpawns.add((Class<? extends EntityLiving>) o[0], (Integer) o[1], 1, 1, (EnumCreatureType) o[2], LegacySpawns.biomes(b -> true));
        proxy.init();
    }

    @EventHandler
    public void serverStarting(FMLServerStartingEvent e) {
        e.registerServerCommand(new CommandAnomaly());
        e.registerServerCommand(new CommandAnomaly.Wsserver());
    }
}

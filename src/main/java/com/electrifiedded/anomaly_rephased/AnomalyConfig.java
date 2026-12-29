package com.electrifiedded.anomaly_rephased;

import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** anomaly.toml + anomaly_client.toml of the original as one Forge config (same keys and defaults). */
@Config(modid = AnomalyMod.MODID)
@Mod.EventBusSubscriber(modid = AnomalyMod.MODID)
public final class AnomalyConfig {
    // ---- client ----
    @Config.Comment("Determines if a heartbeat sound is played when near certain anomalies.")
    public static boolean heartbeat = true;
    @Config.Comment("Anxiety post effect (phosphor shader). Turn off if you are sensitive to flicker.")
    public static boolean anxiety = true;
    @Config.Comment("Displays a warning when entering the world for the first time.")
    public static boolean warning = true;

    // ---- spawning ----
    public static boolean anomaly_shadow = true;
    public static boolean anomaly_hunt_shadow = true;
    public static boolean anomaly_haunt = true;
    public static boolean anomaly_find = true;
    public static boolean anomaly_peek = true;
    public static boolean anomaly_look = true;
    public static boolean anomaly_hunt = true;
    public static boolean anomaly_chase = true;
    public static boolean anomaly_fool = true;
    public static boolean anomaly_statue = true;
    public static boolean anomaly_darkness = true;
    public static boolean anomaly_cow = true;
    public static boolean anomaly_spectator = true;
    public static boolean anomaly_happy = true;
    @Config.Comment("Minimum cooldown (ticks) between two anomaly encounters")
    public static double min_spawn_cooldown = 300.0;
    @Config.Comment("Maximum cooldown (ticks) between two anomaly encounters")
    public static double max_spawn_cooldown = 1200.0;
    public static boolean overworld_spawning = true;
    public static boolean nether_spawning = true;
    public static boolean end_spawning = true;

    // ---- events ----
    @Config.Comment("Sleep events (knocks on the door, poison) - they also raise the phase")
    public static boolean sleep_events = true;
    @Config.Comment("If disabled, no events will occur during night (e.g. red eye moon event).")
    public static boolean night_events = true;
    public static double night_event_chance = 0.05;
    @Config.Comment("The number of days it takes for the anomaly to reach phase 1.")
    public static double start_time = 7.0;
    @Config.Comment("The maximum phase the mod can reach.")
    public static double max_phase = 100.0;
    @Config.Comment("Determines if the totem crashes the game when deathmode is activated.")
    public static boolean totem_crash = true;
    public static double probability_multiplier = 1.0;
    @Config.Comment("Improves behaviour on moody lighting / true darkness.")
    public static boolean true_darkness_compat = false;
    @Config.Comment("Give every new player a totem")
    public static boolean grant_totem = true;

    private AnomalyConfig() {}

    @SubscribeEvent
    public static void changed(ConfigChangedEvent.OnConfigChangedEvent e) {
        if (AnomalyMod.MODID.equals(e.getModID())) ConfigManager.sync(AnomalyMod.MODID, Config.Type.INSTANCE);
    }
}

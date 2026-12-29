package com.electrifiedded.anomaly_rephased;

import com.electrifiedded.archaiclib.modern.data.ModernVars;
import com.electrifiedded.archaiclib.modern.data.PlayerVars;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

import java.util.Collections;
import java.util.List;

/** /anomaly start | set_phase | set_sleep_event_probability | warn_spawn | the getters of the original, plus /wsserver (the Limbo easter egg) */
public class CommandAnomaly extends CommandBase {
    static final String[] GET = {"can_finish", "can_see_anomaly", "get_event", "has_spawned", "init_config", "no_sleep_event", "phase", "player_count",
            "players_looking", "players_sleeping", "sleep_event", "sleep_event_probability", "sleep_paralysis", "start_time", "encounter_cooldown"};

    @Override public String getName() { return "anomaly"; }
    @Override public String getUsage(ICommandSender s) { return "/anomaly start | set_phase <0-6> | set_sleep_event_probability <v> | warn_spawn | <" + String.join("|", GET) + ">"; }
    @Override public int getRequiredPermissionLevel() { return 2; }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender s, String[] a, BlockPos pos) {
        if (a.length != 1) return Collections.emptyList();
        String[] all = new String[GET.length + 4];
        all[0] = "start"; all[1] = "set_phase"; all[2] = "set_sleep_event_probability"; all[3] = "warn_spawn";
        System.arraycopy(GET, 0, all, 4, GET.length);
        return getListOfStringsMatchingLastWord(a, all);
    }

    static void msg(ICommandSender s, String t) { s.sendMessage(new TextComponentString(t)); }

    @Override
    public void execute(MinecraftServer server, ICommandSender s, String[] a) throws CommandException {
        if (a.length == 0) throw new WrongUsageException(getUsage(s));
        World w = server.getWorld(0);
        ModernVars m = A.map(w);
        switch (a[0]) {
            case "start": m.setDouble("Phase", 1); msg(s, "The anomalies have started (phase 1)"); return;
            case "set_phase":
                if (a.length < 2) throw new WrongUsageException(getUsage(s));
                m.setDouble("Phase", parseDouble(a[1], 0, 6)); msg(s, "Phase set to " + (int) m.getDouble("Phase")); return;
            case "set_sleep_event_probability":
                if (a.length < 2) throw new WrongUsageException(getUsage(s));
                m.setDouble("SleepEventProbability", parseDouble(a[1])); msg(s, "Sleep event probability set to " + m.getDouble("SleepEventProbability")); return;
            case "warn_spawn": {
                boolean v = !m.getBool("WarnSpawn");
                m.setBool("WarnSpawn", v);
                msg(s, "Spawn warnings are now set to: " + v);
                return;
            }
            case "can_finish": msg(s, "" + m.getBool("EventCanFinish")); return;
            case "can_see_anomaly": {
                EntityPlayer p = getCommandSenderAsPlayer(s);
                msg(s, "" + PlayerVars.of(p, AnomalyMod.MODID).getBool("CanPlayerSeeAnomaly")); return;
            }
            case "get_event": msg(s, "" + (int) m.getDouble("Event")); return;
            case "has_spawned": msg(s, "" + A.hasSpawned(s.getEntityWorld())); return;
            case "init_config": msg(s, "" + m.getBool("InitConfig")); return;
            case "no_sleep_event": msg(s, "" + m.getBool("NoSleepEvent")); return;
            case "phase": msg(s, "" + (int) m.getDouble("Phase")); return;
            case "player_count": msg(s, "" + w.playerEntities.size()); return;
            case "players_looking": msg(s, "" + A.seeing(w)); return;
            case "players_sleeping": { int n = 0; for (EntityPlayer p : w.playerEntities) if (p.isPlayerSleeping()) n++; msg(s, "" + n); return; }
            case "sleep_event": msg(s, "" + m.getBool("SleepEvent")); return;
            case "sleep_event_probability": msg(s, "" + m.getDouble("SleepEventProbability")); return;
            case "sleep_paralysis": msg(s, "" + m.getBool("SleepParalysis")); return;
            case "start_time": msg(s, "" + AnomalyConfig.start_time); return;
            case "encounter_cooldown": msg(s, "" + (int) m.getDouble("EncounterCooldown")); return;
            default: throw new WrongUsageException(getUsage(s));
        }
    }

    /** /wsserver ... opens the Limbo terminal for the sender */
    public static class Wsserver extends CommandBase {
        @Override public String getName() { return "wsserver"; }
        @Override public String getUsage(ICommandSender s) { return "/wsserver <anything>"; }
        @Override public int getRequiredPermissionLevel() { return 0; }
        @Override
        public void execute(MinecraftServer server, ICommandSender s, String[] a) throws CommandException {
            if (!(s instanceof EntityPlayer)) return;
            AnomalyMod.proxy.openLimbo();
        }
    }
}

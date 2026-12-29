package com.electrifiedded.anomaly_rephased;

import com.electrifiedded.anomaly_rephased.entity.*;
import com.electrifiedded.archaiclib.modern.data.ModernVars;
import com.electrifiedded.archaiclib.modern.data.PlayerVars;
import com.electrifiedded.archaiclib.modern.entity.ModernMobs;
import com.electrifiedded.archaiclib.modern.potion.ModernEffects;
import com.electrifiedded.archaiclib.modern.util.ServerWork;
import com.electrifiedded.archaiclib.modern.world.ModernWorld;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.SPacketSoundEffect;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * The global procedures of the original (EnterWorld, WorldLoaded, WorldTick, EntityTick, PlayerCanSeeAnomaly, the sleep and night events,
 * the totem's deathmode ...) as event handlers. State lives in {@link A}.
 */
public class AnomalyDirector {
    static final String NS = AnomalyMod.MODID;

    // ------------------------------------------------------------------ WorldLoaded
    @SubscribeEvent
    public void load(WorldEvent.Load e) {
        World w = e.getWorld();
        if (w.isRemote) return;
        A.setSpawned(w, false);
        if (w.provider.getDimension() != 0) return;
        ModernVars m = A.map(w);
        m.setBool("Reset", true);
        m.setDouble("EncounterCooldown", A.rnd((int) AnomalyConfig.min_spawn_cooldown, (int) AnomalyConfig.max_spawn_cooldown));
        if (m.getDouble("Phase") > 6 || m.getDouble("Phase") > AnomalyConfig.max_phase) m.setDouble("Phase", 6);
        ServerWork.later(20, () -> m.setBool("Reset", false));
        if (!m.getBool("InitConfig")) {
            m.setBool("InitConfig", true);
            m.setDouble("Phase", 0);
        }
        A.sleepLock = m.getBool("SleepEvent") || m.getDouble("Event") != 0;
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload e) { if (!e.getWorld().isRemote && e.getWorld().provider.getDimension() == 0) A.clearAll(); }

    // ------------------------------------------------------------------ EnterWorld
    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        EntityPlayer p = e.player;
        if (p.world.isRemote) return;
        p.getEntityData().setBoolean("getMove", false);
        PlayerVars.Vars v = PlayerVars.of(p, NS);
        if (v.getBool("Warned")) return;
        if (AnomalyConfig.warning) {
            p.sendStatusMessage(new TextComponentString("§e⚠WARNING⚠"), false);
            p.sendStatusMessage(new TextComponentString("§6This mod contains effects that may be harmful to people with sensitive vision. If that's the case, find this file and open it:"), false);
            p.sendStatusMessage(new TextComponentString("(Your minecraft folder)\\config\\anomaly_rephased.cfg"), false);
            p.sendStatusMessage(new TextComponentString("§6In the client section, set: anxiety = false, and restart the game."), false);
        }
        if (AnomalyConfig.grant_totem) {
            ItemStack t = new ItemStack(AnomalyContent.TOTEM);
            if (!p.inventory.addItemStackToInventory(t)) p.dropItem(t, false);
        }
        v.setBool("Warned", true);
    }

    // ------------------------------------------------------------------ WorldTick (overworld carries the global counters)
    @SubscribeEvent
    public void worldTick(TickEvent.WorldTickEvent e) {
        World w = e.world;
        if (w.isRemote) return;
        if (e.phase == TickEvent.Phase.START) {
            if (A.sleepLock) holdSleepTimer(w);
            return;
        }
        if (w.provider.getDimension() != 0) return;
        ModernVars m = A.map(w);
        if (A.isDay(w)) {
            if (m.getBool("NoSleepEvent")) {
                m.setBool("NoSleepEvent", false);
                m.setBool("SleepEvent", false);
                m.setBool("SleepParalysis", false);
            }
            if (m.getBool("EventCanFinish") && m.getDouble("Event") != 0) {
                m.setBool("EventCanFinish", false);
                w.getGameRules().setOrCreateGameRule("doMobSpawning", "true");
                A.sleepLock = false;
                m.setDouble("Event", 0);
            }
        } else if (m.getDouble("Event") != 0) m.setBool("EventCanFinish", true);
        if (m.getDouble("EncounterCooldown") > 0) m.add("EncounterCooldown", -1);
        if (w.getTotalWorldTime() % 40 == 0) syncAndRepair(w, m);
    }

    /** playersSleepingPercentage 110: nobody can sleep the night away while an event runs */
    static void holdSleepTimer(World w) {
        for (EntityPlayer p : w.playerEntities) {
            if (!p.isPlayerSleeping()) continue;
            try { ReflectionHelper.setPrivateValue(EntityPlayer.class, p, 50, "sleepTimer", "field_71076_b"); } catch (Throwable t) { A.sleepLock = false; }
        }
    }

    /** HasAnomalySpawned must not stay set once the anomaly is gone (chunk unloaded, removed by a command ...); Event goes to the clients */
    void syncAndRepair(World w, ModernVars m) {
        if (A.hasSpawned(w) && w.getEntities(EntityAnomaly.class, x -> !x.isDead).isEmpty()) { A.setSpawned(w, false); A.clearSeeing(w); }
        double ev = m.getDouble("Event");
        for (EntityPlayer p : w.playerEntities) PlayerVars.of(p, NS).set("Event", ev);
    }

    // ------------------------------------------------------------------ EntityTick (night events, animals staring)
    @SubscribeEvent
    public void livingTick(LivingEvent.LivingUpdateEvent e) {
        EntityLivingBase en = e.getEntityLiving();
        World w = en.world;
        if (w.isRemote || en instanceof EntityPlayer || en instanceof EntityAnomaly || en instanceof EntityAStatue) return;
        double ev = A.event(w);
        if (ev == 1) {
            if (A.player(en, 35) != null) {
                if (en instanceof EntityLiving) ((EntityLiving) en).getNavigator().clearPath();
                en.motionX = 0; en.motionY = Math.min(en.motionY, 0); en.motionZ = 0;
                en.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 20, 200, false, false));
                en.addPotionEffect(new PotionEffect(MobEffects.WEAKNESS, 20, 200, false, false));
                en.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 20, 250, false, false));
                EntityPlayer p = A.player(en, 35);
                ModernMobs.lookAt(en, p.posX, p.posY + 1.6, p.posZ);
            }
            en.fallDistance = 0;
        }
        if (ev == 0 && en instanceof EntityAnimal && en.getEntityData().getInteger("gaze") > 0) {
            en.getEntityData().setInteger("gaze", en.getEntityData().getInteger("gaze") - 1);
            EntityPlayer p = A.player(en, 100);
            if (p != null) ModernMobs.lookAt(en, p.posX, p.posY + 1.6, p.posZ);
        } else if (ev == 0 && en instanceof EntityAnimal && en.ticksExisted % 20 == 0 && Math.random() < 0.001 * 20 && A.player(en, 100) != null) {
            en.getEntityData().setInteger("gaze", 20);
        }
    }

    // ------------------------------------------------------------------ PlayerCanSeeAnomaly
    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side.isClient()) return;
        EntityPlayer p = e.player;
        World w = p.world;
        PlayerVars.Vars v = PlayerVars.of(p, NS);
        double mx = p.posX - p.lastTickPosX, mz = p.posZ - p.lastTickPosZ;
        p.getEntityData().setBoolean("moving", mx * mx + mz * mz > 1.0E-6);
        EntityAnomaly anomaly = findAnomaly(w);
        if (anomaly != null) {
            if (p.canEntityBeSeen(anomaly) && facing(p, anomaly)) {
                if (!v.getBool("CanPlayerSeeAnomaly") && p.isEntityAlive()) v.setBool("CanPlayerSeeAnomaly", true);
            } else if (v.getBool("CanPlayerSeeAnomaly")) v.setBool("CanPlayerSeeAnomaly", false);
            if (p.canEntityBeSeen(anomaly)) heartbeat(p, anomaly);
        } else if (v.getBool("CanPlayerSeeAnomaly")) v.setBool("CanPlayerSeeAnomaly", false);
        if (A.hasSpawned(w)) {
            double hb = p.getEntityData().getDouble("heartbeat");
            if (AnomalyConfig.heartbeat && hb > 0) p.getEntityData().setDouble("heartbeat", hb - 1);
        } else if (v.getBool("CanPlayerSeeAnomaly")) v.setBool("CanPlayerSeeAnomaly", false);
    }

    static boolean facing(EntityPlayer p, Entity a) {
        switch (p.getHorizontalFacing()) {
            case NORTH: return a.posZ < p.posZ;
            case SOUTH: return a.posZ > p.posZ;
            case WEST: return a.posX < p.posX;
            case EAST: return a.posX > p.posX;
            default: return false;
        }
    }

    /** the entity MapVariables.AnomalyUUID points to */
    static EntityAnomaly findAnomaly(World w) {
        String id = A.map(w).getString("AnomalyUUID");
        if (id.isEmpty() || !(w instanceof WorldServer)) return null;
        try {
            Entity en = ((WorldServer) w).getEntityFromUuid(java.util.UUID.fromString(id));
            return en instanceof EntityAnomaly && !en.isDead ? (EntityAnomaly) en : null;
        } catch (IllegalArgumentException ex) { return null; }
    }

    /** toggle_heartbeat tag: chase, fool, hunt, look. The original plays it with Level.playLocalSound, which does nothing on a server - done properly here. */
    void heartbeat(EntityPlayer p, EntityAnomaly a) {
        boolean tagged = a instanceof EntityAChase || a instanceof EntityAFool || a instanceof EntityALook || a.getClass() == EntityAHunt.class;
        if (!tagged || !AnomalyConfig.heartbeat || p.getEntityData().getDouble("heartbeat") > 0 || !(p instanceof EntityPlayerMP)) return;
        double dist = p.getDistance(a);
        net.minecraft.util.SoundEvent s = net.minecraft.util.SoundEvent.REGISTRY.getObject(new net.minecraft.util.ResourceLocation(NS, "heartbeat"));
        if (s != null) ((EntityPlayerMP) p).connection.sendPacket(new SPacketSoundEffect(s, SoundCategory.PLAYERS, p.posX, p.posY, p.posZ, (float) (1.0 / Math.max(dist, 1) * 4.0), 1f));
        p.getEntityData().setDouble("heartbeat", 2.0 * dist);
    }

    // ------------------------------------------------------------------ spawn warning
    public static void warnSpawn(EntityAnomaly a) {
        World w = a.world;
        if (!A.map(w).getBool("WarnSpawn") || w.getMinecraftServer() == null) return;
        String name = net.minecraft.entity.EntityList.getKey(a) == null ? "?" : net.minecraft.entity.EntityList.getKey(a).toString();
        w.getMinecraftServer().getPlayerList().sendMessage(new TextComponentString("Anomaly has spawned (" + a.posX + "," + a.posY + "," + a.posZ + ") " + name));
        ServerWork.later(20, () -> {
            for (EntityAnomaly o : w.getEntitiesWithinAABB(EntityAnomaly.class, a.getEntityBoundingBox().grow(4)))
                o.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 100, 1, false, false));
        });
    }

    // ------------------------------------------------------------------ doors remembered for the knock events
    @SubscribeEvent
    public void rightClick(PlayerInteractEvent.RightClickBlock e) {
        World w = e.getWorld();
        if (w.isRemote || e.getHand() != net.minecraft.util.EnumHand.MAIN_HAND) return;
        net.minecraft.block.Block b = w.getBlockState(e.getPos()).getBlock();
        if (b instanceof BlockDoor || b instanceof BlockTrapDoor) {
            net.minecraft.nbt.NBTTagCompound d = e.getEntityPlayer().getEntityData();
            d.setDouble("DoorX", e.getPos().getX()); d.setDouble("DoorY", e.getPos().getY()); d.setDouble("DoorZ", e.getPos().getZ());
        }
    }

    // ------------------------------------------------------------------ dimension change: Reset for a second
    @SubscribeEvent
    public void travel(EntityTravelToDimensionEvent e) {
        World w = e.getEntity().world;
        if (w.isRemote) return;
        ModernVars m = A.map(w);
        m.setBool("Reset", true);
        A.setSpawned(w, false);
        ServerWork.later(20, () -> m.setBool("Reset", false));
    }

    // ------------------------------------------------------------------ sleep
    static int sleeping(World w) { int n = 0; for (EntityPlayer p : w.playerEntities) if (p.isPlayerSleeping()) n++; return n; }

    @SubscribeEvent
    public void sleep(PlayerSleepInBedEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        World w = p.world;
        if (w.isRemote) return;
        BlockPos bed = e.getPos();
        p.getEntityData().setDouble("BedX", bed.getX()); p.getEntityData().setDouble("BedY", bed.getY()); p.getEntityData().setDouble("BedZ", bed.getZ());
        ServerWork.later(15, () -> {
            ModernVars m = A.map(w);
            if (m.getDouble("Phase") >= 1 && !m.getBool("NoSleepEvent") && !A.isDay(w) && sleeping(w) == w.playerEntities.size()
                    && !m.getBool("SleepEvent") && m.getDouble("SleepEventProbability") > 3.5) {
                if (Math.random() < Math.min(10.0, Math.max(m.getDouble("SleepEventProbability"), 0.0)) / 11.0) {
                    if (AnomalyConfig.sleep_events) {
                        ServerWork.later(20, () -> {
                            if (sleeping(w) == w.playerEntities.size()) startSleepEvent(w, p);
                            else m.setBool("NoSleepEvent", true);
                        });
                    } else m.add("Phase", 1);
                } else m.setBool("NoSleepEvent", true);
            }
        });
    }

    @SubscribeEvent
    public void wake(PlayerWakeUpEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        World w = p.world;
        if (w.isRemote) return;
        ModernVars m = A.map(w);
        if (m.getBool("SleepEvent")) {
            if (m.getBool("SleepParalysis")) {
                ServerWork.later(1, () -> {
                    BlockPos bed = new BlockPos(p.getEntityData().getDouble("BedX"), p.getEntityData().getDouble("BedY"), p.getEntityData().getDouble("BedZ"));
                    if (!p.isPlayerSleeping() && p.isEntityAlive()) p.trySleep(bed);
                });
            } else {
                ServerWork.later(40, () -> { if (A.isDay(w)) { m.setBool("SleepEvent", false); m.setBool("NoSleepEvent", false); } });
            }
        } else {
            ServerWork.later(40, () -> { if (A.isDay(w)) m.add("SleepEventProbability", 0.08); });
        }
        if (m.getDouble("Phase") == 0 && w.getWorldTime() > AnomalyConfig.start_time * 24000.0) {
            m.setDouble("Phase", 1);
            if (m.getBool("WarnSpawn") && w.getMinecraftServer() != null)
                w.getMinecraftServer().getPlayerList().sendMessage(new TextComponentString("Phase 0 --> Phase 1"));
        }
        if (m.getDouble("Phase") > 6 || m.getDouble("Phase") > AnomalyConfig.max_phase) m.setDouble("Phase", 6);
    }

    /** StartSleepEvent -> SleepEvent1/2/3 */
    public static void startSleepEvent(World w, EntityPlayer p) {
        ModernVars m = A.map(w);
        m.setBool("SleepEvent", true);
        m.setBool("NoSleepEvent", true);
        A.sleepLock = true;
        m.setBool("SleepParalysis", true);
        double ph = m.getDouble("Phase");
        double dx = p.getEntityData().getDouble("DoorX"), dy = p.getEntityData().getDouble("DoorY"), dz = p.getEntityData().getDouble("DoorZ");
        BlockPos door = new BlockPos(dx, dy, dz);
        if (ph == 1) {
            ServerWork.later(A.rnd(100, 140), () -> {
                if (!open(w, door)) A.soundAt(w, dx, dy, dz, "door_knock", SoundCategory.NEUTRAL, 1f, 1f);
                endSleepEvent(w);
            });
        } else if (ph == 2) {
            ServerWork.later(A.rnd(100, 140), () -> {
                if (open(w, door)) { endSleepEvent(w); return; }
                A.soundAt(w, dx, dy, dz, "door_knock", SoundCategory.NEUTRAL, 1f, 1f);
                ServerWork.later(A.rnd(100, 140), () -> {
                    if (open(w, door)) { endSleepEvent(w); return; }
                    A.soundAt(w, dx, dy, dz, "door_knockfast", SoundCategory.NEUTRAL, 1f, 1f);
                    ServerWork.later(A.rnd(100, 140), () -> {
                        if (open(w, door)) { endSleepEvent(w); return; }
                        A.soundAt(w, dx, dy, dz, "minecraft:entity.zombie.break_door_wood", SoundCategory.NEUTRAL, 1f, 1f);
                        net.minecraft.block.state.IBlockState s = w.getBlockState(door);
                        if (s.getBlock() instanceof BlockDoor) BlockDoor.class.cast(s.getBlock()).toggleDoor(w, door, true);
                        else if (s.getBlock() instanceof BlockTrapDoor) w.setBlockState(door, s.withProperty(BlockTrapDoor.OPEN, true), 3);
                        m.setBool("SpecialEventDone", true);
                        endSleepEvent(w);
                    });
                });
            });
        } else {
            ServerWork.later(A.rnd(80, 120), () -> {
                p.addPotionEffect(new PotionEffect(MobEffects.POISON, 200, 0, false, false));
                ServerWork.later(200, () -> endSleepEvent(w));
            });
        }
    }

    static boolean open(World w, BlockPos p) {
        net.minecraft.block.state.IBlockState s = w.getBlockState(p);
        if (s.getBlock() instanceof BlockDoor) return BlockDoor.isOpen(w, p);
        if (s.getBlock() instanceof BlockTrapDoor) return s.getValue(BlockTrapDoor.OPEN);
        return false;
    }

    /** SleepEventEnd */
    public static void endSleepEvent(World w) {
        ModernVars m = A.map(w);
        m.setBool("SleepEvent", false);
        m.setBool("SleepParalysis", false);
        ServerWork.later(200, () -> { if (m.getDouble("Event") == 0) A.sleepLock = false; });
        if (m.getDouble("Phase") < 6 || m.getDouble("Phase") < AnomalyConfig.max_phase) m.add("Phase", 1);
        m.setDouble("SleepEventProbability", 0);
    }

    // ------------------------------------------------------------------ the totem
    /** YouHaveMetWithATerribleFateHaventYou */
    public static void deathMode(World w) {
        ModernVars m = A.map(w);
        if (m.getBool("DeathMode")) return;
        for (EntityPlayer p : new ArrayList<>(w.playerEntities)) {
            InventoryPlayer inv = p.inventory;
            for (int i = 0; i < inv.getSizeInventory(); i++) if (inv.getStackInSlot(i).getItem() == AnomalyContent.TOTEM) inv.setInventorySlotContents(i, ItemStack.EMPTY);
            A.soundAt(w, p.posX, p.posY, p.posZ, "a_warning", SoundCategory.NEUTRAL, 1f, 1f);
            p.addPotionEffect(new PotionEffect(ModernEffects.DARKNESS, 280, 1, false, false));
            p.addPotionEffect(new PotionEffect(AnomalyContent.ANTI_ESCAPE, 280, 1, false, false));
            p.addPotionEffect(new PotionEffect(AnomalyContent.ANXIETY, 280, 1, false, false));
            ServerWork.later(40, () -> {
                w.setWorldTime(18000L);
                A.soundAt(w, p.posX, p.posY, p.posZ, "a_chase", SoundCategory.NEUTRAL, 1f, 1f);
                p.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 240, 0, false, false));
                p.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 240, 100, false, false));
                p.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 240, 128, false, false));
                m.setDouble("Phase", 1);
                m.setDouble("EncounterCooldown", 0);
                m.setBool("DeathMode", true);
                ServerWork.later(160, () -> {
                    p.addPotionEffect(new PotionEffect(AnomalyContent.HALLUCINATIONS, 40, 0, false, false));
                    message(w, p, 0);
                });
                ServerWork.later(190, () -> {
                    A.soundAt(w, p.posX, p.posY, p.posZ, "a_jumpscare2", SoundCategory.NEUTRAL, 5f, 1f);
                    p.addPotionEffect(new PotionEffect(AnomalyContent.JUMPSCARE, 10, AnomalyConfig.totem_crash ? 1 : 0, false, false));
                    p.closeScreen();
                    w.setWorldTime(0L);
                });
            });
        }
    }

    /** the timedLoop: 25 times every 2 ticks the disappear sound and the line in the chat */
    static void message(World w, EntityPlayer p, int i) {
        A.soundAt(w, p.posX, p.posY, p.posZ, "a_dissapear", SoundCategory.NEUTRAL, 5f, 1f);
        p.sendStatusMessage(new TextComponentString("You have met with a terrible fate, haven't you?"), false);
        if (i + 1 < 25) ServerWork.later(2, () -> message(w, p, i + 1));
    }
}

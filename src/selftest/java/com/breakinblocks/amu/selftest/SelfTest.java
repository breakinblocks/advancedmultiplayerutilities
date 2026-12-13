package com.breakinblocks.amu.selftest;

import com.breakinblocks.amu.backup.InventoryBackups;
import com.breakinblocks.amu.backup.InventorySnapshot;
import com.breakinblocks.amu.config.AMUConfig;
import com.breakinblocks.amu.data.Kit;
import com.breakinblocks.amu.data.KitManager;
import com.breakinblocks.amu.data.PlayerData;
import com.breakinblocks.amu.data.PlayerDataStore;
import com.breakinblocks.amu.data.WorldData;
import com.breakinblocks.amu.moderation.FreezeManager;
import com.breakinblocks.amu.moderation.VanishManager;
import com.breakinblocks.amu.teleport.TeleportRequests;
import com.breakinblocks.amu.util.NbtFiles;
import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class SelfTest {
    private static final Logger LOGGER = LogManager.getLogger("amu-selftest");
    private static final List<Runnable> STEPS = new ArrayList<>();
    private static final List<String> FAILURES = new ArrayList<>();
    private static MinecraftServer server;
    private static WorldServer world;
    private static EntityPlayerMP admin;
    private static EntityPlayerMP player2;
    private static EntityPlayerMP player3;
    private static int index;
    private static int waitTicks;
    private static int passed;
    private static boolean finished;

    private interface Check {
        void run() throws Exception;
    }

    public static void start() {
        server = FMLCommonHandler.instance().getMinecraftServerInstance();
        world = server.getWorld(0);
        script();
        LOGGER.info("AMU self test starting on {} with {} steps", server.getMinecraftVersion(), STEPS.size());
        MinecraftForge.EVENT_BUS.register(new SelfTest());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || finished) {
            return;
        }
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }
        if (index >= STEPS.size()) {
            finish();
            return;
        }
        STEPS.get(index++).run();
    }

    private static void finish() {
        finished = true;
        LOGGER.info("==================================================");
        LOGGER.info("AMU SELFTEST RESULT: {} passed, {} failed", passed, FAILURES.size());
        for (String failure : FAILURES) {
            LOGGER.error("  FAIL {}", failure);
        }
        LOGGER.info("==================================================");
        server.initiateShutdown();
    }

    private static void step(String name, Check check) {
        STEPS.add(() -> {
            try {
                check.run();
            } catch (Throwable t) {
                fail(name + " threw " + t, t);
            }
        });
    }

    private static void wait(int ticks) {
        STEPS.add(() -> waitTicks = ticks);
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            LOGGER.info("PASS {}", name);
        } else {
            fail(name, null);
        }
    }

    private static void fail(String name, Throwable t) {
        FAILURES.add(name);
        if (t != null) {
            LOGGER.error("FAIL {}", name, t);
        } else {
            LOGGER.error("FAIL {}", name);
        }
    }

    private static TestConnection connection(EntityPlayerMP player) {
        return (TestConnection) player.connection.netManager;
    }

    private static EntityPlayerMP join(String name, boolean op) {
        GameProfile profile = new GameProfile(
                UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)), name);
        if (op) {
            server.getPlayerList().addOp(profile);
        }
        EntityPlayerMP player = new EntityPlayerMP(server, world, profile, new PlayerInteractionManager(world));
        TestConnection connection = new TestConnection();
        NetHandlerPlayServer handler = new NetHandlerPlayServer(server, connection, player);
        server.getPlayerList().initializeConnectionToPlayer(connection, player, handler);
        return player;
    }

    private static List<String> run(EntityPlayerMP player, String command) {
        TestConnection connection = connection(player);
        int start = connection.chat.size();
        server.getCommandManager().executeCommand(player, command);
        List<String> out = new ArrayList<>(connection.chat.subList(start, connection.chat.size()));
        LOGGER.info("  {} > /{} -> {}", player.getName(), command, out);
        return out;
    }

    private static int mark(EntityPlayerMP player) {
        return connection(player).chat.size();
    }

    private static List<String> since(EntityPlayerMP player, int mark) {
        List<String> chat = connection(player).chat;
        return new ArrayList<>(chat.subList(Math.min(mark, chat.size()), chat.size()));
    }

    private static boolean any(List<String> lines, String needle) {
        for (String line : lines) {
            if (line.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static String lastWindow(EntityPlayerMP player) {
        List<String> windows = connection(player).windows;
        return windows.isEmpty() ? "" : windows.get(windows.size() - 1);
    }

    private static void place(EntityPlayerMP player, int x, int z) {
        int y = world.getHeight(new BlockPos(x, 0, z)).getY();
        player.setPositionAndUpdate(x + 0.5D, y, z + 0.5D);
    }

    private static boolean near(EntityPlayerMP player, int x, int z, double tolerance) {
        return Math.abs(player.posX - (x + 0.5D)) <= tolerance && Math.abs(player.posZ - (z + 0.5D)) <= tolerance;
    }

    private static PlayerData data(EntityPlayerMP player) {
        return PlayerDataStore.get(player.getUniqueID())
                .orElseThrow(() -> new IllegalStateException("No player data for " + player.getName()));
    }

    private static int count(EntityPlayerMP player, Item item) {
        int total = 0;
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack.getItem() == item) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void script() {
        step("join players", () -> {
            admin = join("AMUTester", true);
            int mark = mark(admin);
            player2 = join("AMUTester2", false);
            check("admin online", server.getPlayerList().getPlayerByUUID(admin.getUniqueID()) == admin);
            check("player2 online", server.getPlayerList().getPlayerByUUID(player2.getUniqueID()) == player2);
            check("admin has op", admin.canUseCommand(2, ""));
            check("player2 has no op", !player2.canUseCommand(2, ""));
            check(
                    "player data created on join",
                    PlayerDataStore.get(admin.getUniqueID()).isPresent()
                            && PlayerDataStore.get(player2.getUniqueID()).isPresent());
            check("first join broadcast", any(since(admin, mark), "Welcome"));
            check("motd sent on join", any(connection(player2).chat, "Welcome to the selftest server, AMUTester2"));
        });
        wait(5);

        step("homes", () -> {
            place(admin, 100, 100);
            check("sethome", any(run(admin, "sethome base"), "Home 'base' set"));
            place(admin, 0, 0);
            run(admin, "home base");
            check("home teleports", near(admin, 100, 100, 1.5D));
            check("listhomes", any(run(admin, "listhomes"), "base"));
            check("delhome", any(run(admin, "delhome base"), "deleted"));
            check("home missing after delete", any(run(admin, "home base"), "Unknown destination"));
        });

        step("warps and back", () -> {
            place(admin, 200, 200);
            check("setwarp", any(run(admin, "setwarp hub"), "Warp 'hub' set"));
            place(player2, 0, 0);
            run(player2, "warp hub");
            check("warp teleports", near(player2, 200, 200, 1.5D));
            check("listwarps", any(run(player2, "listwarps"), "hub"));
            run(player2, "back");
            check("back returns", near(player2, 0, 0, 1.5D));
            check("delwarp", any(run(admin, "delwarp hub"), "deleted"));
        });

        step("spawn", () -> {
            place(player2, 300, 0);
            run(player2, "spawn");
            BlockPos spawn = world.getSpawnPoint();
            check(
                    "spawn teleports",
                    Math.abs(player2.posX - spawn.getX()) < 20 && Math.abs(player2.posZ - spawn.getZ()) < 20);
        });

        step("tpa", () -> {
            place(player2, 0, 0);
            place(admin, 300, 300);
            int mark = mark(admin);
            check("tpa sent", any(run(player2, "tpa AMUTester"), "Teleport request sent"));
            check("tpa notify", any(since(admin, mark), "wants to teleport"));
            Optional<TeleportRequests.Request> request =
                    TeleportRequests.find(player2.getUniqueID(), admin.getUniqueID());
            check("tpa request stored", request.isPresent());
            if (request.isPresent()) {
                run(admin, "tpaccept " + request.get().id());
                check("tpaccept teleports", near(player2, 300, 300, 3.0D));
            }
            check("tptoggle off", any(run(player2, "tptoggle"), "no longer accepting"));
            check("tpa refused when toggled", any(run(admin, "tpa AMUTester2"), "not accepting"));
            check("tptoggle on", any(run(player2, "tptoggle"), "now accepting"));
        });

        step("rtp", () -> {
            place(player2, 0, 0);
            List<String> out = run(player2, "rtp");
            check("rtp finds a location", any(out, "Found a location"));
            double distance = Math.sqrt(player2.posX * player2.posX + player2.posZ * player2.posZ);
            check("rtp moved at least min distance", distance >= 15.0D);
        });

        step("warmup", () -> {
            AMUConfig.get().teleportation.home.warmup = 1;
            place(admin, 400, 400);
            run(admin, "sethome w");
            place(admin, 0, 0);
            check("warmup message", any(run(admin, "home w"), "Teleporting in"));
            check("warmup delays teleport", near(admin, 0, 0, 1.5D));
        });
        wait(30);
        step("warmup completes", () -> {
            check("warmup teleport fired", near(admin, 400, 400, 1.5D));
            place(admin, 0, 0);
            run(admin, "home w");
            place(admin, 10, 10);
        });
        wait(30);
        step("warmup cancelled by movement", () -> {
            check("moving cancels warmup", near(admin, 10, 10, 1.5D));
            AMUConfig.get().teleportation.home.warmup = 0;
            run(admin, "delhome w");
        });

        step("vanilla tp and back", () -> {
            place(admin, 0, 0);
            run(admin, "tp 50 4 50");
            check("vanilla tp moved", near(admin, 50, 50, 1.5D));
            run(admin, "back");
            check("back after vanilla tp", near(admin, 0, 0, 1.5D));
        });

        step("tpx", () -> {
            run(admin, "tpx 0 500 4 500");
            check("tpx teleports", near(admin, 500, 500, 1.5D));
            place(admin, 0, 0);
        });

        step("death point", () -> {
            place(player2, 60, 60);
            MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(player2, DamageSource.OUT_OF_WORLD));
            check("death recorded", data(player2).lastDeath() != null);
            check("deathpoint", any(run(player2, "deathpoint"), "60"));
            place(player2, 0, 0);
            run(player2, "backtodeath");
            check("backtodeath teleports", near(player2, 60, 60, 1.5D));
            place(player2, 0, 0);
        });

        step("cheats", () -> {
            admin.setHealth(5.0F);
            run(admin, "heal");
            check("heal", admin.getHealth() >= admin.getMaxHealth());
            admin.getFoodStats().setFoodLevel(3);
            run(admin, "feed");
            check("feed", admin.getFoodStats().getFoodLevel() >= 20);
            admin.setFire(10);
            run(admin, "extinguish");
            check("extinguish", !admin.isBurning());
            run(admin, "fly");
            check("fly on", admin.capabilities.allowFlying && data(admin).canFly());
            run(admin, "fly");
            check("fly off", !data(admin).canFly());
            run(admin, "god");
            check("god on", admin.capabilities.disableDamage && data(admin).isGod());
            run(admin, "god");
            check("god off", !admin.capabilities.disableDamage);
            check("speed set", any(run(admin, "speed 50"), "50%"));
            check(
                    "speed modifier applied",
                    admin.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED)
                                    .getModifiers()
                                    .size()
                            == 1);
            check("speed cleared", any(run(admin, "speed 0"), "No speed boost"));
        });

        step("hat and clearground", () -> {
            admin.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Blocks.PUMPKIN));
            run(admin, "hat");
            check(
                    "hat swaps",
                    admin.getItemStackFromSlot(EntityEquipmentSlot.HEAD).getItem()
                            == Item.getItemFromBlock(Blocks.PUMPKIN));
            admin.setItemStackToSlot(EntityEquipmentSlot.HEAD, ItemStack.EMPTY);
            EntityItem drop = new EntityItem(world, admin.posX + 2, admin.posY, admin.posZ, new ItemStack(Items.STICK));
            world.spawnEntity(drop);
            check("clearground", any(run(admin, "clearground 10"), "Removed 1"));
            check("dropped item removed", drop.isDead);
        });

        step("inventory guis", () -> {
            run(admin, "invsee AMUTester2");
            check("invsee opens 45 slots", lastWindow(admin).equals("minecraft:container:45"));
            run(admin, "enderchest");
            check("enderchest opens", lastWindow(admin).equals("minecraft:container:27"));
            run(admin, "enderchest AMUTester2");
            check("enderchest of other", lastWindow(admin).equals("minecraft:container:27"));
            run(player2, "trashcan");
            check("trashcan opens", lastWindow(player2).equals("minecraft:container:36"));
            run(admin, "open crafting");
            check("virtual crafting", lastWindow(admin).equals("minecraft:crafting_table:0"));
            run(admin, "open anvil");
            check("virtual anvil", lastWindow(admin).equals("minecraft:anvil:0"));
            run(admin, "open enchanting");
            check("virtual enchanting", lastWindow(admin).equals("minecraft:enchanting_table:0"));
            admin.closeScreen();
            player2.closeScreen();
        });

        step("kits", () -> {
            admin.inventory.clear();
            admin.inventory.setInventorySlotContents(0, new ItemStack(Items.DIAMOND, 3));
            check("kit create", any(run(admin, "kit create_from_player_hotbar starter"), "Kit 'starter' created"));
            Optional<Kit> kit = KitManager.get("starter");
            check(
                    "kit stored",
                    kit.isPresent()
                            && kit.get().items().size() == 1
                            && kit.get().items().get(0).getCount() == 3);
            check("kit list", any(run(admin, "kit list"), "starter"));
            check("kit show", any(run(admin, "kit show starter"), "Kit name"));
            player2.inventory.clear();
            check("kit give", any(run(admin, "kit give AMUTester2 starter"), "given to 1 player"));
            check("kit items received", count(player2, Items.DIAMOND) == 3);
            check("give_me_kit denied", any(run(player2, "give_me_kit starter"), "No permission"));
            run(admin, "kit set_autogrant starter true");
            check("kit autogrant", KitManager.get("starter").map(Kit::autoGrant).orElse(false));
            run(admin, "kit cooldown starter 1h");
            check("kit cooldown", KitManager.get("starter").map(Kit::cooldown).orElse(0L) == 3600L);
            run(admin, "kit reset_cooldown starter");
            check("kit delete", any(run(admin, "kit delete starter"), "deleted"));
            check("kit gone", !KitManager.get("starter").isPresent());
            admin.inventory.clear();
        });

        step("mute", () -> {
            check("mute", any(run(admin, "mute AMUTester2 5m"), "has been muted"));
            check("mute flag", data(player2).isMuted());
            ServerChatEvent chat = new ServerChatEvent(player2, "hi", new TextComponentString("hi"));
            MinecraftForge.EVENT_BUS.post(chat);
            check("muted chat cancelled", chat.isCanceled());
            int mark = mark(admin);
            run(player2, "tell AMUTester hey");
            check("muted tell blocked", !any(since(admin, mark), "hey"));
            check("muted pm blocked", any(run(player2, "pm AMUTester hey"), "muted"));
            check("unmute", any(run(admin, "unmute AMUTester2"), "unmuted"));
            ServerChatEvent chat2 = new ServerChatEvent(player2, "hi", new TextComponentString("hi"));
            MinecraftForge.EVENT_BUS.post(chat2);
            check("chat allowed after unmute", !chat2.isCanceled());
        });

        step("nicknames and status", () -> {
            check("nicknamefor", any(run(admin, "nicknamefor AMUTester2 Bob"), "Nickname changed to 'Bob'"));
            check("nick stored", data(player2).nick().equals("Bob"));
            check(
                    "display name uses nick",
                    player2.getDisplayName().getUnformattedText().contains("Bob"));
            run(admin, "nicknamefor AMUTester2");
            check("nick reset", data(player2).nick().isEmpty());
            run(player2, "nickname Alice");
            check("self nickname", data(player2).nick().equals("Alice"));
            run(player2, "nickname");
            run(player2, "recording");
            check("recording on", data(player2).recording() == PlayerData.RecordingStatus.RECORDING);
            run(player2, "recording");
            check("recording off", data(player2).recording() == PlayerData.RecordingStatus.NONE);
        });

        step("freeze", () -> {
            check("freeze", any(run(admin, "freeze AMUTester2"), "has been frozen"));
            check("frozen flag", FreezeManager.isFrozen(player2));
            int homes = data(player2).homes().size();
            check(
                    "frozen command blocked",
                    any(run(player2, "sethome frozen"), "You are frozen")
                            && data(player2).homes().size() == homes);
            check("unfreeze", any(run(admin, "unfreeze AMUTester2"), "unfrozen"));
            check("unfrozen flag", !FreezeManager.isFrozen(player2));
        });

        step("command spy and staff chat", () -> {
            check("commandspy on", any(run(admin, "commandspy"), "Command spy enabled"));
            int mark = mark(admin);
            run(player2, "listhomes");
            check("commandspy reports", any(since(admin, mark), "listhomes"));
            run(admin, "commandspy");
            int mark2 = mark(player2);
            check("staffchat delivered to staff", any(run(admin, "staffchat hello staff"), "hello staff"));
            check("staffchat hidden from players", !any(since(player2, mark2), "hello staff"));
            check("sc denied for players", any(run(player2, "sc hi"), "permission"));
            check("sc toggle", any(run(admin, "sc"), "Staff chat mode on"));
            run(admin, "sc");
        });

        step("broadcast, announcements, motd, rules", () -> {
            int mark = mark(player2);
            run(admin, "broadcast Hello all");
            check("broadcast reaches players", any(since(player2, mark), "Hello all"));
            int mark2 = mark(player2);
            check("announcements next", any(run(admin, "announcements next"), "Sent the next announcement"));
            check("announcement delivered", any(since(player2, mark2), "Selftest announcement"));
            check("motd", any(run(player2, "motd"), "Welcome to the selftest server"));
            check("rules page 1", any(run(player2, "rules"), "Rule one"));
            check("rules page 2", any(run(player2, "rules 2"), "Rule two"));
        });

        step("messaging", () -> {
            int mark = mark(player2);
            run(admin, "pm AMUTester2 hello there");
            check("pm delivered", any(since(player2, mark), "hello there"));
            int mark2 = mark(admin);
            run(player2, "r yo");
            check("reply delivered", any(since(admin, mark2), "yo"));
            check("cannot ignore admins", any(run(player2, "ignore AMUTester"), "annot"));
            check("ignore added", any(run(admin, "ignore AMUTester2"), "AMUTester2"));
            int mark3 = mark(admin);
            run(player2, "pm AMUTester secret");
            check("ignored pm not delivered", !any(since(admin, mark3), "secret"));
            check("ignorelist", any(run(admin, "ignorelist"), "AMUTester2"));
            run(admin, "ignore AMUTester2");
            check("ignore removed", data(admin).ignored().isEmpty());
        });

        step("inventory backups", () -> {
            player2.inventory.clear();
            player2.inventory.setInventorySlotContents(0, new ItemStack(Items.DIAMOND, 5));
            check("invbackup save", any(run(admin, "invbackup save AMUTester2 before"), "Saved inventory snapshot"));
            List<Path> files = InventoryBackups.list(player2.getUniqueID());
            check("snapshot listed", !files.isEmpty());
            run(admin, "clearinv AMUTester2");
            check("clearinv empties", count(player2, Items.DIAMOND) == 0);
            check(
                    "clearinv snapshot",
                    InventoryBackups.list(player2.getUniqueID()).size() >= 2);
            String name = null;
            for (Path file : InventoryBackups.list(player2.getUniqueID())) {
                Optional<InventorySnapshot> snapshot = InventoryBackups.load(file);
                if (snapshot.isPresent() && "before".equals(snapshot.get().label())) {
                    name = file.getFileName().toString();
                }
            }
            check("labelled snapshot found", name != null);
            check(
                    "invbackup restore",
                    any(run(admin, "invbackup restore AMUTester2 " + name), "Restored the inventory"));
            check("restore returns items", count(player2, Items.DIAMOND) == 5);
            check("invbackup list", any(run(admin, "invbackup list AMUTester2"), "#1"));
            run(admin, "invbackup view AMUTester2 1");
            check("invbackup view", lastWindow(admin).equals("minecraft:container:54"));
            run(admin, "invbackup viewender AMUTester2 1");
            check("invbackup viewender", lastWindow(admin).equals("minecraft:container:27"));
            admin.closeScreen();
            check("restoredeath", any(run(admin, "invbackup restoredeath AMUTester2"), "Restored the inventory"));
            check("delete prompt", any(run(admin, "invbackup delete AMUTester2 " + name), "confirm"));
            check("delete confirmed", any(run(admin, "invbackup delete AMUTester2 " + name + " confirm"), "eleted"));
            run(admin, "invbackup prune AMUTester2");
            player2.inventory.clear();
        });

        step("client view", () -> {
            check("ptime day", any(run(player2, "ptime day"), "1000"));
            check("ptime stored", data(player2).clientTime() == 1000L);
            run(player2, "ptime reset");
            check("ptime reset", data(player2).clientTime() < 0L);
            check("pweather rain", any(run(player2, "pweather rain"), "rain"));
            check("pweather stored", data(player2).clientWeather() == PlayerData.WeatherOverride.RAIN);
            run(player2, "pweather reset");
            check("pweather reset", data(player2).clientWeather() == PlayerData.WeatherOverride.NONE);
        });

        step("afk", () -> {
            int mark = mark(admin);
            run(player2, "afk");
            check("afk on", data(player2).isAfk());
            check("afk broadcast", any(since(admin, mark), "is now AFK"));
            run(player2, "afk");
            check("afk off", !data(player2).isAfk());
        });

        step("vanish", () -> {
            place(admin, 0, 0);
            place(player2, 5, 5);
            check("near lists admin", any(run(player2, "near"), "1 player(s)"));
            check("vanish on", any(run(admin, "vanish"), "now vanished"));
            check("vanish flag", VanishManager.isVanished(admin.getUniqueID()));
            check("near hides vanished", any(run(player2, "near"), "0 player(s)"));
            int mark = mark(player2);
            int markAdmin = mark(admin);
            server.getPlayerList()
                    .sendMessage(new TextComponentTranslation("multiplayer.player.left", admin.getDisplayName()));
            check("vanished leave hidden from players", !any(since(player2, mark), "left"));
            check("vanished leave shown to staff", any(since(admin, markAdmin), "left"));
            check("seen hides vanished", !any(run(player2, "seen AMUTester"), "online right now"));
            check("vanish off", any(run(admin, "vanish"), "no longer vanished"));
        });

        step("info commands", () -> {
            check("seen online", any(run(admin, "seen AMUTester2"), "is online right now"));
            check("whois", any(run(admin, "whois AMUTester2"), "Account name"));
            check("playtime", any(run(player2, "playtime"), "Playtime for"));
            check("leaderboard", any(run(player2, "leaderboard deaths"), "Leaderboard [ Deaths ]"));
        });

        step("kickme", () -> {
            player3 = join("AMUTester3", false);
            run(player3, "kickme");
            check(
                    "kickme disconnects",
                    connection(player3).disconnectReason != null
                            && connection(player3).disconnectReason.contains("kicked yourself"));
            check("kicked player removed", server.getPlayerList().getPlayerByUUID(player3.getUniqueID()) == null);
        });

        step("tempban", () -> {
            GameProfile profile = player2.getGameProfile();
            check("tempban", any(run(admin, "tempban AMUTester2 1h testing"), "has been banned"));
            check("ban entry", server.getPlayerList().getBannedPlayers().isBanned(profile));
            check(
                    "banned player disconnected",
                    connection(player2).disconnectReason != null
                            && connection(player2).disconnectReason.contains("testing"));
            check("banned player removed", server.getPlayerList().getPlayerByUUID(profile.getId()) == null);
            server.getPlayerList().getBannedPlayers().removeEntry(profile);
            check("ban removed", !server.getPlayerList().getBannedPlayers().isBanned(profile));
        });

        step("offline teleport and wipe", () -> {
            UUID id = player2.getUniqueID();
            Path dat = WorldData.worldDirectory(server).resolve("playerdata").resolve(id + ".dat");
            check("player data written on logout", Files.exists(dat));
            check("tp_offline", any(run(admin, "tp_offline name AMUTester2 7 4 7"), "moved to"));
            NBTTagCompound tag = NbtFiles.read(dat);
            check(
                    "tp_offline position written",
                    Math.abs(tag.getTagList("Pos", 6).getDoubleAt(0) - 7.0D) < 0.01D);
            check("wipe prompt", any(run(admin, "wipe_player AMUTester2"), "confirm"));
            check("wipe done", any(run(admin, "wipe_player AMUTester2 confirm"), "Wiped player data"));
            check("wipe removed dat", Files.notExists(dat));
            check("wipe removed amu data", !PlayerDataStore.hasFile(id));
        });

        step("logout", () -> {
            admin.connection.disconnect(new TextComponentString("Self test finished"));
            check("admin logged out", server.getPlayerList().getPlayerByUUID(admin.getUniqueID()) == null);
        });
    }
}

package com.passport.paper;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.*;
import java.util.logging.Level;

public class PassportPlugin extends JavaPlugin implements PluginMessageListener, Listener {

    private static final String CHANNEL = "passport:query";
    private static final String OPEN_GUI_CHANNEL = "passport:open_gui";
    private final Map<UUID, List<ModInfo>> playerMods = new HashMap<>();
    private final Map<UUID, Boolean> modListReceived = new HashMap<>();
    private final Gson gson = new Gson();

    private File configFile;
    private FileConfiguration config;
    private List<String> blacklistedKeywords;
    private boolean requireModToJoin;
    private int modTimeoutSeconds;
    private String guiType;
    private List<String> whitelistedPlayers;   // usernames that bypass the mod requirement
    private ModsGUIListener guiListener;

    @Override
    public void onEnable() {
        loadConfig();

        getLogger().info("\n" +
                "██████╗░░█████╗░░██████╗░██████╗██████╗░░█████╗░██████╗░████████╗\n" +
                "██╔══██╗██╔══██╗██╔════╝██╔════╝██╔══██╗██╔══██╗██╔══██╗╚══██╔══╝\n" +
                "██████╔╝███████║╚█████╗░╚█████╗░██████╔╝██║░░██║██████╔╝░░░██║░░░\n" +
                "██╔═══╝░██╔══██║░╚═══██╗░╚═══██╗██╔═══╝░██║░░██║██╔══██╗░░░██║░░░\n" +
                "██║░░░░░██║░░██║██████╔╝██████╔╝██║░░░░░╚█████╔╝██║░░██║░░░██║░░░\n" +
                "╚═╝░░░░░╚═╝░░╚═╝╚═════╝░╚═════╝░╚═╝░░░░░░╚════╝░╚═╝░░╚═╝░░░╚═╝░░░\n" +
                "Passport plugin enabled.");

        // Register channels
        getServer().getMessenger().registerIncomingPluginChannel(this, CHANNEL, this);
        getServer().getMessenger().registerOutgoingPluginChannel(this, OPEN_GUI_CHANNEL);

        getServer().getPluginManager().registerEvents(this, this);
        guiListener = new ModsGUIListener(this);
        getServer().getPluginManager().registerEvents(guiListener, this);

        this.registerCommand("mods", "View a player's installed mods", new ModsCommand(this));

        if (requireModToJoin) {
            getLogger().info("Passport mod requirement is ON. Whitelisted players: " +
                    (whitelistedPlayers.isEmpty() ? "none" : String.join(", ", whitelistedPlayers)));
        }
        getLogger().info("GUI type: " + guiType);
    }

    @Override
    public void onDisable() {
        getServer().getMessenger().unregisterIncomingPluginChannel(this, CHANNEL);
        getServer().getMessenger().unregisterOutgoingPluginChannel(this, OPEN_GUI_CHANNEL);
        playerMods.clear();
        modListReceived.clear();
    }

    private void loadConfig() {
        File dataFolder = new File(getDataFolder(), "Passport");
        if (!dataFolder.exists()) dataFolder.mkdirs();

        configFile = new File(dataFolder, "config.yml");
        if (!configFile.exists()) {
            config = new YamlConfiguration();
            config.set("blacklisted-keywords", Arrays.asList("wurst", "meteor"));
            config.set("require-mod-to-join", false);
            config.set("mod-timeout-seconds", 10);
            config.set("gui-type", "CHEST");
            config.set("whitelisted-players", new ArrayList<String>());  // default empty
            try {
                config.save(configFile);
            } catch (IOException e) {
                getLogger().log(Level.WARNING, "Could not create default config", e);
            }
        } else {
            config = YamlConfiguration.loadConfiguration(configFile);
        }

        blacklistedKeywords = config.getStringList("blacklisted-keywords");
        if (blacklistedKeywords.isEmpty()) {
            blacklistedKeywords = Arrays.asList("wurst", "meteor");
        }
        requireModToJoin = config.getBoolean("require-mod-to-join", false);
        modTimeoutSeconds = config.getInt("mod-timeout-seconds", 10);
        guiType = config.getString("gui-type", "CHEST").toUpperCase(Locale.ROOT);
        if (!guiType.equals("CHEST") && !guiType.equals("CUSTOM")) {
            guiType = "CHEST";
        }

        // Load the whitelist (case‑insensitive comparison later)
        whitelistedPlayers = config.getStringList("whitelisted-players");
        if (whitelistedPlayers == null) {
            whitelistedPlayers = new ArrayList<>();
        }
    }

    public String getGuiType() { return guiType; }
    public List<String> getBlacklistedKeywords() { return blacklistedKeywords; }

    public boolean isBlacklisted(ModInfo mod) {
        String idLower = mod.id().toLowerCase(Locale.ROOT);
        String nameLower = mod.name().toLowerCase(Locale.ROOT);
        for (String kw : blacklistedKeywords) {
            if (idLower.contains(kw) || nameLower.contains(kw)) return true;
        }
        return false;
    }

    public void sendCustomGuiPacket(Player player, List<ModInfo> mods, String targetName) {
        List<Map<String, Object>> packetMods = new ArrayList<>();
        for (ModInfo mod : mods) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", mod.id());
            map.put("name", mod.name());
            map.put("blacklisted", isBlacklisted(mod));
            packetMods.add(map);
        }
        Map<String, Object> payload = new HashMap<>();
        payload.put("target", targetName);
        payload.put("mods", packetMods);
        byte[] data = gson.toJson(payload).getBytes();
        player.sendPluginMessage(this, OPEN_GUI_CHANNEL, data);
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!channel.equals(CHANNEL)) return;
        String json = new String(message);
        Type listType = new TypeToken<List<ModInfo>>(){}.getType();
        List<ModInfo> mods = gson.fromJson(json, listType);
        playerMods.put(player.getUniqueId(), mods);
        modListReceived.put(player.getUniqueId(), true);
        getLogger().info("Mod list received from " + player.getName());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        playerMods.remove(uuid);
        modListReceived.remove(uuid);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!requireModToJoin) return;
        Player player = event.getPlayer();

        // If the player is in the whitelist, skip the mod requirement
        if (isWhitelisted(player.getName())) {
            getLogger().info(player.getName() + " is whitelisted – skipping mod requirement.");
            return;
        }

        UUID uuid = player.getUniqueId();
        modListReceived.put(uuid, false);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline() && !modListReceived.getOrDefault(uuid, false)) {
                    player.kick(Component.text("Hi, to join this server ou need the Passport plugin!\n", NamedTextColor.RED)
                            .append(Component.text("Get it from: https://modrinth.com/mod/projectpassport", NamedTextColor.GRAY)));
                }
            }
        }.runTaskLater(this, 20L * modTimeoutSeconds);
    }

    private boolean isWhitelisted(String playerName) {
        for (String name : whitelistedPlayers) {
            if (name.equalsIgnoreCase(playerName)) {
                return true;
            }
        }
        return false;
    }

    public List<ModInfo> getModsForPlayer(UUID uuid) {
        return playerMods.getOrDefault(uuid, Collections.emptyList());
    }

    public ModsGUIListener getGuiListener() {
        return guiListener;
    }

    public record ModInfo(String id, String name) {}
}
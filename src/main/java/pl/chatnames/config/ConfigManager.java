package pl.chatnames.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import pl.chatnames.ChatNamesClient;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_FILE = "chatnames.json";
    public static final String DEFAULT_SERVER = "anarchia.gg";

    public static Map<String, ServerConfig> servers = new HashMap<>();
    public static GlobalSettings settings = new GlobalSettings();

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
        if (!Files.exists(path)) {
            initDefault();
            save();
            return;
        }
        try {
            String json = Files.readString(path);
            ConfigData data = GSON.fromJson(json, ConfigData.class);
            if (data != null) {
                if (data.servers != null) {
                    servers = data.servers;
                }
                if (data.settings != null) {
                    settings = data.settings;
                }
            }
            if (!servers.containsKey(DEFAULT_SERVER)) {
                initDefault();
                save();
            }
        } catch (Exception e) {
            ChatNamesClient.LOGGER.error("Failed to load config, creating new", e);
            initDefault();
            save();
        }
    }

    private static void initDefault() {
        ServerConfig anarchia = new ServerConfig(DEFAULT_SERVER);
        anarchia.enabled = true;
        anarchia.chatFormat = "{prefix} {nick} » {wiadomość}";
        servers.put(DEFAULT_SERVER, anarchia);
        if (settings == null) settings = new GlobalSettings();
    }

    public static void save() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
        try {
            ConfigData data = new ConfigData();
            data.servers = servers;
            data.settings = settings;
            String json = GSON.toJson(data);
            Files.writeString(path, json);
        } catch (Exception e) {
            ChatNamesClient.LOGGER.error("Failed to save config", e);
        }
    }

    public static ServerConfig getCurrentServer() {
        String ip = getCurrentServerIp();
        if (ip == null) return null;
        return servers.get(ip.toLowerCase());
    }

    public static ServerConfig getOrCreateCurrent() {
        String ip = getCurrentServerIp();
        if (ip == null) return null;
        return servers.computeIfAbsent(ip.toLowerCase(), k -> {
            ServerConfig sc = new ServerConfig(ip);
            sc.enabled = false;
            return sc;
        });
    }

    public static String getCurrentServerIp() {
        var mc = ChatNamesClient.mc();
        if (mc.getCurrentServerEntry() != null) {
            String addr = mc.getCurrentServerEntry().address;
            if (addr == null) return null;
            if (addr.contains(":")) addr = addr.substring(0, addr.indexOf(':'));
            return addr.toLowerCase();
        }
        return null;
    }

    public static boolean isActiveOnCurrentServer() {
        ServerConfig sc = getCurrentServer();
        return sc != null && sc.enabled;
    }

    // Klasa pomocnicza dla serializacji JSON
    public static class ConfigData {
        public Map<String, ServerConfig> servers = new HashMap<>();
        public GlobalSettings settings = new GlobalSettings();
    }
}

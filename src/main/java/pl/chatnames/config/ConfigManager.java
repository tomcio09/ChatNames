package pl.chatnames.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.util.Xor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_FILE = Xor.d(new byte[]{(byte)0x19, (byte)0x12, (byte)0x1B, (byte)0x0E, (byte)0x14, (byte)0x1B, (byte)0x17, (byte)0x1F, (byte)0x09, (byte)0x54, (byte)0x1E, (byte)0x1B, (byte)0x0E}); // chatnames.dat
    public static final String DEFAULT_SERVER = Xor.d(new byte[]{(byte)0x1B, (byte)0x14, (byte)0x1B, (byte)0x08, (byte)0x19, (byte)0x12, (byte)0x13, (byte)0x1B, (byte)0x54, (byte)0x1D, (byte)0x1D}); // anarchia.gg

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
            String encrypted = Files.readString(path);
            String json = CryptoUtil.decrypt(encrypted);
            ConfigData data = GSON.fromJson(json, ConfigData.class);
            if (data != null && data.servers != null) {
                servers = data.servers;
            }
            if (data != null && data.settings != null) {
                settings = data.settings;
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
            String encrypted = CryptoUtil.encrypt(json);
            Files.writeString(path, encrypted);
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

    private static class ConfigData {
        Map<String, ServerConfig> servers;
        GlobalSettings settings;
    }
}

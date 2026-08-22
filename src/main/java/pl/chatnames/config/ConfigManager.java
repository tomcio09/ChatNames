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
    private static final String CONFIG_FILE = Xor.d(new byte[]{(byte)0xBD, (byte)0xC5, (byte)0xDF, (byte)0xCB, (byte)0x19, (byte)0x7E, (byte)0x59, (byte)0xB7, (byte)0xDF, (byte)0xD1, (byte)0xDF, (byte)0x53, (byte)0x51, (byte)0x47}); // chatnames.dat
    public static final String DEFAULT_SERVER = Xor.d(new byte[]{(byte)0xBF, (byte)0xC3, (byte)0xDF, (byte)0xCC, (byte)0x14, (byte)0x77, (byte)0x53, (byte)0xDD, (byte)0x84, (byte)0xD2}); // anarchia.gg

    public static Map<String, ServerConfig> servers = new HashMap<>();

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
    }

    public static void save() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE);
        try {
            ConfigData data = new ConfigData();
            data.servers = servers;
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
    }
}

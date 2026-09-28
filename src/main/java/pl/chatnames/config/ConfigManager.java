package pl.chatnames.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("chatnames.json").toFile();

    private static final String DEFAULT_SERVER = "anarchia.gg";

    private Map<String, ServerConfig> servers = new LinkedHashMap<>();
    private GlobalSettings settings = new GlobalSettings();

    private static ConfigManager instance;

    public static ConfigManager getInstance() {
        if (instance == null) {
            instance = new ConfigManager();
            instance.load();
        }
        return instance;
    }

    public void load() {
        if (!CONFIG_FILE.exists()) {
            initDefaults();
            save();
            return;
        }
        try (Reader r = new InputStreamReader(new FileInputStream(CONFIG_FILE), StandardCharsets.UTF_8)) {
            ConfigManager loaded = GSON.fromJson(r, ConfigManager.class);
            if (loaded != null) {
                this.servers = loaded.servers != null ? loaded.servers : new LinkedHashMap<>();
                this.settings = loaded.settings != null ? loaded.settings : new GlobalSettings();
            } else {
                initDefaults();
            }
        } catch (Exception e) {
            e.printStackTrace();
            initDefaults();
        }
        if (servers.isEmpty()) {
            initDefaults();
        }
    }

    public void save() {
        try {
            CONFIG_FILE.getParentFile().mkdirs();
            try (Writer w = new OutputStreamWriter(new FileOutputStream(CONFIG_FILE), StandardCharsets.UTF_8)) {
                GSON.toJson(this, w);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void initDefaults() {
        ServerConfig sc = new ServerConfig();
        sc.ip = DEFAULT_SERVER;
        sc.chatFormat = "{prefix} {nick} » {wiadomość}";
        sc.enabled = true;
        servers.put(DEFAULT_SERVER, sc);
        settings = new GlobalSettings();
    }

    public Map<String, ServerConfig> getServers() { return servers; }
    public GlobalSettings getSettings() { return settings; }

    public ServerConfig getCurrentServer() {
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc.getCurrentServerEntry() != null) {
            String addr = mc.getCurrentServerEntry().address.toLowerCase();
            for (Map.Entry<String, ServerConfig> e : servers.entrySet()) {
                if (addr.contains(e.getKey().toLowerCase())) {
                    return e.getValue();
                }
            }
        }
        return servers.getOrDefault(DEFAULT_SERVER, null);
    }

    public PlayerData getOrCreatePlayer(String nick) {
        ServerConfig sc = getCurrentServer();
        if (sc == null) return new PlayerData();
        return sc.players.computeIfAbsent(nick, k -> {
            PlayerData pd = new PlayerData();
            pd.addedTimestamp = System.currentTimeMillis();
            return pd;
        });
    }
}

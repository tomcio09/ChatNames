package pl.chatnames.config;

import java.util.HashMap;
import java.util.Map;

public class ServerConfig {
    public String ip;
    public String chatFormat = "{prefix} {nick} » {wiadomość}";
    public boolean enabled = true;
    public Map<String, PlayerData> players = new HashMap<>();

    public ServerConfig() {}

    public ServerConfig(String ip) {
        this.ip = ip;
    }

    public PlayerData getOrCreate(String nick) {
        return players.computeIfAbsent(nick.toLowerCase(), k -> new PlayerData(nick));
    }

    public PlayerData get(String nick) {
        if (nick == null) return null;
        return players.get(nick.toLowerCase());
    }
}

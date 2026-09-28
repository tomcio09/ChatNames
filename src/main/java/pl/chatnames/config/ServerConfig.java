package pl.chatnames.config;

import java.util.LinkedHashMap;
import java.util.Map;

public class ServerConfig {
    public String ip = "";
    public String chatFormat = "{prefix} {nick} » {wiadomość}";
    public boolean enabled = true;
    public Map<String, PlayerData> players = new LinkedHashMap<>();
}

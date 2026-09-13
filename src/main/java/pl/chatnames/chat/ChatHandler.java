package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

public class ChatHandler {

    public static class Result {
        public boolean cancel = false;
        public String nick = null;
        public PlayerData playerData = null;
    }

    public static Result process(Text original) {
        Result r = new Result();
        if (!ConfigManager.isActiveOnCurrentServer()) return r;

        ServerConfig sc = ConfigManager.getCurrentServer();
        if (sc == null) return r;

        String raw = original.getString();
        ChatFormatParser.ParseResult pr = ChatFormatParser.parse(sc.chatFormat, raw);
        if (pr == null || pr.nick == null) return r;

        PlayerData pd = sc.get(pr.nick);
        r.nick = pr.nick;
        r.playerData = pd;

        // Jeśli gracz jest zablokowany -> ANULUJ WIADOMOŚĆ
        if (pd != null && pd.blocked) {
            r.cancel = true;
            if (pd.notify) {
                sendNotification(pr.nick);
            }
            return r;
        }

        // Powiadomienie dla graczy z notify
        if (pd != null && pd.notify) {
            sendNotification(pr.nick);
        }

        return r;
    }

    private static void sendNotification(String nick) {
        MinecraftClient mc = ChatNamesClient.mc();
        if (mc.player == null) return;

        mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);

        MutableText ab = Text.literal("Gracz ").formatted(Formatting.YELLOW)
                .append(Text.literal(nick).formatted(Formatting.WHITE))
                .append(Text.literal(" wysłał wiadomość na chat").formatted(Formatting.YELLOW))
                .append(Text.literal("!").formatted(Formatting.GRAY));

        mc.inGameHud.setOverlayMessage(ab, false);
    }
}

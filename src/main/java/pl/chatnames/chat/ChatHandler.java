package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

public class ChatHandler {

    public static class Result {
        public boolean cancel = false;
        public Text modifiedText = null;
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

        // Kolorowanie wiadomości dla graczy z notify (&a) lub z itemami (&6)
        if (pd != null) {
            Formatting color = null;
            if (pd.notify) {
                color = Formatting.GREEN;
            } else if (!pd.items.isEmpty()) {
                color = Formatting.GOLD;
            }

            if (color != null) {
                r.modifiedText = recolorMessagePart(original, pr, color);
            }

            if (pd.notify) {
                sendNotification(pr.nick);
            }
        }

        return r;
    }

    private static Text recolorMessagePart(Text original, ChatFormatParser.ParseResult pr, Formatting color) {
        String raw = original.getString();
        int msgStart = pr.messageStartIndex;
        if (msgStart >= raw.length()) return original;

        String before = raw.substring(0, msgStart);
        String msg = raw.substring(msgStart);

        MutableText result = Text.literal(before);
        String cleanMsg = ChatFormatParser.stripColors(msg);
        result.append(Text.literal(cleanMsg).setStyle(Style.EMPTY.withColor(color)));
        return result;
    }

    private static void sendNotification(String nick) {
        MinecraftClient mc = ChatNamesClient.mc();
        if (mc.player == null) return;

        mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);

        MutableText ab = Text.literal("Gracz ").formatted(Formatting.YELLOW)
                .append(Text.literal(nick).formatted(Formatting.WHITE))
                .append(Text.literal(" wysłał wiadomośc na chat").formatted(Formatting.YELLOW))
                .append(Text.literal("!").formatted(Formatting.GRAY));

        mc.inGameHud.setOverlayMessage(ab, false);
    }
}

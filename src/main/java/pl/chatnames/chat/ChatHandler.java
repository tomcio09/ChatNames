package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

/**
 * Główny handler wiadomości chat.
 */
public class ChatHandler {

    public static class Result {
        public boolean cancel = false;
        public Text modifiedText = null; // jeśli != null, użyj tego zamiast oryginału
        public String nick = null;
        public PlayerData playerData = null;
    }

    public static Result process(Text original) {
        Result r = new Result();
        if (!ConfigManager.isActiveOnCurrentServer()) return r;

        ServerConfig sc = ConfigManager.getCurrentServer();
        if (sc == null) return r;

        String raw = original.getString();
        String plain = ChatFormatParser.stripColors(raw);

        ChatFormatParser.ParseResult pr = ChatFormatParser.parse(sc.chatFormat, plain);
        if (pr == null) return r;

        // Sprawdź czy nick istnieje w playerList (żeby uniknąć fałszywych trafień)
        MinecraftClient mc = ChatNamesClient.mc();
        if (mc.getNetworkHandler() != null) {
            boolean found = false;
            for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
                if (entry.getProfile().getName().equalsIgnoreCase(pr.nick)) {
                    found = true;
                    break;
                }
            }
            if (!found) return r;
        }

        PlayerData pd = sc.get(pr.nick);
        r.nick = pr.nick;
        r.playerData = pd;

        if (pd != null && pd.blocked) {
            r.cancel = true;
            if (pd.notify) {
                sendNotification(pr.nick);
            }
            return r;
        }

        // Kolorowanie wiadomości
        if (pd != null) {
            Formatting color = null;
            if (pd.notify) {
                color = Formatting.GREEN; // &a
            } else if (!pd.items.isEmpty()) {
                color = Formatting.GOLD; // &6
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

    /**
     * Zmienia kolor części wiadomości po » zachowując prefix/nick.
     */
    private static Text recolorMessagePart(Text original, ChatFormatParser.ParseResult pr, Formatting color) {
        // Prostszy sposób: weź plain, podziel, zbuduj
        String raw = original.getString();
        int msgStart = pr.messageStartIndex;
        if (msgStart >= raw.length()) return original;

        String before = raw.substring(0, msgStart);
        String msg = raw.substring(msgStart);

        MutableText result = Text.literal(before);
        // dodaj cząstkę z nowym kolorem (bez zachowania oryginalnych §-kodów w wiadomości)
        String cleanMsg = ChatFormatParser.stripColors(msg);
        result.append(Text.literal(cleanMsg).setStyle(Style.EMPTY.withColor(color)));
        return result;
    }

    private static void sendNotification(String nick) {
        MinecraftClient mc = ChatNamesClient.mc();
        if (mc.player == null) return;

        // Dźwięk
        mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);

        // Action bar: '&eGracz &fnick &ewysłał wiadomośc na chat&7!'
        MutableText ab = Text.literal("Gracz ").formatted(Formatting.YELLOW)
                .append(Text.literal(nick).formatted(Formatting.WHITE))
                .append(Text.literal(" wysłał wiadomośc na chat").formatted(Formatting.YELLOW))
                .append(Text.literal("!").formatted(Formatting.GRAY));

        mc.inGameHud.setOverlayMessage(ab, false);
    }
}

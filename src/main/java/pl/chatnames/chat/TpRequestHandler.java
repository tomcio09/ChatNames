package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.config.ConfigManager;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wykrywa wiadomości "Gracz XYZ wysłał prośbe o teleportacje!" - działa niezależnie od kolorów.
 */
public class TpRequestHandler {

    // Ignorujemy kolory, elastyczne dopasowanie ("prośbe"/"prośbę")
    private static final Pattern PATTERN = Pattern.compile(
            "Gracz\\s+([A-Za-z0-9_]{2,16})\\s+wys[lł]a[lł]\\s+pro[sś]b[eę]\\s+o\\s+teleportacj[eę]",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * @return true jeśli wiadomość została rozpoznana jako TP request (nie wymaga blokady).
     */
    public static boolean handle(Text message) {
        if (message == null) return false;
        String clean = stripColors(message.getString());
        Matcher m = PATTERN.matcher(clean);
        if (!m.find()) return false;

        String nick = m.group(1);

        MinecraftClient mc = ChatNamesClient.mc();
        if (mc.player == null) return true;

        if (ConfigManager.settings.tpRequestSound) {
            mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);
        }

        if (ConfigManager.settings.tpRequestActionbar) {
            MutableText ab = Text.literal("Gracz ").formatted(Formatting.GRAY)
                    .append(Text.literal(nick).formatted(Formatting.YELLOW))
                    .append(Text.literal(" wysłał prośbę o teleportacje!").formatted(Formatting.GRAY));
            mc.inGameHud.setOverlayMessage(ab, false);
        }

        return true;
    }

    private static String stripColors(String s) {
        if (s == null) return "";
        return s.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
    }
}

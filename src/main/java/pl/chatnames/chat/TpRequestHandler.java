package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.GlobalSettings;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TpRequestHandler {

    /*
     * Po normalizacji:
     *
     * Gracz Test123 wysłał prośbe o teleportacje!
     *
     * zmienia się na:
     *
     * gracz test123 wyslal prosbe o teleportacje!
     */
    private static final Pattern TP_PATTERN = Pattern.compile(
            "\\bgracz\\s+([a-z0-9_]{2,16})\\s+wyslal\\s+prosbe\\s+o\\s+teleportacje\\s*!?",
            Pattern.CASE_INSENSITIVE
    );

    private static String lastNick = "";
    private static long lastDetection = 0L;

    private TpRequestHandler() {
    }

    public static boolean handle(Text message) {
        if (message == null) {
            return false;
        }

        return handleString(message.getString());
    }

    public static boolean handleString(String raw) {
        if (raw == null || raw.isBlank()) {
            return false;
        }

        String normalized = normalize(raw);
        Matcher matcher = TP_PATTERN.matcher(normalized);

        if (!matcher.find()) {
            return false;
        }

        String nick = matcher.group(1);

        // Ta sama wiadomość może przejść przez kilka metod Minecrafta.
        // Nie chcemy wtedy 2x dźwięku/actionbara.
        long now = System.currentTimeMillis();

        synchronized (TpRequestHandler.class) {
            if (nick.equalsIgnoreCase(lastNick) && now - lastDetection < 1500L) {
                return true;
            }

            lastNick = nick;
            lastDetection = now;
        }

        GlobalSettings settings = ConfigManager.getInstance().getSettings();
        MinecraftClient mc = MinecraftClient.getInstance();

        if (settings.tpRequestSound && mc.player != null) {
            mc.player.playSound(
                    SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),
                    1.0f,
                    2.0f
            );
        }

        if (settings.tpRequestActionbar) {
            ActionBarManager.setOverlay(
                    Text.literal("Gracz " + nick + " wysłał prośbę o teleportacje!"),
                    5000L
            );
        }

        return true;
    }

    private static String normalize(String input) {
        String text = input
                .replace('\u00A0', ' ')
                .replaceAll("§[0-9A-FK-ORa-fk-or]", "");

        text = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");

        return text
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }
}

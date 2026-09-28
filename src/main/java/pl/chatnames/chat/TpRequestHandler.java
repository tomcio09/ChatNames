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
     * Po normalizacji np.:
     *
     * Gracz Cra4z wysłał prośbę o teleportację!
     *
     * staje się:
     *
     * gracz cra4z wyslal prosbe o teleportacje!
     *
     * Regex celowo nie wymaga konkretnej końcówki słowa
     * "teleportacja".
     */
    private static final Pattern TP_PATTERN = Pattern.compile(
            "\\bgracz\\s+([a-z0-9_]{2,16})\\b.*?wyslal\\b.*?prosb[a-z]*\\b.*?teleportac[a-z]*",
            Pattern.CASE_INSENSITIVE
    );

    private static String lastNick = "";
    private static long lastDetectionTime = 0L;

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

        /*
         * Ta sama wiadomość może zostać przechwycona zarówno przez
         * MessageHandler, jak i ChatHud.
         */
        long now = System.currentTimeMillis();

        synchronized (TpRequestHandler.class) {
            if (nick.equalsIgnoreCase(lastNick)
                    && now - lastDetectionTime < 1500L) {
                return true;
            }

            lastNick = nick;
            lastDetectionTime = now;
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        GlobalSettings settings = ConfigManager.getInstance().getSettings();

        if (settings.tpRequestSound && mc.player != null) {
            mc.player.playSound(
                    SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),
                    1.0f,
                    2.0f
            );
        }

        if (settings.tpRequestActionbar) {
            ActionBarManager.setOverlay(
                    Text.literal(
                            "Gracz " + nick
                                    + " wysłał prośbę o teleportację!"
                    ),
                    5000L
            );
        }

        return true;
    }

    private static String normalize(String input) {
        String text = input
                .replace('\u00A0', ' ')
                .replaceAll("§[0-9A-FK-ORa-fk-or]", "");

        /*
         * ą -> a
         * ć -> c
         * ę -> e
         * ó -> o
         * ś -> s
         * ź/ż -> z
         *
         * Ł/ł wymaga osobnego zastąpienia.
         */
        text = text
                .replace('ł', 'l')
                .replace('Ł', 'L');

        text = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");

        return text
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }
}

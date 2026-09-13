package pl.chatnames.tpa;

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
 * Wykrywa prośby TPA na chacie i (opcjonalnie) informuje gracza dźwiękiem
 * oraz komunikatem actionbar.
 */
public class TpaHandler {

    // Wzorzec: "Gracz {nick} wysłał prośbę o teleportację" (obojętnie na formatowanie i wielkość znaków)
    private static final Pattern TPA_PATTERN = Pattern.compile(
            "Gracz\\s+([A-Za-z0-9_]{2,16})\\s+wys[łl]a[łl]\\s+pro[śs]b[eęę]?\\s+o\\s+teleport(?:acj[eęę]?)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    public static void process(Text message) {
        if (message == null) return;
        String raw = stripColors(message.getString());
        if (raw.isEmpty()) return;

        Matcher m = TPA_PATTERN.matcher(raw);
        if (!m.find()) return;

        String nick = m.group(1);
        if (nick == null || nick.isEmpty()) return;

        MinecraftClient mc = ChatNamesClient.mc();
        if (mc.player == null) return;

        if (ConfigManager.global.tpaSoundEnabled) {
            mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);
        }

        if (ConfigManager.global.tpaActionbarEnabled) {
            MutableText ab = Text.literal("Gracz ").formatted(Formatting.GRAY)
                    .append(Text.literal(nick).formatted(Formatting.YELLOW))
                    .append(Text.literal(" wysłał prośbę o teleportacje!").formatted(Formatting.GRAY));
            mc.inGameHud.setOverlayMessage(ab, false);
        }
    }

    private static String stripColors(String s) {
        if (s == null) return "";
        return s.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
    }
}

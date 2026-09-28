package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.GlobalSettings;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TpRequestHandler {

    private static final Pattern TP_PATTERN = Pattern.compile("Gracz\\s+([A-Za-z0-9_]{2,16})\\s+wysłał prośbę o teleportacje");

    public static void handle(Text message) {
        String raw = message.getString().replaceAll("§[0-9a-fk-orA-FK-OR]", "");
        Matcher m = TP_PATTERN.matcher(raw);
        if (!m.find()) return;

        String nick = m.group(1);
        GlobalSettings gs = ConfigManager.getInstance().getSettings();

        if (gs.tpRequestSound) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.PLAYERS, 1.0f, 2.0f);
            }
        }

        if (gs.tpRequestActionbar) {
            ActionBarManager.setOverlay(
                    Text.literal("Gracz " + nick + " wysłał prośbę o teleportacje"),
                    5000
            );
        }
    }
}

package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.PlayerData;
import pl.chatnames.config.ServerConfig;

public class ChatHandler {

    public record Result(
            boolean cancel,
            String nick,
            PlayerData playerData,
            Formatting recolor,
            boolean isPremiumTier,
            boolean isLowTier
    ) {}

    public static Result handle(Text message) {
        ServerConfig sc = ConfigManager.getInstance().getCurrentServer();

        if (sc == null || !sc.enabled) {
            return null;
        }

        String raw = message.getString();

        ChatFormatParser.ParseResult parsed =
                ChatFormatParser.parse(raw, sc.chatFormat);

        if (parsed == null || parsed.nick() == null) {
            return null;
        }

        String nick = parsed.nick();
        PlayerData pd = sc.players.get(nick);

        if (pd == null) {
            return null;
        }

        if (pd.blocked) {
            return new Result(
                    true,
                    nick,
                    pd,
                    null,
                    false,
                    false
            );
        }

        /*
         * NOTIFY ma najwyższy priorytet.
         * Wiadomość jest zawsze zielona.
         */
        if (pd.notify) {
            playNotifySound();

            ActionBarManager.setOverlay(
                    Text.literal(
                            "Gracz " + nick
                                    + " wysłał wiadomość na chat"
                    ),
                    5000L
            );

            return new Result(
                    false,
                    nick,
                    pd,
                    Formatting.GREEN,
                    false,
                    false
            );
        }

        /*
         * Premium / dobre itemy:
         * netherite, elytra, CustomModelData itd.
         *
         * Kolor pomarańczowy/złoty.
         */
        if (pd.items != null && !pd.items.isEmpty()) {
            if (ConfigManager.getInstance()
                    .getSettings()
                    .premiumItemsSoundEnabled) {
                playItemSound();
            }

            return new Result(
                    false,
                    nick,
                    pd,
                    Formatting.GOLD,
                    true,
                    false
            );
        }

        /*
         * Diamond / low-tier.
         *
         * Kolor jasnoniebieski.
         */
        if (pd.lowTierItems != null
                && !pd.lowTierItems.isEmpty()) {

            if (ConfigManager.getInstance()
                    .getSettings()
                    .lowTierItemsSoundEnabled) {
                playItemSound();
            }

            return new Result(
                    false,
                    nick,
                    pd,
                    Formatting.AQUA,
                    false,
                    true
            );
        }

        return null;
    }

    private static void playNotifySound() {
        MinecraftClient mc =
                MinecraftClient.getInstance();

        if (mc.player != null) {
            mc.player.playSound(
                    SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),
                    1.0f,
                    2.0f
            );
        }
    }

    private static void playItemSound() {
        MinecraftClient mc =
                MinecraftClient.getInstance();

        if (mc.player != null) {
            mc.player.playSound(
                    SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP,
                    1.0f,
                    1.0f
            );
        }
    }
}

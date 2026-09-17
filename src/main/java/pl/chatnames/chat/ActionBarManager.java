package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/**
 * Zarządza wyświetlaniem naszego actionbara i blokowaniem serwerowego przez określony czas.
 */
public class ActionBarManager {
    private static long ourActionbarUntil = 0;
    private static final Object lock = new Object();

    public static void setOverlay(Text text, long durationMs) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.inGameHud == null) return;

        synchronized (lock) {
            ourActionbarUntil = System.currentTimeMillis() + durationMs;
        }
        mc.inGameHud.setOverlayMessage(text, false);
    }

    public static boolean isOurActionbarActive() {
        synchronized (lock) {
            return System.currentTimeMillis() < ourActionbarUntil;
        }
    }
}

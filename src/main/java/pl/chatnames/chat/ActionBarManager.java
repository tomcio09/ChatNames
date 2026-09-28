package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public class ActionBarManager {

    private static long ourActionbarUntil = 0;
    private static final Object lock = new Object();

    public static void setOverlay(Text text, long durationMs) {
        synchronized (lock) {
            ourActionbarUntil = System.currentTimeMillis() + durationMs;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.inGameHud != null) {
            mc.inGameHud.setOverlayMessage(text, false);
        }
    }

    public static boolean isOurActionbarActive() {
        synchronized (lock) {
            return System.currentTimeMillis() < ourActionbarUntil;
        }
    }
}

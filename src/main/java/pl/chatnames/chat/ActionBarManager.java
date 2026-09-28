package pl.chatnames.chat;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public class ActionBarManager {

    private static final Object LOCK = new Object();

    private static long ourActionbarUntil = 0L;

    /*
     * Pozwala mixinowi rozpoznać dokładnie wywołanie wykonane
     * przez ChatNames.
     */
    private static boolean currentlySettingOurActionbar = false;

    private ActionBarManager() {
    }

    public static void setOverlay(Text text, long durationMs) {
        MinecraftClient mc =
                MinecraftClient.getInstance();

        if (mc.inGameHud == null) {
            return;
        }

        synchronized (LOCK) {
            currentlySettingOurActionbar = true;
        }

        try {
            /*
             * Najpierw faktycznie ustawiamy wiadomość.
             * Mixin rozpozna to jako nasze wywołanie i jej nie anuluje.
             */
            mc.inGameHud.setOverlayMessage(text, false);
        } finally {
            synchronized (LOCK) {
                currentlySettingOurActionbar = false;
                ourActionbarUntil =
                        System.currentTimeMillis() + durationMs;
            }
        }
    }

    public static boolean isSettingOurActionbar() {
        synchronized (LOCK) {
            return currentlySettingOurActionbar;
        }
    }

    public static boolean isOurActionbarActive() {
        synchronized (LOCK) {
            return System.currentTimeMillis()
                    < ourActionbarUntil;
        }
    }
}

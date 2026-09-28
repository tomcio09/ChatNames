package pl.chatnames;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.gui.MainScreen;
import pl.chatnames.scanner.PlayerScanner;
import pl.chatnames.sector.SectorHud;
import pl.chatnames.sector.SectorScanner;

public class ChatNamesClient implements ClientModInitializer {

    public static final PlayerScanner PLAYER_SCANNER = new PlayerScanner();
    public static final SectorScanner SECTOR_SCANNER = new SectorScanner();

    private static KeyBinding openGuiKey;

    @Override
    public void onInitializeClient() {
        ConfigManager.getInstance();

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.chatnames.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                "key.categories.chatnames"
        ));

        SectorHud.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openGuiKey.wasPressed()) {
                client.setScreen(new MainScreen(null));
            }

            PLAYER_SCANNER.tick();

            if (ConfigManager.getInstance().getSettings().sectorScanEnabled) {
                SECTOR_SCANNER.tick();
            }
        });
    }
}

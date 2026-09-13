package pl.chatnames;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.chatnames.chat.ChatIconOverlay;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.gui.MainScreen;
import pl.chatnames.scanner.PlayerScanner;
import pl.chatnames.sector.SectorHud;
import pl.chatnames.sector.SectorScanner;

public class ChatNamesClient implements ClientModInitializer {
    public static final String MOD_ID = "chatnames";
    public static final Logger LOGGER = LoggerFactory.getLogger("ChatNames");

    public static KeyBinding openGuiKey;
    public static PlayerScanner scanner;
    public static SectorScanner sectorScanner;

    @Override
    public void onInitializeClient() {
        LOGGER.info("ChatNames initializing...");

        ConfigManager.load();

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.chatnames.open_gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                "key.categories.chatnames"
        ));

        scanner = new PlayerScanner();
        sectorScanner = new SectorScanner();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new MainScreen(null));
                }
            }
            scanner.tick(client);
            sectorScanner.tick(client);
        });

        // Renderowanie ikon w chacie
        ChatIconOverlay.register();
        // Renderowanie HUD sektora
        SectorHud.register();

        LOGGER.info("ChatNames initialized!");
    }

    public static MinecraftClient mc() {
        return MinecraftClient.getInstance();
    }
}

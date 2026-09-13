package pl.chatnames.chat;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.item.ItemStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import pl.chatnames.config.PlayerData;
import pl.chatnames.mixin.ChatHudAccessor;

import java.util.List;

/**
 * Renderuje ikony itemów oraz procent miecza NAD wiadomościami chatu,
 * po prawej stronie linii (żeby nie kolidować z tekstem i click/hover eventami serwera).
 */
public class ChatIconOverlay {

    private static final int LINE_HEIGHT = 9;

    public static void register() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden) return;
            if (mc.inGameHud == null) return;
            if (mc.currentScreen != null && !(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)) {
                // Renderujemy tylko na HUD lub gdy otwarty jest chat
                return;
            }

            ChatHud chatHud = mc.inGameHud.getChatHud();
            if (chatHud == null) return;
            if (!(chatHud instanceof ChatHudAccessor accessor)) return;

            renderChatIcons(ctx, mc, chatHud, accessor);
        });
    }

    

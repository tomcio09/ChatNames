package pl.chatnames.mixin;

import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(ChatHud.class)
public interface ChatHudAccessor {
    @Accessor("visibleMessages")
    List<ChatHudLine.Visible> chatnames$getVisibleMessages();

    @Accessor("scrolledLines")
    int chatnames$getScrolledLines();

    default int chatnames$getVisibleLineCount() {
        return 20; // przybliżenie, wystarczy dla renderowania
    }
}

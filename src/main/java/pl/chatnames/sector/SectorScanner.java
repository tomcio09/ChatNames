package pl.chatnames.sector;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.c2s.play.RequestCommandCompletionsC2SPacket;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import pl.chatnames.config.ConfigManager;
import pl.chatnames.config.GlobalSettings;

import java.util.*;

public class SectorScanner {

    private static final long SCAN_INTERVAL_MS = 3000;

    private final Object lock = new Object();
    private final Set<String> currentOnline = new LinkedHashSet<>();
    private long lastScanTime = 0;
    private int completionId = 7000;

    public void tick() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        long now = System.currentTimeMillis();
        if (now - lastScanTime < SCAN_INTERVAL_MS) return;
        lastScanTime = now;

        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null) return;

        completionId++;
        handler.sendPacket(new RequestCommandCompletionsC2SPacket(completionId, "callback "));
    }

    public void onSuggestionsReceived(int id, List<String> suggestions) {
        if (id < 7000) return;

        GlobalSettings gs = ConfigManager.getInstance().getSettings();
        Set<String> watchSet = new HashSet<>();
        for (String s : gs.sectorWatchList) {
            watchSet.add(s.toLowerCase());
        }

        if (watchSet.isEmpty()) {
            synchronized (lock) {
                currentOnline.clear();
            }
            return;
        }

        Set<String> foundOnline = new LinkedHashSet<>();
        for (String s : suggestions) {
            String name = s.trim();
            if (name.isEmpty()) continue;
            if (watchSet.contains(name.toLowerCase())) {
                foundOnline.add(name);
            }
        }

        Set<String> newPlayers;
        synchronized (lock) {
            newPlayers = new LinkedHashSet<>(foundOnline);
            newPlayers.removeAll(currentOnline);
            currentOnline.clear();
            currentOnline.addAll(foundOnline);
        }

        if (!newPlayers.isEmpty() && gs.sectorScanSound) {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.execute(() -> {
                if (mc.player != null) {
                    mc.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
                }
            });
        }
    }

    public void resetState() {
        synchronized (lock) {
            currentOnline.clear();
        }
    }

    public State getStateSnapshot() {
        synchronized (lock) {
            return new State(new ArrayList<>(currentOnline));
        }
    }

    public record State(List<String> onlinePlayers) {}
}

package pl.chatnames.sector;

import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.c2s.play.RequestCommandCompletionsC2SPacket;
import net.minecraft.sound.SoundEvents;
import pl.chatnames.config.ConfigManager;

import java.util.*;

public class SectorScanner {
    private static final long SCAN_INTERVAL_MS = 3000L;

    private final Object lock = new Object();
    
    private final Set<String> currentPlayers = new LinkedHashSet<>();
    private final Map<String, Long> recentlyLeft = new LinkedHashMap<>();
    private final Map<String, Long> recentlyJoined = new LinkedHashMap<>();

    private long lastScanTime = 0;
    private int pendingTransactionId = -1;

    private static final long ENTRY_HIGHLIGHT_MS = 3000L;
    private static final long EXIT_HIGHLIGHT_MS = 3000L;

    public void tick(MinecraftClient mc) {
        if (!ConfigManager.settings.sectorScanEnabled) {
            synchronized (lock) {
                if (!currentPlayers.isEmpty() || !recentlyJoined.isEmpty() || !recentlyLeft.isEmpty()) {
                    currentPlayers.clear();
                    recentlyJoined.clear();
                    recentlyLeft.clear();
                }
            }
            return;
        }

        if (mc.player == null || mc.getNetworkHandler() == null) return;

        long now = System.currentTimeMillis();

        synchronized (lock) {
            recentlyLeft.entrySet().removeIf(e -> now - e.getValue() > EXIT_HIGHLIGHT_MS);
            recentlyJoined.entrySet().removeIf(e -> now - e.getValue() > ENTRY_HIGHLIGHT_MS);
        }

        if (now - lastScanTime >= SCAN_INTERVAL_MS) {
            lastScanTime = now;
            requestCompletions(mc);
        }
    }

    private void requestCompletions(MinecraftClient mc) {
        try {
            String cmd = "callback ";
            pendingTransactionId = (pendingTransactionId + 1) & 0x7FFFFFFF;
            RequestCommandCompletionsC2SPacket packet =
                    new RequestCommandCompletionsC2SPacket(pendingTransactionId, cmd);
            mc.getNetworkHandler().sendPacket(packet);
        } catch (Throwable ignored) {}
    }

    public void onSuggestionsReceived(int completionId, Suggestions suggestions) {
        if (!ConfigManager.settings.sectorScanEnabled) return;
        if (suggestions == null) return;

        Set<String> watchSet = new HashSet<>();
        for (String w : ConfigManager.settings.sectorWatchList) {
            if (w != null && !w.isBlank()) {
                watchSet.add(w.toLowerCase());
            }
        }

        if (watchSet.isEmpty()) {
            synchronized (lock) {
                currentPlayers.clear();
                recentlyJoined.clear();
                recentlyLeft.clear();
            }
            return;
        }

        Set<String> newPlayers = new LinkedHashSet<>();
        for (Suggestion s : suggestions.getList()) {
            String txt = s.getText();
            if (txt == null) continue;
            if (!txt.matches("[A-Za-z0-9_]{2,16}")) continue;
            if (watchSet.contains(txt.toLowerCase())) {
                newPlayers.add(txt);
            }
        }

        long now = System.currentTimeMillis();

        List<String> soundsToPlay = new ArrayList<>();

        synchronized (lock) {
            for (String nick : newPlayers) {
                if (!currentPlayers.contains(nick)) {
                    recentlyJoined.put(nick, now);
                    recentlyLeft.remove(nick);
                    soundsToPlay.add(nick);
                }
            }

            for (String nick : currentPlayers) {
                if (!newPlayers.contains(nick)) {
                    recentlyLeft.put(nick, now);
                }
            }

            currentPlayers.clear();
            currentPlayers.addAll(newPlayers);
        }

        if (!soundsToPlay.isEmpty() && ConfigManager.settings.sectorScanSound) {
            playJoinSound();
        }
    }

    private void playJoinSound() {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null) {
                mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);
            }
        });
    }

    public State getStateSnapshot() {
        synchronized (lock) {
            return new State(
                new ArrayList<>(currentPlayers),
                new ArrayList<>(recentlyJoined.keySet()),
                new ArrayList<>(recentlyLeft.keySet())
            );
        }
    }

    public void resetState() {
        synchronized (lock) {
            currentPlayers.clear();
            recentlyJoined.clear();
            recentlyLeft.clear();
        }
    }

    public static class State {
        public final List<String> current;
        public final List<String> joined;
        public final List<String> left;

        public State(List<String> current, List<String> joined, List<String> left) {
            this.current = current;
            this.joined = joined;
            this.left = left;
        }
    }
}

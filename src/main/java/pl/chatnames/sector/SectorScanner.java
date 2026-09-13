package pl.chatnames.sector;

import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.c2s.play.RequestCommandCompletionsC2SPacket;
import net.minecraft.sound.SoundEvents;
import pl.chatnames.config.ConfigManager;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Skanuje graczy w sektorze/podserwerze poprzez /callback <TAB>.
 * Wysyła zapytanie o auto-complete co 3 sekundy.
 */
public class SectorScanner {
    private static final long SCAN_INTERVAL_MS = 3000L;

    // Aktualnie widoczni gracze w sektorze
    private final Set<String> currentPlayers = new LinkedHashSet<>();
    // Gracze którzy niedawno wyszli (nick -> czas wyjścia)
    private final Map<String, Long> recentlyLeft = new LinkedHashMap<>();
    // Gracze którzy niedawno weszli (do zielonego znacznika HUD)
    private final Map<String, Long> recentlyJoined = new LinkedHashMap<>();

    private long lastScanTime = 0;
    private int pendingTransactionId = -1;
    private String lastCommandText = "";

    private static final long ENTRY_HIGHLIGHT_MS = 3000L;
    private static final long EXIT_HIGHLIGHT_MS = 3000L;

    public void tick(MinecraftClient mc) {
        if (!ConfigManager.settings.sectorScanEnabled) {
            if (!currentPlayers.isEmpty() || !recentlyJoined.isEmpty() || !recentlyLeft.isEmpty()) {
                currentPlayers.clear();
                recentlyJoined.clear();
                recentlyLeft.clear();
            }
            return;
        }

        if (mc.player == null || mc.getNetworkHandler() == null) return;

        long now = System.currentTimeMillis();

        // Usuń stare wpisy z recentlyLeft/Joined
        recentlyLeft.entrySet().removeIf(e -> now - e.getValue() > EXIT_HIGHLIGHT_MS);
        recentlyJoined.entrySet().removeIf(e -> now - e.getValue() > ENTRY_HIGHLIGHT_MS);

        if (now - lastScanTime >= SCAN_INTERVAL_MS) {
            lastScanTime = now;
            requestCompletions(mc);
        }
    }

    private void requestCompletions(MinecraftClient mc) {
        try {
            String cmd = "callback ";
            lastCommandText = cmd;
            // TransactionId +1 (Minecraft używa transactionId do pairowania odpowiedzi)
            pendingTransactionId = (pendingTransactionId + 1) & 0x7FFFFFFF;
            RequestCommandCompletionsC2SPacket packet =
                    new RequestCommandCompletionsC2SPacket(pendingTransactionId, cmd);
            mc.getNetworkHandler().sendPacket(packet);
        } catch (Throwable ignored) {}
    }

    /**
     * Wywoływane z mixina po otrzymaniu odpowiedzi z serwera.
     */
    public void onSuggestionsReceived(int completionId, Suggestions suggestions) {
        if (!ConfigManager.settings.sectorScanEnabled) return;
        if (suggestions == null) return;

        Set<String> newPlayers = new LinkedHashSet<>();
        for (Suggestion s : suggestions.getList()) {
            String txt = s.getText();
            if (txt == null) continue;
            // Walidacja nicku minecraft
            if (txt.matches("[A-Za-z0-9_]{2,16}")) {
                newPlayers.add(txt);
            }
        }

        long now = System.currentTimeMillis();

        // Wykryj nowych graczy (weszli do sektora)
        for (String nick : newPlayers) {
            if (!currentPlayers.contains(nick)) {
                recentlyJoined.put(nick, now);
                playJoinSound();
            }
        }

        // Wykryj graczy którzy wyszli
        for (String nick : currentPlayers) {
            if (!newPlayers.contains(nick)) {
                recentlyLeft.put(nick, now);
            }
        }

        currentPlayers.clear();
        currentPlayers.addAll(newPlayers);
    }

    private void playJoinSound() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);
        }
    }

    public Set<String> getCurrentPlayers() {
        return currentPlayers;
    }

    public Map<String, Long> getRecentlyLeft() {
        return recentlyLeft;
    }

    public Map<String, Long> getRecentlyJoined() {
        return recentlyJoined;
    }
}

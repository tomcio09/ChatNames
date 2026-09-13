package pl.chatnames.sector;

import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.c2s.play.RequestCommandCompletionsC2SPacket;
import net.minecraft.sound.SoundEvents;
import pl.chatnames.ChatNamesClient;
import pl.chatnames.config.ConfigManager;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Skanuje graczy w sektorze poprzez wysyłanie zapytań o autouzupełnianie komendy /callback .
 * Nowi gracze wyświetlani są w HUD (ChatNamesClient.sectorHud) z zielonym +,
 * a gdy ktoś opuści sektor - przez 3s pokazuje się czerwone -.
 */
public class SectorScanner {
    // 3 sekundy = ~60 ticków
    private static final int SCAN_INTERVAL_TICKS = 60;
    // Czas trzymania minusa (3 sekundy)
    private static final long LEAVE_DISPLAY_MS = 3_000L;
    // ID paczki żądania autouzupełnienia
    private static final int REQUEST_ID = 424242;

    private int tickCounter = 0;

    // Aktualnie widziani na sektorze
    private final Set<String> currentSet = ConcurrentHashMap.newKeySet();

    // Kolejność wejścia (do wyświetlania)
    private final LinkedHashMap<String, EntryState> displayList = new LinkedHashMap<>();

    // Timestamp otrzymania odpowiedzi (do timeout)
    private volatile long lastRequestTime = 0;

    public enum EntryType { PRESENT, LEFT }

    public static class EntryState {
        public String nick;
        public EntryType type;
        public long timestamp; // czas gdy zaznaczono jako LEFT

        public EntryState(String nick, EntryType type) {
            this.nick = nick;
            this.type = type;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public void tick(MinecraftClient mc) {
        if (!ConfigManager.global.sectorScanEnabled) {
            if (!displayList.isEmpty()) {
                displayList.clear();
                currentSet.clear();
            }
            return;
        }
        if (mc.player == null || mc.getNetworkHandler() == null) return;

        // Cleanup starych LEFT
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<String, EntryState>> it = displayList.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            if (e.getValue().type == EntryType.LEFT && now - e.getValue().timestamp > LEAVE_DISPLAY_MS) {
                it.remove();
            }
        }

        tickCounter++;
        if (tickCounter % SCAN_INTERVAL_TICKS == 0) {
            requestCompletions(mc);
        }
    }

    private void requestCompletions(MinecraftClient mc) {
        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null) return;
        try {
            String command = "callback ";
            RequestCommandCompletionsC2SPacket packet = new RequestCommandCompletionsC2SPacket(REQUEST_ID, command);
            handler.sendPacket(packet);
            lastRequestTime = System.currentTimeMillis();
        } catch (Throwable t) {
            ChatNamesClient.LOGGER.debug("SectorScanner: failed to send completions", t);
        }
    }

    /**
     * Wywoływane z Mixina na CommandSuggestionsS2CPacket
     */
    public void onCompletions(int transactionId, Suggestions suggestions) {
        if (transactionId != REQUEST_ID) return;
        if (!ConfigManager.global.sectorScanEnabled) return;

        List<Suggestion> list = suggestions.getList();
        Set<String> newSet = new HashSet<>();
        for (Suggestion s : list) {
            String txt = s.getText();
            if (txt == null) continue;
            // Filtrujemy nicki minecraft (2-16 znaków, alfanumeryczne + _)
            if (txt.matches("[A-Za-z0-9_]{2,16}")) {
                newSet.add(txt);
            }
        }

        // Wykryj nowych
        Set<String> added = new HashSet<>(newSet);
        added.removeAll(currentSet);

        // Wykryj tych którzy wyszli
        Set<String> removed = new HashSet<>(currentSet);
        removed.removeAll(newSet);

        MinecraftClient mc = ChatNamesClient.mc();

        synchronized (displayList) {
            for (String nick : added) {
                displayList.put(nick, new EntryState(nick, EntryType.PRESENT));
            }
            for (String nick : removed) {
                displayList.put(nick, new EntryState(nick, EntryType.LEFT));
            }
        }

        // Dźwięk dla nowych
        if (!added.isEmpty() && mc.player != null) {
            mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1.0F, 1.0F);
        }

        currentSet.clear();
        currentSet.addAll(newSet);
    }

    public LinkedHashMap<String, EntryState> getDisplayList() {
        synchronized (displayList) {
            return new LinkedHashMap<>(displayList);
        }
    }

    public void reset() {
        displayList.clear();
        currentSet.clear();
    }
}

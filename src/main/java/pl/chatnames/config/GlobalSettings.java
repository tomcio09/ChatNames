package pl.chatnames.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Ustawienia globalne (niezależne od serwera).
 */
public class GlobalSettings {
    public boolean sectorScanEnabled = false;
    public boolean sectorScanSound = true;

    public boolean tpRequestSound = true;
    public boolean tpRequestActionbar = true;

    // Powiadomienia dla graczy z itemami premium (netherite/elytra/custom model)
    public boolean premiumItemsSoundEnabled = true;
    // Powiadomienia dla graczy z itemami low-tier (diament/tridenty/iron)
    public boolean lowTierItemsSoundEnabled = false;

    // Lista nicków graczy do śledzenia w sektorze
    public List<String> sectorWatchList = new ArrayList<>();
}

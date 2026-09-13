package pl.chatnames.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Ustawienia globalne (niezależne od serwera).
 */
public class GlobalSettings {
    public boolean sectorScanEnabled = false;
    public boolean tpRequestSound = true;
    public boolean tpRequestActionbar = true;

    // Lista nicków graczy do śledzenia w sektorze (case-insensitive przy porównywaniu)
    public List<String> sectorWatchList = new ArrayList<>();
}

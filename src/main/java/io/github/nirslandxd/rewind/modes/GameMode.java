package io.github.nirslandxd.rewind.modes;

import java.util.Locale;

public enum GameMode {
    SURVIVAL(0, "Survival"),
    CREATIVE(1, "Creative"),
    SPECTATOR(3, "Spectator");

    public final int id;
    public final String label;

    GameMode(int id, String label) {
        this.id = id;
        this.label = label;
    }

    public String commandName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static GameMode fromSave(int id) {
        for (GameMode mode : values()) {
            if (mode.id == id) return mode;
        }
        return SURVIVAL;
    }
}

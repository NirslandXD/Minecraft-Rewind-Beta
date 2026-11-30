package net.minecraft.src;

public enum RewindGameMode {
    SURVIVAL(0, "Survival"),
    CREATIVE(1, "Creative"),
    SPECTATOR(3, "Spectator");

    public final int id;
    public final String label;

    RewindGameMode(int id, String label) {
        this.id = id;
        this.label = label;
    }

    public static RewindGameMode byId(int id) {
        for (RewindGameMode mode : values()) {
            if (mode.id == id) {
                return mode;
            }
        }
        return null;
    }

    public static RewindGameMode parse(String name) {
        for (RewindGameMode mode : values()) {
            if (mode.name().equalsIgnoreCase(name) || Integer.toString(mode.id).equals(name)) {
                return mode;
            }
        }
        return null;
    }

    public static boolean isSpectator(Object entity) {
        return entity instanceof EntityPlayer && ((EntityPlayer)entity).rewindMode() == SPECTATOR;
    }
}

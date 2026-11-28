package io.github.nirslandxd.rewind.modes;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;

public final class LocalModes {
    private LocalModes() {}

    public static GameMode mode(World world) {
        if (world == null || world.isRemote) return GameMode.SURVIVAL;
        return ((ModeData) world.method_262()).rewind$getMode();
    }

    public static GameMode mode(Entity entity) {
        return entity instanceof net.minecraft.entity.player.ClientPlayerEntity
            ? mode(entity.world) : GameMode.SURVIVAL;
    }
}

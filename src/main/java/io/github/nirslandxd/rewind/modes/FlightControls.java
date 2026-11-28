package io.github.nirslandxd.rewind.modes;

import net.minecraft.entity.LivingEntity;

public interface FlightControls {
    void rewind$changeSpeed(int direction);
    void rewind$spectate(LivingEntity target);
}

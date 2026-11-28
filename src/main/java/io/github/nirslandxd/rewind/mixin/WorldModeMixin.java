package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.ModeData;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.WorldProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldProperties.class)
public abstract class WorldModeMixin implements ModeData {
    @Unique private static final String REWIND_MODE_TAG = "RewindGameMode";
    @Unique private GameMode rewind$mode = GameMode.SURVIVAL;

    @Inject(method = "<init>(Lnet/minecraft/nbt/NbtCompound;)V", at = @At("RETURN"))
    private void rewind$load(NbtCompound data, CallbackInfo ci) {
        rewind$mode = GameMode.fromSave(data.getInt(REWIND_MODE_TAG));
    }

    @Inject(method = "<init>(Lnet/minecraft/world/WorldProperties;)V", at = @At("RETURN"))
    private void rewind$copy(WorldProperties source, CallbackInfo ci) {
        rewind$mode = ((ModeData) source).rewind$getMode();
    }

    @Inject(method = "updateProperties(Lnet/minecraft/nbt/NbtCompound;Lnet/minecraft/nbt/NbtCompound;)V", at = @At("RETURN"))
    private void rewind$save(NbtCompound data, NbtCompound player, CallbackInfo ci) {
        if (rewind$mode != GameMode.SURVIVAL) data.putInt(REWIND_MODE_TAG, rewind$mode.id);
    }

    @Override
    public GameMode rewind$getMode() {
        return rewind$mode;
    }

    @Override
    public void rewind$setMode(GameMode mode) {
        rewind$mode = mode;
    }
}

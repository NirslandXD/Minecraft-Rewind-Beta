package io.github.nirslandxd.rewind.mixin;

import io.github.nirslandxd.rewind.modes.Catalog;
import io.github.nirslandxd.rewind.modes.CreativeScreen;
import io.github.nirslandxd.rewind.modes.FlightControls;
import io.github.nirslandxd.rewind.modes.GameMode;
import io.github.nirslandxd.rewind.modes.LocalCommands;
import io.github.nirslandxd.rewind.modes.LocalModes;
import io.github.nirslandxd.rewind.modes.ModeSwitcher;
import io.github.nirslandxd.rewind.modes.RewindChatScreen;
import net.minecraft.class_212;
import net.minecraft.class_27;
import net.minecraft.class_585;
import net.minecraft.client.InteractionManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.GameOptions;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftModeMixin {
    @Shadow public ClientPlayerEntity player;
    @Shadow public World world;
    @Shadow public class_27 field_2823;
    @Shadow public GameOptions options;

    @Redirect(method = "tick()V",
        slice = @Slice(from = @At(value = "FIELD",
            target = "Lnet/minecraft/client/option/GameOptions;inventoryKey:Lnet/minecraft/client/option/KeyBinding;")),
        at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screen/Screen;)V"))
    private void rewind$inventory(Minecraft client, Screen screen) {
        if (screen instanceof class_585) {
            GameMode mode = LocalModes.mode(player);
            if (mode == GameMode.SPECTATOR) return;
            if (mode == GameMode.CREATIVE) screen = new CreativeScreen();
        }
        client.setScreen(screen != null && screen.getClass() == ChatScreen.class ? new RewindChatScreen() : screen);
    }

    @Redirect(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/ClientPlayerEntity;method_136(IZ)V"))
    private void rewind$switcher(ClientPlayerEntity player, int key, boolean pressed) {
        Minecraft client = (Minecraft) (Object) this;
        if (pressed && key == Keyboard.KEY_SLASH && client.currentScreen == null && world != null) {
            client.setScreen(new RewindChatScreen());
        } else if (pressed && !Keyboard.isRepeatEvent() && key == Keyboard.KEY_F4 && Keyboard.isKeyDown(Keyboard.KEY_F3)
            && client.currentScreen == null && new LocalCommands(client).permissionLevel() >= 2) {
            options.debugHud = !options.debugHud;
            client.setScreen(new ModeSwitcher(LocalModes.mode(player)));
        } else {
            player.method_136(key, pressed);
        }
    }

    @Redirect(method = "tick()V", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/Minecraft;isWorldRemote()Z"))
    private boolean rewind$allowLocalChat(Minecraft client) {
        return client.world != null;
    }

    @Redirect(method = "tick()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;method_692(I)V"))
    private void rewind$wheel(PlayerInventory inventory, int wheel) {
        if (LocalModes.mode(player) == GameMode.SPECTATOR) ((FlightControls) player).rewind$changeSpeed(Integer.signum(wheel));
        else inventory.method_692(wheel);
    }

    @Inject(method = "method_2107(I)V", at = @At("HEAD"), cancellable = true)
    private void rewind$click(int button, CallbackInfo ci) {
        if (LocalModes.mode(player) != GameMode.SPECTATOR) return;
        if (button == 0 && field_2823 != null && field_2823.field_1989 instanceof LivingEntity) {
            ((FlightControls) player).rewind$spectate((LivingEntity) field_2823.field_1989);
        }
        ci.cancel();
    }

    @Inject(method = "method_2110(IZ)V", at = @At("HEAD"), cancellable = true)
    private void rewind$continuousBreak(int button, boolean held, CallbackInfo ci) {
        if (LocalModes.mode(player) != GameMode.SURVIVAL) ci.cancel();
    }

    @Redirect(method = "method_2107(I)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/InteractionManager;method_1707(IIII)V"))
    private void rewind$instantBreak(InteractionManager manager, int x, int y, int z, int side) {
        if (LocalModes.mode(player) != GameMode.CREATIVE) {
            manager.method_1707(x, y, z, side);
            return;
        }
        int id = world.getBlockId(x, y, z);
        if (id != 0) {
            world.method_230(2001, x, y, z, id + world.method_1778(x, y, z) * 256);
            world.method_229(x, y, z, 0);
        }
    }

    @Inject(method = "method_2103()V", at = @At("HEAD"), cancellable = true)
    private void rewind$pickBlock(CallbackInfo ci) {
        GameMode mode = LocalModes.mode(player);
        if (mode == GameMode.SURVIVAL) return;
        ci.cancel();
        if (mode != GameMode.CREATIVE || field_2823 == null || field_2823.field_1983 != class_212.TILE) return;
        int x = field_2823.field_1984;
        int y = field_2823.field_1985;
        int z = field_2823.field_1986;
        ItemStack stack = Catalog.blockStack(world.getBlockId(x, y, z), world.method_1778(x, y, z));
        if (stack == null) return;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack existing = player.inventory.getStack(slot);
            if (existing != null && existing.itemId == stack.itemId && existing.getDamage() == stack.getDamage()) {
                player.inventory.selectedSlot = slot;
                return;
            }
        }
        player.inventory.setStack(player.inventory.selectedSlot, stack);
    }
}

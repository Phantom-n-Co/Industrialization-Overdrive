package dev.wp.industrialization_overdrive.mixin.mehatch;

import aztech.modern_industrialization.inventory.ConfigurableScreenHandler;
import dev.wp.industrialization_overdrive.machines.guicomponents.mehatch.MEHatchConfigSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConfigurableScreenHandler.class)
public abstract class ConfigurableScreenHandlerMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true, remap = false)
    private void io_clickConfigSlot(int slotIndex, int button, ClickType type, Player player, CallbackInfo ci) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (slotIndex < 0 || slotIndex >= menu.slots.size()
                || !(menu.slots.get(slotIndex) instanceof MEHatchConfigSlot slot)) {
            return;
        }
        ci.cancel();
        if (type == ClickType.PICKUP) slot.click(button, menu.getCarried());
    }
}

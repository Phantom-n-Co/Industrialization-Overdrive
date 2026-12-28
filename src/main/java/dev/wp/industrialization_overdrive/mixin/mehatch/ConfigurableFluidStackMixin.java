package dev.wp.industrialization_overdrive.mixin.mehatch;

import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchChannel;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ConfigurableFluidStack.class, remap = false)
public abstract class ConfigurableFluidStackMixin {
    @ModifyReturnValue(method = "getCapacity", at = @At("RETURN"))
    private long io_channelCapacity(long original) {
        MEHatchChannel channel = MEHatchSlot.channelOf((ConfigurableFluidStack) (Object) this);
        return channel == null ? original : channel.shownCapacity();
    }

    @ModifyReturnValue(method = "getRemainingSpace", at = @At("RETURN"))
    private long io_channelRemainingSpace(long original) {
        ConfigurableFluidStack self = (ConfigurableFluidStack) (Object) this;
        MEHatchChannel channel = MEHatchSlot.channelOf(self);
        return channel == null ? original : channel.remainingCapacity(self);
    }
}

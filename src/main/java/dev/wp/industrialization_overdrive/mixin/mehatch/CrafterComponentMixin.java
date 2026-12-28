package dev.wp.industrialization_overdrive.mixin.mehatch;

import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchSlot;
import aztech.modern_industrialization.machines.components.CrafterComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CrafterComponent.class, remap = false)
public abstract class CrafterComponentMixin {
    @ModifyExpressionValue(method = "putItemOutputs",
            at = @At(value = "INVOKE",
                    target = "Laztech/modern_industrialization/thirdparty/fabrictransfer/api/item/ItemVariant;getMaxStackSize()I"))
    private int io_unlimitedChannelOutput(int original, @Local ConfigurableItemStack stack) {
        return MEHatchSlot.channelOf(stack) == null ? original : Integer.MAX_VALUE;
    }
}

package dev.wp.industrialization_overdrive.mixin.mehatch;

import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchSlot;
import net.swedz.tesseract.neoforge.compat.mi.helper.CrafterComponentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CrafterComponentHelper.class, remap = false)
public abstract class CrafterComponentHelperMixin {
    @ModifyExpressionValue(method = "putItemOutputs(Laztech/modern_industrialization/machines/recipe/MachineRecipe;ZZLnet/swedz/tesseract/neoforge/compat/mi/helper/CrafterComponentHelper$CommonBehavior;Laztech/modern_industrialization/machines/components/CrafterComponent$Inventory;I)Z",
            at = @At(value = "INVOKE",
                    target = "Laztech/modern_industrialization/thirdparty/fabrictransfer/api/item/ItemVariant;getMaxStackSize()I"))
    private static int io_unlimitedChannelOutput(int original, @Local ConfigurableItemStack stack) {
        return MEHatchSlot.channelOf(stack) == null ? original : Integer.MAX_VALUE;
    }
}

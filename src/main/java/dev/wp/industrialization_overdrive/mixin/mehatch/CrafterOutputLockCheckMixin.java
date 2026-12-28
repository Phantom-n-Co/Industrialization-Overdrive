package dev.wp.industrialization_overdrive.mixin.mehatch;

import aztech.modern_industrialization.inventory.AbstractConfigurableStack;
import aztech.modern_industrialization.machines.components.CrafterComponent;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchSlot;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.AbstractModularCrafterComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = {CrafterComponent.class, AbstractModularCrafterComponent.class}, remap = false)
public abstract class CrafterOutputLockCheckMixin {
    @WrapOperation(method = "areAllSlotsLocked",
            at = @At(value = "INVOKE",
                    target = "Laztech/modern_industrialization/inventory/AbstractConfigurableStack;canPlayerLock()Z"))
    private static boolean io_channelsAreLockable(AbstractConfigurableStack<?, ?> stack, Operation<Boolean> original) {
        return MEHatchSlot.channelOf(stack) != null || original.call(stack);
    }
}

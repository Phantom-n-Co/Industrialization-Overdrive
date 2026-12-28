package dev.wp.industrialization_overdrive.mixin.mehatch;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchDemand;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.multiplied.MultipliedCrafterComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = MultipliedCrafterComponent.class, remap = false)
public abstract class MultipliedCrafterComponentMixin {
    @Shadow
    public abstract int getMaxMultiplier();

    @WrapMethod(method = "lockRecipe")
    private void io_lockRecipeForFullBatch(ResourceLocation recipeId, Inventory inventory, Operation<Void> original) {
        MEHatchDemand.withBatchSize(getMaxMultiplier(), () -> original.call(recipeId, inventory));
    }
}

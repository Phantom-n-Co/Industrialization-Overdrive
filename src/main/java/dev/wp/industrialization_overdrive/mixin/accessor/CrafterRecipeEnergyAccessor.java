package dev.wp.industrialization_overdrive.mixin.accessor;

import aztech.modern_industrialization.machines.components.CrafterComponent;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.AbstractModularCrafterComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = {CrafterComponent.class, AbstractModularCrafterComponent.class}, remap = false)
public interface CrafterRecipeEnergyAccessor {
    @Accessor("recipeEnergy")
    long io_getRecipeEnergy();

    @Invoker("getRecipeMaxEu")
    long io_invokeGetRecipeMaxEu(long recipeEu, long totalEu, int efficiencyTicks);
}

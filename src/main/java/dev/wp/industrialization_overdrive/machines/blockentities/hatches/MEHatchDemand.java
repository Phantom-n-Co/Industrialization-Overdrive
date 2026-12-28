package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import aztech.modern_industrialization.api.machine.component.CrafterAccess;
import aztech.modern_industrialization.api.machine.holder.CrafterComponentHolder;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import com.google.common.math.LongMath;
import dev.wp.industrialization_overdrive.IO;
import dev.wp.industrialization_overdrive.mixin.accessor.CrafterRecipeEnergyAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.swedz.tesseract.neoforge.compat.mi.api.ActiveRecipeHolder;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.multiplied.MultipliedCrafterComponent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class MEHatchDemand {
    private static int lockedBatchSize = 1;

    private long holdUntil = Long.MIN_VALUE;

    public static void withBatchSize(int batchSize, Runnable lock) {
        int previous = lockedBatchSize;
        lockedBatchSize = Math.max(1, batchSize);
        try {
            lock.run();
        } finally {
            lockedBatchSize = previous;
        }
    }

    static int lockedBatchSize() {
        return lockedBatchSize;
    }

    void update(Level level, @Nullable BlockPos controllerPos, boolean enabled, int interval,
            List<MEHatchChannel> channels, MEHatchPulls pulls) {
        Cycle cycle = enabled ? runningCycle(level, controllerPos) : null;
        long now = level.getGameTime();
        if (cycle != null) {
            holdUntil = now + (long) IO.config().meHatches().smartPullHoldIntervals() * interval;
            long cycles = Math.ceilDiv(interval, cycle.ticks()) + 1;
            channels.forEach(channel -> channel.setDemand(cycle.demand(channel.config(), cycles), pulls));
        } else if (!enabled || now >= holdUntil) {
            channels.forEach(channel -> channel.setDemand(0L, pulls));
        }
    }

    private static @Nullable Cycle runningCycle(Level level, @Nullable BlockPos controllerPos) {
        if (controllerPos == null || !level.isLoaded(controllerPos)
                || !(level.getBlockEntity(controllerPos) instanceof CrafterComponentHolder holder)) {
            return null;
        }
        CrafterAccess crafter = holder.getCrafterComponent();
        if (crafter == null || !crafter.hasActiveRecipe()
                || !(crafter instanceof ActiveRecipeHolder<?> recipes)
                || !(crafter instanceof CrafterRecipeEnergyAccessor energy)
                || !(recipes.getActiveRecipe() instanceof RecipeHolder<?> recipeHolder)
                || !(recipeHolder.value() instanceof MachineRecipe recipe)) {
            return null;
        }
        long total = energy.io_getRecipeEnergy();
        long peakPerTick = Math.max(crafter.getCurrentRecipeEu(),
                energy.io_invokeGetRecipeMaxEu(recipeEuCost(recipes), total, crafter.getMaxEfficiencyTicks()));
        if (peakPerTick <= 0 || total <= 0) return null;
        int batch = crafter instanceof MultipliedCrafterComponent multiplied ? Math.max(1, multiplied.getMaxMultiplier()) : 1;
        return new Cycle(recipe, Math.ceilDiv(total, peakPerTick), batch);
    }

    private static <R> long recipeEuCost(ActiveRecipeHolder<R> recipes) {
        return recipes.getRecipeEuCost(recipes.getActiveRecipe());
    }

    private record Cycle(MachineRecipe recipe, long ticks, int batch) {
        long demand(@Nullable GenericStack config, long cycles) {
            if (config == null) return 0L;
            long perBatch = 0L;
            if (config.what() instanceof AEItemKey item) {
                ItemStack stack = item.toStack();
                for (MachineRecipe.ItemInput input : recipe.itemInputs) {
                    if (input.matches(stack)) perBatch += input.amount() * (input.probability() == 0F ? 1L : cycles);
                }
            } else if (config.what() instanceof AEFluidKey fluid) {
                FluidStack stack = fluid.toStack(1);
                for (MachineRecipe.FluidInput input : recipe.fluidInputs) {
                    if (input.fluid().test(stack)) perBatch += input.amount() * (input.probability() == 0F ? 1L : cycles);
                }
            }
            return Math.min(LongMath.saturatedMultiply(perBatch, batch),
                    MEHatchInventories.maxAmount(config.what() instanceof AEFluidKey));
        }
    }
}

package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import aztech.modern_industrialization.inventory.AbstractConfigurableStack;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.inventory.MIInventory;
import aztech.modern_industrialization.inventory.SlotPositions;
import aztech.modern_industrialization.machines.gui.MachineGuiParameters;
import dev.wp.industrialization_overdrive.mixin.accessor.AbstractConfigurableStackAccessor;
import dev.wp.industrialization_overdrive.mixin.accessor.ConfigurableItemStackAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;

public final class MEHatchInventories {
    private static final int ME_GUI_HEIGHT_SINGLE = 184;
    private static final int ME_GUI_HEIGHT_MIXED = 246;

    private static final int ME_GUI_PLAYER_INVENTORY_OFFSET = 84;

    public static final int CHANNEL_COUNT = 9;

    public static final long UNCONFIGURED_FLUID_CAPACITY = 0L;

    public static final long OUTPUT_FLUID_CAPACITY = Integer.MAX_VALUE * 1000L;

    public static final int UNCAPPED_ITEM_CAPACITY = Integer.MAX_VALUE;

    private MEHatchInventories() {
    }

    public static int stockY(boolean fluid, boolean mixed) {
        return mixed && fluid ? 133 : 71;
    }

    public static MachineGuiParameters guiParameters(ResourceLocation machineId, MEHatchType hatchType) {
        int height = hatchType == MEHatchType.MIXED ? ME_GUI_HEIGHT_MIXED : ME_GUI_HEIGHT_SINGLE;
        MachineGuiParameters.Builder builder = new MachineGuiParameters.Builder(machineId, false).backgroundHeight(height);
        builder.playerInventoryY = height - ME_GUI_PLAYER_INVENTORY_OFFSET;
        return builder.build();
    }

    public static MIInventory create(MEHatchType hatchType, boolean input) {
        List<ConfigurableItemStack> itemStacks = new ArrayList<>();
        List<ConfigurableFluidStack> fluidStacks = new ArrayList<>();
        SlotPositions.Builder itemPositions = new SlotPositions.Builder();
        SlotPositions.Builder fluidPositions = new SlotPositions.Builder();
        boolean mixed = hatchType == MEHatchType.MIXED;

        if (hatchType.handlesItems()) {
            for (int i = 0; i < CHANNEL_COUNT; i++) {
                itemStacks.add(normalize(input
                        ? ConfigurableItemStack.standardInputSlot()
                        : ConfigurableItemStack.standardOutputSlot(), input));
            }
            itemPositions.addSlots(8, stockY(false, mixed), CHANNEL_COUNT, 1);
        }

        if (hatchType.handlesFluids()) {
            for (int i = 0; i < CHANNEL_COUNT; i++) {
                fluidStacks.add(normalize(input
                        ? ConfigurableFluidStack.standardInputSlot(UNCONFIGURED_FLUID_CAPACITY)
                        : ConfigurableFluidStack.standardOutputSlot(OUTPUT_FLUID_CAPACITY), input));
            }
            fluidPositions.addSlots(8, stockY(true, mixed), CHANNEL_COUNT, 1);
        }

        return new MIInventory(itemStacks, fluidStacks, itemPositions.build(), fluidPositions.build());
    }

    public static <T extends AbstractConfigurableStack<?, ?>> T normalize(T stack, boolean input) {
        AbstractConfigurableStackAccessor accessor = (AbstractConfigurableStackAccessor) stack;
        accessor.io_setPlayerInsert(false);
        accessor.io_setPlayerExtract(false);
        accessor.io_setPlayerLockable(false);
        if (stack instanceof ConfigurableItemStack itemStack) {
            uncapItemCapacity(itemStack);
            if (input) {
                lock(itemStack, Items.AIR);
            }
        } else if (stack instanceof ConfigurableFluidStack fluidStack && input) {
            lock(fluidStack, Fluids.EMPTY);
        }
        return stack;
    }

    public static void uncapItemCapacity(ConfigurableItemStack stack) {
        if (stack.getAdjustedCapacity() != UNCAPPED_ITEM_CAPACITY) {
            ((ConfigurableItemStackAccessor) stack).io_setAdjustedCapacity(UNCAPPED_ITEM_CAPACITY);
            ((AbstractConfigurableStackAccessor) stack).io_notifyListeners();
        }
    }

    public static void lock(AbstractConfigurableStack<?, ?> stack, Object instance) {
        if (stack.isPlayerLocked() && stack.getLockedInstance() == instance) {
            return;
        }
        if (stack.isMachineLocked() && stack.getLockedInstance() != instance) {
            return;
        }
        if (!stack.isResourceBlank() && stack.getResource().getObject() != instance) {
            return;
        }
        AbstractConfigurableStackAccessor accessor = (AbstractConfigurableStackAccessor) stack;
        accessor.io_setPlayerLocked(true);
        accessor.io_setLockedInstance(instance);
        accessor.io_notifyListeners();
    }
}

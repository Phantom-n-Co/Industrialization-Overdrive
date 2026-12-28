package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import aztech.modern_industrialization.inventory.AbstractConfigurableStack;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.inventory.MIInventory;
import aztech.modern_industrialization.inventory.SlotPositions;
import aztech.modern_industrialization.machines.gui.MachineGuiParameters;
import dev.wp.industrialization_overdrive.mixin.accessor.AbstractConfigurableStackAccessor;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public final class MEHatchInventories {
    public static final int CHANNEL_COUNT = 9;

    public static final long MAX_ITEM_AMOUNT = Integer.MAX_VALUE;
    public static final long MAX_FLUID_AMOUNT = Integer.MAX_VALUE * 1000L;

    private static final int GUI_HEIGHT_SINGLE = 184;
    private static final int GUI_HEIGHT_MIXED = 246;
    private static final int GUI_PLAYER_INVENTORY_OFFSET = 84;

    private static final int CHANNEL_X = 8;
    private static final int CHANNEL_WIDTH = 18;

    private MEHatchInventories() {
    }

    public static long maxAmount(boolean fluid) {
        return fluid ? MAX_FLUID_AMOUNT : MAX_ITEM_AMOUNT;
    }

    public static int channelX(int channel) {
        return CHANNEL_X + channel * CHANNEL_WIDTH;
    }

    public static int channelAt(int slotX) {
        return (slotX - CHANNEL_X) / CHANNEL_WIDTH;
    }

    public static int stockY(boolean fluid, boolean mixed) {
        return mixed && fluid ? 133 : 71;
    }

    public static int configY(boolean fluid, boolean mixed) {
        return stockY(fluid, mixed) - 18;
    }

    static MachineGuiParameters guiParameters(ResourceLocation machineId, MEHatchType hatchType) {
        int height = hatchType == MEHatchType.MIXED ? GUI_HEIGHT_MIXED : GUI_HEIGHT_SINGLE;
        MachineGuiParameters.Builder builder = new MachineGuiParameters.Builder(machineId, false).backgroundHeight(height);
        builder.playerInventoryY = height - GUI_PLAYER_INVENTORY_OFFSET;
        return builder.build();
    }

    static MIInventory create(MEHatchType hatchType, boolean input) {
        List<ConfigurableItemStack> items = new ArrayList<>();
        List<ConfigurableFluidStack> fluids = new ArrayList<>();
        SlotPositions.Builder itemPositions = new SlotPositions.Builder();
        SlotPositions.Builder fluidPositions = new SlotPositions.Builder();
        boolean mixed = hatchType == MEHatchType.MIXED;

        if (hatchType.handlesItems()) {
            for (int i = 0; i < CHANNEL_COUNT; i++) {
                items.add(machineOnly(input
                        ? ConfigurableItemStack.standardInputSlot()
                        : ConfigurableItemStack.standardOutputSlot()));
            }
            itemPositions.addSlots(CHANNEL_X, stockY(false, mixed), CHANNEL_COUNT, 1);
        }
        if (hatchType.handlesFluids()) {
            for (int i = 0; i < CHANNEL_COUNT; i++) {
                fluids.add(machineOnly(input
                        ? ConfigurableFluidStack.standardInputSlot(MAX_FLUID_AMOUNT)
                        : ConfigurableFluidStack.standardOutputSlot(MAX_FLUID_AMOUNT)));
            }
            fluidPositions.addSlots(CHANNEL_X, stockY(true, mixed), CHANNEL_COUNT, 1);
        }
        return new MIInventory(items, fluids, itemPositions.build(), fluidPositions.build());
    }

    private static <T extends AbstractConfigurableStack<?, ?>> T machineOnly(T stack) {
        AbstractConfigurableStackAccessor accessor = (AbstractConfigurableStackAccessor) stack;
        accessor.io_setPlayerInsert(false);
        accessor.io_setPlayerExtract(false);
        accessor.io_setPlayerLockable(false);
        return stack;
    }
}

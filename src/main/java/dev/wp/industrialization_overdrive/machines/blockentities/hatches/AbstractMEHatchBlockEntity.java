package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.inventory.MIInventory;
import aztech.modern_industrialization.machines.BEP;
import aztech.modern_industrialization.machines.components.OrientationComponent;
import aztech.modern_industrialization.machines.multiblocks.HatchBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.HatchType;
import aztech.modern_industrialization.machines.multiblocks.HatchTypes;
import dev.wp.industrialization_overdrive.IOHatchTypes;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public abstract class AbstractMEHatchBlockEntity extends HatchBlockEntity {
    protected final MEHatchType hatchType;
    protected final boolean input;
    protected final MIInventory inventory;

    protected AbstractMEHatchBlockEntity(BEP bep, ResourceLocation machineId, MEHatchType hatchType, boolean input) {
        super(bep, MEHatchInventories.guiParameters(machineId, hatchType), OrientationComponent.Params.noFacing(false, false));
        this.hatchType = hatchType;
        this.input = input;
        this.inventory = MEHatchInventories.create(hatchType, input);
        registerComponents(inventory);
    }

    public final boolean isInput() {
        return input;
    }

    @Override
    public final HatchType getHatchType() {
        return switch (hatchType) {
            case ITEM -> input ? HatchTypes.ITEM_INPUT : HatchTypes.ITEM_OUTPUT;
            case FLUID -> input ? HatchTypes.FLUID_INPUT : HatchTypes.FLUID_OUTPUT;
            case MIXED -> input ? IOHatchTypes.MIXED_INPUT : IOHatchTypes.MIXED_OUTPUT;
        };
    }

    @Override
    public final boolean upgradesToSteel() {
        return false;
    }

    @Override
    public final MIInventory getInventory() {
        return inventory;
    }

    @Override
    public final void appendItemInputs(List<ConfigurableItemStack> list) {
        if (input) list.addAll(inventory.getItemStacks());
    }

    @Override
    public final void appendItemOutputs(List<ConfigurableItemStack> list) {
        if (!input) list.addAll(inventory.getItemStacks());
    }

    @Override
    public final void appendFluidInputs(List<ConfigurableFluidStack> list) {
        if (input) list.addAll(inventory.getFluidStacks());
    }

    @Override
    public final void appendFluidOutputs(List<ConfigurableFluidStack> list) {
        if (!input) list.addAll(inventory.getFluidStacks());
    }
}

package dev.wp.industrialization_overdrive.machines.guicomponents.mehatch;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.GenericStack;
import aztech.modern_industrialization.compat.viewer.ReiDraggable;
import aztech.modern_industrialization.inventory.BackgroundRenderedSlot;
import aztech.modern_industrialization.inventory.SlotGroup;
import aztech.modern_industrialization.machines.gui.GuiComponent;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.fluid.FluidVariant;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.item.ItemVariant;
import aztech.modern_industrialization.util.Simulation;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchBlockEntity;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchInventories;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import org.jetbrains.annotations.Nullable;

public final class MEHatchConfigSlot extends Slot implements ReiDraggable, BackgroundRenderedSlot {
    private final @Nullable MEHatchBlockEntity hatch;
    private final boolean fluid;
    private final int channel;

    private MEHatchConfigSlot(@Nullable MEHatchBlockEntity hatch, boolean fluid, int channel, int y) {
        super(new SimpleContainer(1), 0, MEHatchInventories.channelX(channel), y);
        this.hatch = hatch;
        this.fluid = fluid;
        this.channel = channel;
    }

    static void addRows(GuiComponent.MenuFacade menu, @Nullable MEHatchBlockEntity hatch, boolean items, boolean fluids) {
        if (items) addRow(menu, hatch, false, fluids);
        if (fluids) addRow(menu, hatch, true, items);
    }

    private static void addRow(GuiComponent.MenuFacade menu, @Nullable MEHatchBlockEntity hatch, boolean fluid, boolean mixed) {
        int y = MEHatchInventories.configY(fluid, mixed);
        for (int channel = 0; channel < MEHatchInventories.CHANNEL_COUNT; channel++) {
            menu.addSlotToMenu(new MEHatchConfigSlot(hatch, fluid, channel, y), SlotGroup.CONFIGURABLE_STACKS);
        }
    }

    public boolean isFluid() {
        return fluid;
    }

    public int getChannel() {
        return channel;
    }

    public void click(int button, ItemStack carried) {
        if (button == 1 || button == 0 && carried.isEmpty()) {
            assign(null);
        } else if (button == 0) {
            GenericStack resource = fluid
                    ? GenericStack.fromFluidStack(FluidUtil.getFluidContained(carried).orElse(FluidStack.EMPTY))
                    : GenericStack.fromItemStack(carried);
            if (resource != null) assign(resource);
        }
    }

    private boolean assign(@Nullable GenericStack resource) {
        return hatch == null || hatch.setConfigFromServer(fluid, channel, resource);
    }

    @Override
    public boolean dragItem(ItemVariant item, Simulation simulation) {
        return !fluid && !item.isBlank()
                && (simulation.isSimulating() || assign(GenericStack.fromItemStack(item.toStack(1))));
    }

    @Override
    public boolean dragFluid(FluidVariant resource, Simulation simulation) {
        return fluid && !resource.isBlank()
                && (simulation.isSimulating() || assign(GenericStack.fromFluidStack(resource.toStack(AEFluidKey.AMOUNT_BUCKET))));
    }

    @Override
    public ItemStack getItem() {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean hasItem() {
        return false;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }

    @Override
    public ItemStack remove(int amount) {
        return ItemStack.EMPTY;
    }

    @Override
    public void set(ItemStack stack) {
    }

    @Override
    public void setChanged() {
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}

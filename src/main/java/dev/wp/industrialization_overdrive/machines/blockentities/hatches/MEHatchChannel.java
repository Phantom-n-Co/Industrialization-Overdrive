package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.MEStorage;
import aztech.modern_industrialization.inventory.AbstractConfigurableStack;
import aztech.modern_industrialization.inventory.ConfigurableFluidStack;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.fluid.FluidVariant;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.item.ItemVariant;
import com.google.common.math.LongMath;
import dev.wp.industrialization_overdrive.mixin.accessor.AbstractConfigurableStackAccessor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

public final class MEHatchChannel {
    private final MEHatchBlockEntity hatch;
    private final boolean fluid;
    private final int index;

    private AbstractConfigurableStack<?, ?> slot;
    private long demand;

    private @Nullable Object keyedResource;
    private @Nullable AEKey key;

    MEHatchChannel(MEHatchBlockEntity hatch, boolean fluid, int index) {
        this.hatch = hatch;
        this.fluid = fluid;
        this.index = index;
    }

    public static @Nullable AEKey keyOf(@Nullable Object instance) {
        if (instance instanceof Fluid fluid) return fluid == Fluids.EMPTY ? null : AEFluidKey.of(fluid);
        return instance instanceof Item item && item != Items.AIR ? AEItemKey.of(item) : null;
    }

    void bind() {
        slot = fluid ? hatch.getInventory().getFluidStacks().get(index) : hatch.getInventory().getItemStacks().get(index);
        ((MEHatchSlot) slot).io_setMEHatchChannel(this);
        if (slot instanceof ConfigurableFluidStack tank) tank.setCapacity(MEHatchInventories.MAX_FLUID_AMOUNT);
    }

    void rulesChanged() {
        demand = 0L;
        AbstractConfigurableStackAccessor accessor = (AbstractConfigurableStackAccessor) slot;
        accessor.io_setPlayerLocked(false);
        if (!slot.isMachineLocked()) accessor.io_setLockedInstance(null);
        accessor.io_notifyListeners();
    }

    boolean isFluid() {
        return fluid;
    }

    @Nullable GenericStack config() {
        return hatch.getConfig(fluid, index);
    }

    void setDemand(long demand, MEHatchPulls pulls) {
        if (this.demand == demand) return;
        long before = missing();
        this.demand = demand;
        GenericStack config = config();
        if (config != null) pulls.adjust(hatch.getPriority(), config.what(), missing() - before);
    }

    long target() {
        GenericStack config = config();
        return config == null ? 0L : Math.max(config.amount(), demand);
    }

    long amount() {
        return slot.getAmount();
    }

    @Nullable AEKey key() {
        if (slot.isResourceBlank() || slot.getAmount() <= 0) return null;
        if (slot.getResource() != keyedResource) {
            keyedResource = slot.getResource();
            key = slot instanceof ConfigurableFluidStack tank
                    ? AEFluidKey.of(tank.getResource().toStack(1))
                    : AEItemKey.of(((ConfigurableItemStack) slot).getResource().toStack());
            GenericStack config = config();
            if (config != null && config.what().equals(key)) key = config.what();
        }
        return key;
    }

    @Nullable GenericStack stock() {
        AEKey key = key();
        return key == null ? null : new GenericStack(key, amount());
    }

    public boolean isRestricted() {
        return hatch.isRestricted();
    }

    public @Nullable Object lock() {
        if (!isRestricted()) return null;
        GenericStack config = config();
        if (config == null) return fluid ? Fluids.EMPTY : Items.AIR;
        return config.what().getPrimaryKey();
    }

    public boolean allows(Object instance) {
        Object lock = lock();
        return lock == null || lock == instance;
    }

    private long capacity() {
        return hatch.isInput() ? target() : hatch.acceptsOutput(this) ? MEHatchInventories.maxAmount(fluid) : 0L;
    }

    public long shownCapacity() {
        return Math.max(amount(), capacity());
    }

    public long remainingCapacity(AbstractConfigurableStack<?, ?> stack) {
        long capacity = stack.isMachineLocked() ? MEHatchInventories.maxAmount(fluid) : capacity();
        return Math.max(0L, capacity - stack.getAmount());
    }

    public boolean configureForRecipe(Object instance, long amount) {
        AEKey key = keyOf(instance);
        return config() == null && key != null && hatch.setConfigFromServer(fluid, index,
                new GenericStack(key, LongMath.saturatedMultiply(amount, MEHatchDemand.lockedBatchSize())));
    }

    private long missing() {
        GenericStack config = config();
        return config == null ? 0L : Math.max(0L, target() - (config.what().equals(key()) ? amount() : 0L));
    }

    void countMissing(MEHatchPulls pulls, int priority) {
        long missing = missing();
        if (missing > 0) pulls.adjust(priority, config().what(), missing);
    }

    void pull(MEStorage network, MEHatchPulls pulls, long gameTime, IActionSource source) {
        GenericStack config = config();
        AEKey held = key();
        if (held != null && (config == null || !held.equals(config.what()))) {
            push(network, amount(), source);
            if (amount() > 0) return;
        }
        if (config == null) return;

        long wanted = target() - amount();
        if (wanted < 0) push(network, -wanted, source);
        if (wanted <= 0) return;

        AEKey key = config.what();
        long reserved = pulls.reservedAbove(hatch.getPriority(), key, gameTime);
        if (reserved > 0) {
            wanted = Math.min(wanted, network.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source) - reserved);
        }
        long pulled = wanted <= 0 ? 0L : network.extract(key, wanted, Actionable.MODULATE, source);
        if (pulled <= 0) return;
        if (slot instanceof ConfigurableFluidStack tank) {
            tank.setKey(FluidVariant.of(((AEFluidKey) key).toStack(1)));
        } else {
            ((ConfigurableItemStack) slot).setKey(ItemVariant.of(((AEItemKey) key).toStack()));
        }
        slot.increment(pulled);
        pulls.adjust(hatch.getPriority(), key, -pulled);
    }

    void push(MEStorage storage, long amount, IActionSource source) {
        AEKey key = key();
        if (key == null) return;
        long inserted = storage.insert(key, amount, Actionable.MODULATE, source);
        if (inserted > 0) slot.decrement(inserted);
    }

    boolean fitsInto(MEStorage storage, IActionSource source) {
        AEKey key = key();
        return key == null || storage.insert(key, amount(), Actionable.SIMULATE, source) >= amount();
    }

    long discardAbove(long limit) {
        long excess = amount() - limit;
        if (excess <= 0) return 0L;
        slot.decrement(excess);
        return excess;
    }

    int maxStackSize() {
        return slot instanceof ConfigurableItemStack stack ? stack.getResource().getMaxStackSize() : 0;
    }
}

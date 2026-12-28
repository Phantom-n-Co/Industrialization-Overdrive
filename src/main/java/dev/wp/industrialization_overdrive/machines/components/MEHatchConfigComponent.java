package dev.wp.industrialization_overdrive.machines.components;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import aztech.modern_industrialization.machines.MachineComponent;
import dev.wp.industrialization_overdrive.IO;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchInventories;
import dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchType;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Objects;

public final class MEHatchConfigComponent implements MachineComponent.ServerOnly {
    public static final int MAX_TRANSFER_INTERVAL = 1200;

    private static final String ITEM_CONFIGS_KEY = "meItemConfigs";
    private static final String FLUID_CONFIGS_KEY = "meFluidConfigs";
    private static final String TRANSFER_INTERVAL_KEY = "meTransferInterval";
    private static final String SMART_PULL_KEY = "meSmartPull";
    private static final String STORAGE_MODE_KEY = "meStorageMode";
    private static final String PRIORITY_KEY = "mePriority";

    private final MEHatchType hatchType;
    private final boolean input;
    private final Runnable onRead;

    private final @Nullable GenericStack[] itemConfigs = new GenericStack[MEHatchInventories.CHANNEL_COUNT];
    private final @Nullable GenericStack[] fluidConfigs = new GenericStack[MEHatchInventories.CHANNEL_COUNT];

    private int transferInterval = IO.config().meHatches().transferIntervalTicks();
    private boolean smartPull = true;
    private boolean storageMode;
    private int priority;

    public MEHatchConfigComponent(MEHatchType hatchType, boolean input, Runnable onRead) {
        this.hatchType = hatchType;
        this.input = input;
        this.onRead = onRead;
    }

    private @Nullable GenericStack[] configs(boolean fluid) {
        return fluid ? fluidConfigs : itemConfigs;
    }

    public boolean hasConfig() {
        return Arrays.stream(itemConfigs).anyMatch(Objects::nonNull) || Arrays.stream(fluidConfigs).anyMatch(Objects::nonNull);
    }

    public @Nullable GenericStack getConfig(boolean fluid, int index) {
        return index >= 0 && index < MEHatchInventories.CHANNEL_COUNT ? configs(fluid)[index] : null;
    }

    public boolean setConfig(boolean fluid, int index, @Nullable GenericStack config) {
        if (index < 0 || index >= MEHatchInventories.CHANNEL_COUNT
                || !(fluid ? hatchType.handlesFluids() : hatchType.handlesItems())) {
            return false;
        }
        if (config == null || config.amount() <= 0) {
            configs(fluid)[index] = null;
            return true;
        }
        if (!(fluid ? config.what() instanceof AEFluidKey : config.what() instanceof AEItemKey)) return false;
        long amount = input ? Math.min(config.amount(), MEHatchInventories.maxAmount(fluid)) : 1L;
        configs(fluid)[index] = new GenericStack(config.what(), amount);
        return true;
    }

    public int getTransferInterval() {
        return transferInterval;
    }

    public void setTransferInterval(int ticks) {
        transferInterval = Math.clamp(ticks, 1, MAX_TRANSFER_INTERVAL);
    }

    public boolean isSmartPull() {
        return input && smartPull;
    }

    public void setSmartPull(boolean smartPull) {
        this.smartPull = smartPull;
    }

    public boolean isStorageMode() {
        return !input && storageMode;
    }

    public void setStorageMode(boolean storageMode) {
        this.storageMode = storageMode;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    @Override
    public void writeNbt(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(ITEM_CONFIGS_KEY, writeConfigs(false, registries));
        tag.put(FLUID_CONFIGS_KEY, writeConfigs(true, registries));
        tag.putInt(TRANSFER_INTERVAL_KEY, transferInterval);
        tag.putBoolean(SMART_PULL_KEY, smartPull);
        tag.putBoolean(STORAGE_MODE_KEY, storageMode);
        tag.putInt(PRIORITY_KEY, priority);
    }

    @Override
    public void readNbt(CompoundTag tag, HolderLookup.Provider registries, boolean isUpgradingMachine) {
        readConfigs(false, tag.getList(ITEM_CONFIGS_KEY, Tag.TAG_COMPOUND), registries);
        readConfigs(true, tag.getList(FLUID_CONFIGS_KEY, Tag.TAG_COMPOUND), registries);
        if (tag.contains(TRANSFER_INTERVAL_KEY)) setTransferInterval(tag.getInt(TRANSFER_INTERVAL_KEY));
        if (tag.contains(SMART_PULL_KEY)) smartPull = tag.getBoolean(SMART_PULL_KEY);
        if (tag.contains(STORAGE_MODE_KEY)) storageMode = tag.getBoolean(STORAGE_MODE_KEY);
        if (tag.contains(PRIORITY_KEY)) priority = tag.getInt(PRIORITY_KEY);
        onRead.run();
    }

    private ListTag writeConfigs(boolean fluid, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (GenericStack config : configs(fluid)) {
            list.add(GenericStack.writeTag(registries, config));
        }
        return list;
    }

    private void readConfigs(boolean fluid, ListTag stored, HolderLookup.Provider registries) {
        for (int index = 0; index < MEHatchInventories.CHANNEL_COUNT; index++) {
            setConfig(fluid, index, readConfig(stored.getCompound(index), registries));
        }
    }

    private static @Nullable GenericStack readConfig(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag.isEmpty()) return null;
        try {
            return GenericStack.readTag(registries, tag);
        } catch (RuntimeException e) {
            IO.LOGGER.warn("Dropped an unreadable ME hatch channel configuration: {}", tag, e);
            return null;
        }
    }
}

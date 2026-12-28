package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import aztech.modern_industrialization.machines.BEP;
import aztech.modern_industrialization.machines.MachineComponent;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public final class InertMEHatchBlockEntity extends AbstractMEHatchBlockEntity {
    static final List<String> ME_KEYS = List.of(
            "meGridNode",
            "meItemConfigs", "meFluidConfigs", "meTransferInterval", "meSmartPull", "meStorageMode", "mePriority",
            "meItemCell", "meFluidCell");

    public InertMEHatchBlockEntity(BEP bep, ResourceLocation machineId, MEHatchType hatchType, boolean input) {
        super(bep, machineId, hatchType, input);
        registerComponents(new Passthrough());
    }

    private static final class Passthrough implements MachineComponent.ServerOnly {
        private final CompoundTag kept = new CompoundTag();

        @Override
        public void writeNbt(CompoundTag tag, HolderLookup.Provider registries) {
            tag.merge(kept.copy());
        }

        @Override
        public void readNbt(CompoundTag tag, HolderLookup.Provider registries, boolean isUpgradingMachine) {
            for (String key : ME_KEYS) {
                if (tag.contains(key)) kept.put(key, tag.get(key).copy());
            }
        }
    }
}

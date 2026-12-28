package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.MEStorage;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEItems;
import aztech.modern_industrialization.machines.blockentities.hatches.EnergyHatch;
import aztech.modern_industrialization.util.Simulation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.swedz.extended_industrialization.machines.blockentity.multiblock.ProcessingArrayBlockEntity;
import net.swedz.extended_industrialization.machines.component.craft.processingarray.ProcessingArrayMachineComponent;
import net.swedz.tesseract.neoforge.compat.mi.component.craft.multiplied.MultipliedCrafterComponent;

import java.util.List;

final class MEHatchMachineRig extends MEHatchRig {
    static final int BATCH = 64;

    static final Craft CENTRIFUGE = new Craft("centrifuge", mi("materials/centrifuge/mozanite_tiny_dust"),
            "me_item_input_hatch", "me_item_output_hatch",
            new GenericStack(item("monazite_tiny_dust"), 9L),
            List.of(new GenericStack(item("neodymium_tiny_dust"), 3L),
                    new GenericStack(item("yttrium_tiny_dust"), 3L),
                    new GenericStack(item("cadmium_tiny_dust"), 3L)));

    static final Craft ELECTROLYZER = new Craft("electrolyzer", mi("materials/electrolyzer/water"),
            "me_fluid_input_hatch", "me_fluid_output_hatch",
            new GenericStack(AEFluidKey.of(Fluids.WATER), 3000L),
            List.of(new GenericStack(fluid("hydrogen"), 2000L), new GenericStack(fluid("oxygen"), 1000L)));

    final BlockPos controllerPos = new BlockPos(3, 2, 2);
    final Craft craft;
    final ProcessingArrayBlockEntity controller;
    final DriveBlockEntity drive;
    final MEHatchBlockEntity input;
    final MEHatchBlockEntity output;

    MEHatchMachineRig(GameTestHelper helper, Craft craft) {
        super(helper);
        this.craft = craft;
        helper.setBlock(controllerPos, block(ResourceLocation.fromNamespaceAndPath("extended_industrialization", "processing_array")));
        controller = helper.getBlockEntity(controllerPos);
        controller.createShapeMatcher().buildMultiblock(helper.getLevel());

        power(new BlockPos(1, 0, 1), new BlockPos(5, 0, 5));
        power(new BlockPos(1, 4, 1), new BlockPos(5, 4, 5));
        power(new BlockPos(1, 1, 1), new BlockPos(1, 3, 1));
        drive = drive(new BlockPos(0, 0, 1), AEItems.ITEM_CELL_256K, AEItems.FLUID_CELL_256K);

        input = hatch(new BlockPos(3, 3, 4), craft.inputHatch(), Direction.UP);
        output = hatch(new BlockPos(3, 1, 3), craft.outputHatch(), Direction.DOWN);
        BlockPos energyPos = new BlockPos(2, 3, 2);
        helper.setBlock(energyPos, block(mi("ev_energy_input_hatch")));
        EnergyHatch energy = helper.getBlockEntity(energyPos);
        helper.onEachTick(() -> energy.getEnergyComponent().insertEu(Long.MAX_VALUE / 4, Simulation.ACT));

        controller.components.getOrThrow(ProcessingArrayMachineComponent.class)
                .setMachines(controller, new ItemStack(block(mi(craft.machine())), BATCH));
    }

    record Craft(String machine, ResourceLocation recipe, String inputHatch, String outputHatch,
            GenericStack input, List<GenericStack> outputs) {
        AEKey inputKey() {
            return input.what();
        }

        long inputPerBatch() {
            return input.amount() * BATCH;
        }
    }

    static ResourceLocation mi(String path) {
        return ResourceLocation.fromNamespaceAndPath("modern_industrialization", path);
    }

    private static AEKey item(String path) {
        return AEItemKey.of(BuiltInRegistries.ITEM.getOptional(mi(path)).orElseThrow());
    }

    private static AEKey fluid(String path) {
        return AEFluidKey.of(BuiltInRegistries.FLUID.getOptional(mi(path)).orElseThrow());
    }

    private static Block block(ResourceLocation id) {
        return BuiltInRegistries.BLOCK.getOptional(id).orElseThrow();
    }

    void supply(int batches) {
        insert(network(input), craft.inputKey(), craft.inputPerBatch() * batches);
        configure(input, 0, craft.inputKey(), craft.inputPerBatch());
    }

    MultipliedCrafterComponent crafter() {
        return (MultipliedCrafterComponent) controller.getCrafterComponent();
    }

    boolean crafting() {
        return crafter().hasActiveRecipe();
    }

    void assertReady() {
        assertOnline();
        helper.assertTrue(controller.isShapeValid(), "Multiblock is not formed");
    }

    void assertMidBatch() {
        helper.assertTrue(crafting() && crafter().getProgress() > 0.1F && crafter().getProgress() < 0.9F, "No batch is running");
        assertAmount(crafter().getRecipeMultiplier(), BATCH, "batch size");
    }

    void assertIdle() {
        helper.assertFalse(crafting(), "Machine is still crafting");
    }

    void assertAllInputUsed() {
        assertAmount(stored(network(input), craft.inputKey()) + held(input, craft.inputKey()), 0L, "unused input");
        assertIdle();
    }

    void assertOutputs(MEStorage storage, int batches, String where) {
        for (GenericStack result : craft.outputs()) {
            assertAmount(stored(storage, result.what()), result.amount() * BATCH * batches, result.what() + " in " + where);
        }
    }

    void assertHeldOutputs(int batches) {
        for (GenericStack result : craft.outputs()) {
            assertAmount(held(output, result.what()), result.amount() * BATCH * batches, result.what() + " waiting in the hatch");
        }
    }

    static ItemStack stack(ItemLike item) {
        return new ItemStack(item);
    }
}

package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.core.definitions.AEItems;
import aztech.modern_industrialization.machines.BEP;
import dev.wp.industrialization_overdrive.IO;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchRig.*;

@GameTestHolder(IO.ID)
@PrefixGameTestTemplate(false)
public final class MEHatchTransferTests {
    private static final AEItemKey IRON = AEItemKey.of(Items.IRON_INGOT);
    private static final AEItemKey GOLD = AEItemKey.of(Items.GOLD_INGOT);

    @GameTest(template = "empty")
    public static void inputsStockAndReturnResources(GameTestHelper helper) {
        MEHatchRig rig = MEHatchRig.row(helper, AEItems.ITEM_CELL_1K);
        MEHatchBlockEntity hatch = rig.rowHatch(0, "me_item_input_hatch");
        helper.startSequence()
                .thenWaitUntil(rig::assertOnline)
                .thenExecute(() -> {
                    insert(network(hatch), IRON, 100L);
                    insert(network(hatch), GOLD, 100L);
                    configure(hatch, 0, IRON, 64L);
                })
                .thenWaitUntil(() -> rig.assertAmount(held(hatch, IRON), 64L, "iron stock"))
                .thenExecute(() -> configure(hatch, 0, IRON, 10L))
                .thenWaitUntil(() -> rig.assertAmount(held(hatch, IRON), 10L, "iron stock after lowering the target"))
                .thenExecute(() -> configure(hatch, 0, GOLD, 5L))
                .thenWaitUntil(() -> rig.assertAmount(held(hatch, GOLD), 5L, "gold stock"))
                .thenExecute(() -> hatch.setConfigFromServer(false, 0, null))
                .thenWaitUntil(() -> rig.assertAmount(held(hatch, GOLD), 0L, "stock after clearing"))
                .thenExecute(() -> {
                    rig.assertAmount(stored(network(hatch), IRON), 100L, "iron in the network");
                    rig.assertAmount(stored(network(hatch), GOLD), 100L, "gold in the network");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void higherPrioritiesAreServedFirst(GameTestHelper helper) {
        MEHatchRig rig = MEHatchRig.row(helper, AEItems.ITEM_CELL_1K);
        MEHatchBlockEntity high = rig.rowHatch(0, "me_item_input_hatch");
        MEHatchBlockEntity firstLow = rig.rowHatch(2, "me_item_input_hatch");
        MEHatchBlockEntity secondLow = rig.rowHatch(4, "me_item_input_hatch");
        helper.startSequence()
                .thenWaitUntil(rig::assertOnline)
                .thenExecute(() -> {
                    for (MEHatchBlockEntity hatch : new MEHatchBlockEntity[] {high, firstLow, secondLow}) {
                        hatch.setTransferInterval(NEVER);
                        configure(hatch, 0, IRON, 60L);
                    }
                    high.setPriority(1);
                    insert(network(high), IRON, 100L);

                    transfer(firstLow);
                    transfer(secondLow);
                    transfer(high);
                    rig.assertAmount(held(high, IRON), 60L, "high priority stock");
                    rig.assertAmount(held(firstLow, IRON), 40L, "first low priority stock");
                    rig.assertAmount(held(secondLow, IRON), 0L, "second low priority stock");

                    insert(network(high), IRON, 20L);
                    transfer(secondLow);
                    rig.assertAmount(held(secondLow, IRON), 20L, "second low priority stock once the higher one is full");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void equalPrioritiesTakeTurns(GameTestHelper helper) {
        MEHatchRig rig = MEHatchRig.row(helper, AEItems.ITEM_CELL_1K);
        MEHatchBlockEntity first = rig.rowHatch(0, "me_item_input_hatch");
        MEHatchBlockEntity second = rig.rowHatch(2, "me_item_input_hatch");
        helper.startSequence()
                .thenWaitUntil(rig::assertOnline)
                .thenExecute(() -> {
                    for (MEHatchBlockEntity hatch : new MEHatchBlockEntity[] {first, second}) {
                        hatch.setTransferInterval(NEVER);
                        configure(hatch, 0, IRON, 60L);
                    }
                    insert(network(first), IRON, 100L);

                    transfer(first);
                    transfer(second);
                    rig.assertAmount(held(first, IRON), 60L, "first stock");
                    rig.assertAmount(held(second, IRON), 40L, "second stock");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void pushModeEmptiesTheCellIntoTheNetwork(GameTestHelper helper) {
        MEHatchRig rig = MEHatchRig.row(helper, AEItems.ITEM_CELL_1K);
        MEHatchBlockEntity hatch = rig.rowHatch(0, "me_item_output_hatch");
        helper.startSequence()
                .thenWaitUntil(rig::assertOnline)
                .thenExecute(() -> setCell(hatch, new ItemStack(AEItems.ITEM_CELL_1K)))
                .thenIdle(2)
                .thenExecute(() -> {
                    hatch.setTransferInterval(NEVER);
                    fill(hatch, 0, Items.IRON_INGOT, 30L);
                    hatch.tickTransfer();
                    rig.assertAmount(held(hatch, IRON), 0L, "iron waiting in the hatch");
                    rig.assertAmount(stored(cell(hatch).getCell(), IRON), 30L, "iron in the cell");
                    rig.assertAmount(stored(network(hatch), IRON), 0L, "iron in the network before the transfer");
                    transfer(hatch);
                    rig.assertAmount(stored(cell(hatch).getCell(), IRON), 0L, "iron left in the cell");
                })
                .thenIdle(1)
                .thenExecute(() -> rig.assertAmount(stored(network(hatch), IRON), 30L, "iron in the network"))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void storageCellsAreExtractOnly(GameTestHelper helper) {
        MEHatchRig rig = MEHatchRig.row(helper);
        MEHatchBlockEntity hatch = rig.rowHatch(0, "me_item_output_hatch");
        helper.startSequence()
                .thenWaitUntil(rig::assertOnline)
                .thenExecute(() -> {
                    hatch.setStorageMode(true);
                    setCell(hatch, new ItemStack(AEItems.ITEM_CELL_1K));
                    insert(cell(hatch).getCell(), IRON, 30L);
                })
                .thenWaitUntil(() -> rig.assertAmount(stored(network(hatch), IRON), 30L, "iron the network sees"))
                .thenExecute(() -> {
                    rig.assertAmount(insert(network(hatch), IRON, 5L), 0L, "iron accepted from the network");
                    empty(network(hatch), IRON);
                    rig.assertAmount(stored(cell(hatch).getCell(), IRON), 0L, "iron left in the cell");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void breakingReturnsStockOnce(GameTestHelper helper) {
        MEHatchRig rig = MEHatchRig.row(helper, AEItems.ITEM_CELL_1K);
        MEHatchBlockEntity hatch = rig.rowHatch(0, "me_item_input_hatch");
        MEHatchBlockEntity witness = rig.rowHatch(4, "me_item_input_hatch");
        helper.startSequence()
                .thenWaitUntil(rig::assertOnline)
                .thenExecute(() -> {
                    insert(network(hatch), IRON, 100L);
                    configure(hatch, 0, IRON, 100L);
                })
                .thenWaitUntil(() -> rig.assertAmount(held(hatch, IRON), 100L, "iron stock"))
                .thenExecute(() -> helper.setBlock(new BlockPos(0, 1, 1), Blocks.AIR))
                .thenIdle(2)
                .thenExecute(() -> {
                    rig.assertAmount(stored(network(witness), IRON), 100L, "iron in the network");
                    rig.assertNothingDropped();
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void reloadKeepsConfigurationAndLiveLocks(GameTestHelper helper) {
        MEHatchRig rig = MEHatchRig.row(helper, AEItems.ITEM_CELL_1K);
        MEHatchBlockEntity hatch = rig.rowHatch(0, "me_item_output_hatch");
        helper.startSequence()
                .thenWaitUntil(rig::assertOnline)
                .thenExecute(() -> {
                    hatch.setTransferInterval(77);
                    hatch.setPriority(5);
                    hatch.setStorageMode(true);
                    configure(hatch, 0, IRON, 1L);
                    fill(hatch, 0, Items.IRON_INGOT, 5000L);

                    HolderLookup.Provider registries = helper.getLevel().registryAccess();
                    MEHatchBlockEntity loaded = (MEHatchBlockEntity) BlockEntity.loadStatic(hatch.getBlockPos(),
                            hatch.getBlockState(), hatch.saveWithFullMetadata(registries), registries);

                    helper.assertValueEqual(loaded.getConfig(false, 0), new GenericStack(IRON, 1L), "configuration");
                    rig.assertAmount(loaded.getTransferInterval(), 77, "interval");
                    rig.assertAmount(loaded.getPriority(), 5, "priority");
                    helper.assertTrue(loaded.isStorageMode(), "Storage mode was lost");
                    rig.assertAmount(held(loaded, IRON), 5000L, "stock");
                    assertAllows(helper, loaded, IRON, true);
                    assertAllows(helper, loaded, GOLD, false);
                    loaded.setConfigFromServer(false, 0, null);
                    assertAllows(helper, loaded, GOLD, true);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void hatchesWithoutAE2KeepTheirData(GameTestHelper helper) {
        MEHatchRig rig = MEHatchRig.row(helper, AEItems.ITEM_CELL_1K);
        MEHatchBlockEntity hatch = rig.rowHatch(0, "me_mixed_output_hatch");
        helper.startSequence()
                .thenWaitUntil(rig::assertOnline)
                .thenExecute(() -> {
                    configure(hatch, 0, IRON, 1L);
                    hatch.setPriority(5);
                    hatch.components.getAll(MEHatchCellHost.class).getFirst()
                            .setStackServer(hatch, new ItemStack(AEItems.ITEM_CELL_1K));

                    HolderLookup.Provider registries = helper.getLevel().registryAccess();
                    CompoundTag saved = hatch.saveWithoutMetadata(registries);
                    InertMEHatchBlockEntity inert = new InertMEHatchBlockEntity(
                            new BEP(hatch.getType(), hatch.getBlockPos(), hatch.getBlockState()),
                            IO.id("me_mixed_output_hatch"), MEHatchType.MIXED, false);
                    inert.loadWithComponents(saved, registries);
                    CompoundTag kept = inert.saveWithoutMetadata(registries);

                    for (String key : saved.getAllKeys()) {
                        if (!key.startsWith("me")) continue;
                        helper.assertTrue(kept.contains(key), "Lost without AE2: " + key);
                        helper.assertValueEqual(kept.get(key), saved.get(key), key);
                    }
                })
                .thenSucceed();
    }

    private static void assertAllows(GameTestHelper helper, MEHatchBlockEntity hatch, AEItemKey key, boolean expected) {
        boolean allowed = hatch.getInventory().getItemStacks().stream().anyMatch(slot -> slot.isResourceAllowedByLock(key.getItem()));
        helper.assertValueEqual(allowed, expected, "accepts " + key);
    }
}

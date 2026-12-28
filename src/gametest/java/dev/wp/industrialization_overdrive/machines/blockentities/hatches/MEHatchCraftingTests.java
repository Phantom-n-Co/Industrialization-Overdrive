package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.core.definitions.AEItems;
import dev.wp.industrialization_overdrive.IO;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static dev.wp.industrialization_overdrive.machines.blockentities.hatches.MEHatchMachineRig.*;

@GameTestHolder(IO.ID)
@PrefixGameTestTemplate(false)
public final class MEHatchCraftingTests {
    private static final int TIMEOUT = 2000;

    @GameTest(template = "empty", timeoutTicks = TIMEOUT)
    public static void everyCraftIsDelivered(GameTestHelper helper) {
        MEHatchMachineRig rig = new MEHatchMachineRig(helper, CENTRIFUGE);
        helper.startSequence()
                .thenWaitUntil(rig::assertReady)
                .thenExecute(() -> rig.supply(3))
                .thenWaitUntil(rig::assertAllInputUsed)
                .thenIdle(2)
                .thenExecute(() -> rig.assertOutputs(network(rig.output), 3, "the network"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = TIMEOUT)
    public static void storageModeNeverFallsBackToTheNetwork(GameTestHelper helper) {
        MEHatchMachineRig rig = new MEHatchMachineRig(helper, CENTRIFUGE);
        helper.startSequence()
                .thenWaitUntil(rig::assertReady)
                .thenExecute(() -> {
                    rig.output.setStorageMode(true);
                    setCell(rig.output, stack(AEItems.ITEM_CELL_4K));
                    rig.supply(3);
                })
                .thenWaitUntil(rig::assertMidBatch)
                .thenExecute(() -> setCell(rig.output, ItemStack.EMPTY))
                .thenWaitUntil(() -> rig.assertHeldOutputs(1))
                .thenIdle(120)
                .thenExecute(() -> {
                    rig.assertHeldOutputs(1);
                    rig.assertOutputs(network(rig.output), 0, "the network");
                    rig.assertIdle();
                    setCell(rig.output, stack(AEItems.ITEM_CELL_4K));
                })
                .thenWaitUntil(() -> {
                    rig.assertAllInputUsed();
                    rig.assertHeldOutputs(0);
                })
                .thenExecute(() -> rig.assertOutputs(cell(rig.output).getCell(), 3, "the cell"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = TIMEOUT)
    public static void fullCellKeepsTheRestInTheHatch(GameTestHelper helper) {
        MEHatchMachineRig rig = new MEHatchMachineRig(helper, CENTRIFUGE);
        helper.startSequence()
                .thenWaitUntil(rig::assertReady)
                .thenExecute(() -> {
                    rig.output.setStorageMode(true);
                    setCell(rig.output, stack(AEItems.ITEM_CELL_1K));
                    insert(cell(rig.output).getCell(), AEItemKey.of(Items.COBBLESTONE), 7600L);
                    rig.supply(3);
                })
                .thenWaitUntil(rig::assertMidBatch)
                .thenWaitUntil(rig::assertIdle)
                .thenIdle(120)
                .thenExecute(() -> {
                    rig.assertIdle();
                    long waiting = 0L;
                    for (GenericStack result : rig.craft.outputs()) {
                        AEKey key = result.what();
                        long inCell = stored(cell(rig.output).getCell(), key);
                        waiting += held(rig.output, key);
                        rig.assertAmount(inCell + held(rig.output, key), result.amount() * BATCH, "delivered and waiting " + key);
                        rig.assertAmount(stored(network(rig.output), key), inCell, "network count, cell included, of " + key);
                    }
                    helper.assertTrue(waiting > 0L, "The cell was meant to be too small");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = TIMEOUT)
    public static void fullNetworkStopsTheMachineAfterOneBatch(GameTestHelper helper) {
        MEHatchMachineRig rig = new MEHatchMachineRig(helper, CENTRIFUGE);
        ItemStack[] cells = new ItemStack[2];
        helper.startSequence()
                .thenWaitUntil(rig::assertReady)
                .thenExecute(() -> {
                    rig.input.setSmartPull(false);
                    rig.supply(3);
                })
                .thenWaitUntil(rig::assertMidBatch)
                .thenExecute(() -> {
                    for (int slot = 0; slot < cells.length; slot++) {
                        cells[slot] = rig.drive.getInternalInventory().extractItem(slot, 1, false);
                    }
                })
                .thenWaitUntil(() -> rig.assertHeldOutputs(1))
                .thenIdle(120)
                .thenExecute(() -> {
                    rig.assertHeldOutputs(1);
                    rig.assertIdle();
                    for (int slot = 0; slot < cells.length; slot++) {
                        rig.drive.getInternalInventory().setItemDirect(slot, cells[slot]);
                    }
                })
                .thenWaitUntil(rig::assertAllInputUsed)
                .thenIdle(2)
                .thenExecute(() -> rig.assertOutputs(network(rig.output), 3, "the network"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = TIMEOUT)
    public static void restrictingItemOutputsFinishesTheRunningBatch(GameTestHelper helper) {
        restrictMidBatch(helper, CENTRIFUGE, AEItemKey.of(Items.COBBLESTONE));
    }

    @GameTest(template = "empty", timeoutTicks = TIMEOUT)
    public static void restrictingFluidOutputsFinishesTheRunningBatch(GameTestHelper helper) {
        restrictMidBatch(helper, ELECTROLYZER, AEFluidKey.of(Fluids.LAVA));
    }

    private static void restrictMidBatch(GameTestHelper helper, Craft craft, AEKey other) {
        MEHatchMachineRig rig = new MEHatchMachineRig(helper, craft);
        helper.startSequence()
                .thenWaitUntil(rig::assertReady)
                .thenExecute(() -> rig.supply(3))
                .thenWaitUntil(rig::assertMidBatch)
                .thenExecute(() -> configure(rig.output, 0, other, 1L))
                .thenWaitUntil(rig::assertIdle)
                .thenIdle(120)
                .thenExecute(() -> {
                    rig.assertIdle();
                    rig.assertOutputs(network(rig.output), 1, "the network");
                    rig.output.setConfigFromServer(other instanceof AEFluidKey, 0, null);
                })
                .thenExecuteAfter(5, () -> helper.assertTrue(rig.crafting(), "Machine did not resume once outputs were allowed again"))
                .thenWaitUntil(rig::assertAllInputUsed)
                .thenIdle(2)
                .thenExecute(() -> rig.assertOutputs(network(rig.output), 3, "the network"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = TIMEOUT)
    public static void lockingARecipeConfiguresTheHatches(GameTestHelper helper) {
        MEHatchMachineRig rig = new MEHatchMachineRig(helper, CENTRIFUGE);
        helper.startSequence()
                .thenWaitUntil(rig::assertReady)
                .thenExecute(() -> {
                    rig.crafter().lockRecipe(rig.craft.recipe(), helper.makeMockPlayer(GameType.CREATIVE).getInventory());
                    helper.assertValueEqual(rig.input.getConfig(false, 0),
                            new GenericStack(rig.craft.inputKey(), rig.craft.inputPerBatch()), "input channel");
                    for (int channel = 0; channel < rig.craft.outputs().size(); channel++) {
                        helper.assertValueEqual(rig.output.getConfig(false, channel),
                                new GenericStack(rig.craft.outputs().get(channel).what(), 1L), "output channel " + channel);
                    }
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = TIMEOUT)
    public static void smartPullReservesItsRaisedTarget(GameTestHelper helper) {
        MEHatchMachineRig rig = new MEHatchMachineRig(helper, CENTRIFUGE);
        MEHatchBlockEntity high = rig.hatch(new BlockPos(0, 4, 3), "me_item_input_hatch", Direction.EAST);
        MEHatchBlockEntity low = rig.hatch(new BlockPos(0, 4, 4), "me_item_input_hatch", Direction.EAST);
        helper.startSequence()
                .thenWaitUntil(rig::assertReady)
                .thenExecute(() -> rig.supply(2))
                .thenWaitUntil(rig::assertMidBatch)
                .thenExecute(() -> {
                    AEKey key = rig.craft.inputKey();
                    empty(network(low), key);
                    high.setTransferInterval(NEVER);
                    low.setTransferInterval(NEVER);
                    low.setSmartPull(false);
                    high.setPriority(1);
                    configure(high, 0, key, 10L);
                    configure(low, 0, key, 1_000_000L);
                    high.linkController(helper.absolutePos(rig.controllerPos));

                    transfer(low);
                    transfer(high);
                    long target = high.collectGuiData().items().getFirst().target();
                    helper.assertTrue(target >= rig.craft.inputPerBatch(), "Smart pull did not raise the target: " + target);

                    insert(network(low), key, target + 50L);
                    transfer(low);
                    rig.assertAmount(held(low, key), 50L, "low priority stock");
                    transfer(high);
                    rig.assertAmount(held(high, key), target, "high priority stock");
                })
                .thenSucceed();
    }
}

package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import appeng.api.config.Actionable;
import appeng.api.networking.pathing.ChannelMode;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.MEStorage;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.AEConfig;
import appeng.core.definitions.AEBlocks;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.thirdparty.fabrictransfer.api.item.ItemVariant;
import dev.wp.industrialization_overdrive.IO;
import dev.wp.industrialization_overdrive.machines.guicomponents.mehatch.MEHatchGui;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

class MEHatchRig {
    static final int NEVER = 1200;

    final GameTestHelper helper;
    private final List<MEHatchBlockEntity> hatches = new ArrayList<>();

    MEHatchRig(GameTestHelper helper) {
        this.helper = helper;
    }

    static MEHatchRig row(GameTestHelper helper, ItemLike... cells) {
        MEHatchRig rig = new MEHatchRig(helper);
        rig.power(new BlockPos(0, 1, 0), new BlockPos(6, 1, 0));
        rig.drive(new BlockPos(7, 1, 0), cells);
        return rig;
    }

    void useInfiniteChannels() {
        try {
            AEConfig.instance().setChannelModel(ChannelMode.INFINITE);
        } catch (NullPointerException clientConfigNotLoaded) {
            helper.assertValueEqual(AEConfig.instance().getChannelMode(), ChannelMode.INFINITE, "channel mode");
        }
    }

    void power(BlockPos from, BlockPos to) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos.immutable(), AEBlocks.CREATIVE_ENERGY_CELL.block()));
    }

    DriveBlockEntity drive(BlockPos pos, ItemLike... cells) {
        helper.setBlock(pos, AEBlocks.DRIVE.block());
        DriveBlockEntity drive = helper.getBlockEntity(pos);
        for (int slot = 0; slot < cells.length; slot++) {
            drive.getInternalInventory().setItemDirect(slot, new ItemStack(cells[slot]));
        }
        return drive;
    }

    MEHatchBlockEntity rowHatch(int x, String id) {
        return hatch(new BlockPos(x, 1, 1), id, Direction.NORTH);
    }

    MEHatchBlockEntity hatch(BlockPos pos, String id, Direction network) {
        helper.setBlock(pos, BuiltInRegistries.BLOCK.getOptional(IO.id(id)).orElseThrow());
        MEHatchBlockEntity hatch = helper.getBlockEntity(pos);
        hatch.orientation.outputDirection = network;
        hatch.syncConnectionSide();
        hatches.add(hatch);
        return hatch;
    }

    void assertOnline() {
        for (MEHatchBlockEntity hatch : hatches) {
            helper.assertTrue(hatch.getMainNode().isActive(), "Hatch is not online at " + hatch.getBlockPos());
        }
    }

    static MEStorage network(MEHatchBlockEntity hatch) {
        return hatch.getMainNode().getGrid().getStorageService().getInventory();
    }

    static long stored(MEStorage storage, AEKey key) {
        return storage.getAvailableStacks().get(key);
    }

    static long insert(MEStorage storage, AEKey key, long amount) {
        return storage.insert(key, amount, Actionable.MODULATE, IActionSource.empty());
    }

    static void empty(MEStorage storage, AEKey key) {
        storage.extract(key, Long.MAX_VALUE, Actionable.MODULATE, IActionSource.empty());
    }

    static void configure(MEHatchBlockEntity hatch, int channel, AEKey key, long amount) {
        hatch.setConfigFromServer(key instanceof AEFluidKey, channel, new GenericStack(key, amount));
    }

    static ConfigurableItemStack slot(MEHatchBlockEntity hatch, int channel) {
        return hatch.getInventory().getItemStacks().get(channel);
    }

    static long held(MEHatchBlockEntity hatch, AEKey key) {
        MEHatchGui.Data data = hatch.collectGuiData();
        return data.channels(key instanceof AEFluidKey).stream()
                .map(MEHatchGui.Channel::stock)
                .filter(stock -> stock != null && stock.what().equals(key))
                .mapToLong(GenericStack::amount)
                .sum();
    }

    static void fill(MEHatchBlockEntity hatch, int channel, Item item, long amount) {
        slot(hatch, channel).setKey(ItemVariant.of(item));
        slot(hatch, channel).setAmount(amount);
    }

    static void transfer(MEHatchBlockEntity hatch) {
        hatch.setSmartPull(hatch.isSmartPull());
        hatch.tickTransfer();
    }

    static MEHatchCellHost cell(MEHatchBlockEntity hatch) {
        return hatch.components.getOrThrow(MEHatchCellHost.class);
    }

    static void setCell(MEHatchBlockEntity hatch, ItemStack cell) {
        cell(hatch).setStackServer(hatch, cell);
    }

    void assertAmount(long actual, long expected, String what) {
        helper.assertValueEqual(actual, expected, what);
    }

    void assertNothingDropped() {
        helper.assertEntityNotPresent(EntityType.ITEM);
    }
}

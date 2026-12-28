package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import appeng.api.stacks.AEItemKey;
import dev.wp.industrialization_overdrive.IO;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@GameTestHolder(IO.ID)
@PrefixGameTestTemplate(false)
public final class MEHatchPerformanceTests {
    private static final int WIDTH = 32;
    private static final int DEPTH = 16;
    private static final int PASSES = 200;
    private static final double MAX_MILLIS_PER_TICK = 5.0D;

    private static final List<Item> RESOURCES = List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.COPPER_INGOT, Items.DIAMOND,
            Items.EMERALD, Items.REDSTONE, Items.COAL, Items.QUARTZ, Items.STONE);

    @GameTest(template = "wide", batch = "performance", timeoutTicks = 400)
    public static void prioritiesScaleWithTheNumberOfHatches(GameTestHelper helper) {
        MEHatchRig rig = new MEHatchRig(helper);
        rig.useInfiniteChannels();
        rig.power(new BlockPos(0, 1, 0), new BlockPos(WIDTH - 1, 1, DEPTH - 1));
        List<MEHatchBlockEntity> hatches = new ArrayList<>();
        for (int x = 0; x < WIDTH; x++) {
            for (int z = 0; z < DEPTH; z++) {
                hatches.add(rig.hatch(new BlockPos(x, 0, z), "me_item_input_hatch", Direction.UP));
                hatches.add(rig.hatch(new BlockPos(x, 2, z), "me_item_input_hatch", Direction.DOWN));
            }
        }
        helper.startSequence()
                .thenWaitUntil(rig::assertOnline)
                .thenExecute(() -> {
                    for (int index = 0; index < hatches.size(); index++) {
                        MEHatchBlockEntity hatch = hatches.get(index);
                        hatch.setPriority(index % 8);
                        for (int channel = 0; channel < RESOURCES.size(); channel++) {
                            MEHatchRig.configure(hatch, channel, AEItemKey.of(RESOURCES.get(channel)), 64L);
                        }
                        hatch.tickTransfer();
                    }
                    double millis = medianPass(helper, hatches);
                    IO.LOGGER.info(String.format(Locale.ROOT, "%d ME hatches: %.3f ms per tick", hatches.size(), millis));
                    helper.assertTrue(millis < MAX_MILLIS_PER_TICK, String.format(Locale.ROOT,
                            "%d hatches took %.2f ms per tick, limit %.1f", hatches.size(), millis, MAX_MILLIS_PER_TICK));
                })
                .thenSucceed();
    }

    private static double medianPass(GameTestHelper helper, List<MEHatchBlockEntity> hatches) {
        ServerLevelData time = (ServerLevelData) helper.getLevel().getLevelData();
        long start = time.getGameTime();
        double[] millis = new double[PASSES];
        try {
            for (int pass = 0; pass < PASSES; pass++) {
                time.setGameTime(start + pass + 1);
                long begin = System.nanoTime();
                hatches.forEach(MEHatchBlockEntity::tickTransfer);
                millis[pass] = (System.nanoTime() - begin) / 1e6D;
            }
        } finally {
            time.setGameTime(start);
        }
        double[] warm = Arrays.copyOfRange(millis, PASSES / 2, PASSES);
        Arrays.sort(warm);
        return warm[warm.length / 2];
    }
}

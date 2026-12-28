package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import appeng.api.networking.GridServices;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridService;
import appeng.api.networking.IGridServiceProvider;
import appeng.api.stacks.AEKey;
import com.google.common.math.LongMath;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class MEHatchPulls implements IGridService, IGridServiceProvider {
    private final Set<MEHatchBlockEntity> inputs = new HashSet<>();
    private final Map<AEKey, Int2LongMap> missing = new HashMap<>();

    private boolean prioritiesKnown;
    private int highestPriority;
    private long countedAt = Long.MIN_VALUE;

    public static void register() {
        GridServices.register(MEHatchPulls.class, MEHatchPulls.class);
    }

    @Override
    public void addNode(IGridNode node, @Nullable CompoundTag savedData) {
        if (node.getOwner() instanceof MEHatchBlockEntity hatch && hatch.isInput() && inputs.add(hatch)) invalidate();
    }

    @Override
    public void removeNode(IGridNode node) {
        if (node.getOwner() instanceof MEHatchBlockEntity hatch && inputs.remove(hatch)) invalidate();
    }

    void invalidate() {
        prioritiesKnown = false;
        countedAt = Long.MIN_VALUE;
    }

    long reservedAbove(int priority, AEKey key, long gameTime) {
        if (!prioritiesKnown) {
            prioritiesKnown = true;
            highestPriority = inputs.stream().mapToInt(MEHatchBlockEntity::getPriority).max().orElse(0);
        }
        if (priority >= highestPriority) return 0L;
        if (countedAt != gameTime) {
            countedAt = gameTime;
            missing.clear();
            inputs.forEach(hatch -> hatch.countMissing(this));
        }
        Int2LongMap byPriority = missing.get(key);
        if (byPriority == null) return 0L;
        long reserved = 0L;
        for (Int2LongMap.Entry entry : byPriority.int2LongEntrySet()) {
            if (entry.getIntKey() > priority) reserved = LongMath.saturatedAdd(reserved, entry.getLongValue());
        }
        return reserved;
    }

    void adjust(int priority, AEKey key, long change) {
        if (change == 0 || countedAt == Long.MIN_VALUE) return;
        Int2LongMap byPriority = missing.computeIfAbsent(key, k -> new Int2LongOpenHashMap());
        byPriority.put(priority, Math.max(0L, LongMath.saturatedAdd(byPriority.get(priority), change)));
    }
}

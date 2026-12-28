package dev.wp.industrialization_overdrive.machines.blockentities.hatches;

import appeng.api.AECapabilities;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IManagedGridNode;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.IStorageMounts;
import appeng.api.storage.IStorageProvider;
import appeng.api.storage.MEStorage;
import appeng.api.util.AECableType;
import appeng.helpers.IPriorityHost;
import appeng.me.helpers.IGridConnectedBlockEntity;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import aztech.modern_industrialization.MICapabilities;
import aztech.modern_industrialization.machines.BEP;
import aztech.modern_industrialization.machines.gui.MachineMenuServer;
import dev.wp.industrialization_overdrive.IO;
import dev.wp.industrialization_overdrive.machines.components.MEHatchConfigComponent;
import dev.wp.industrialization_overdrive.machines.guicomponents.mehatch.MEHatchGui;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.swedz.tesseract.neoforge.compat.mi.guicomponent.slotpanel.ModularSlotPanel;
import net.swedz.tesseract.neoforge.packet.PacketContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class MEHatchBlockEntity extends AbstractMEHatchBlockEntity
        implements IGridConnectedBlockEntity, IPriorityHost, IStorageProvider {
    private static final int MAX_DROPPED_STACKS = 27;

    private final MEHatchConfigComponent configuration;
    private final MEGridNodeHolder gridNode;
    private final List<MEHatchChannel> channels = new ArrayList<>();
    private final MEHatchDemand demand = new MEHatchDemand();

    private final List<MEHatchCellHost> cells = new ArrayList<>();
    private final @Nullable MEHatchCellHost itemCell;
    private final @Nullable MEHatchCellHost fluidCell;
    private boolean cellsMounted;

    private boolean restricted;
    private boolean outputsWaiting;
    private boolean transferDue;

    private @Nullable BlockPos controllerPos;
    private @Nullable Direction exposedSide;

    private final Set<UUID> warnedPlayers = new HashSet<>();
    private boolean voidStockOnRemoval;

    public MEHatchBlockEntity(BEP bep, ResourceLocation machineId, MEHatchType hatchType, boolean input) {
        super(bep, machineId, hatchType, input);
        this.configuration = new MEHatchConfigComponent(hatchType, input, this::bindSlots);
        this.gridNode = new MEGridNodeHolder(this, getBlockState().getBlock(), input ? null : this);
        for (int index = 0; index < inventory.getItemStacks().size(); index++) {
            channels.add(new MEHatchChannel(this, false, index));
        }
        for (int index = 0; index < inventory.getFluidStacks().size(); index++) {
            channels.add(new MEHatchChannel(this, true, index));
        }
        bindSlots();

        registerComponents(configuration, gridNode);
        registerGuiComponent(new MEHatchGui(this));

        this.itemCell = !input && hatchType.handlesItems() ? new MEHatchCellHost("meItemCell", this) : null;
        this.fluidCell = !input && hatchType.handlesFluids() ? new MEHatchCellHost("meFluidCell", this) : null;
        if (!input) {
            ModularSlotPanel panel = new ModularSlotPanel(this, 0);
            if (itemCell != null) addCell(panel, MEHatchCellHost.ITEM_CELL, itemCell);
            if (fluidCell != null) addCell(panel, MEHatchCellHost.FLUID_CELL, fluidCell);
            registerGuiComponent(panel);
        }
    }

    private void addCell(ModularSlotPanel panel, ResourceLocation slotId, MEHatchCellHost cell) {
        cells.add(cell);
        registerComponents(cell);
        panel.with(slotId, cell);
    }

    private void bindSlots() {
        channels.forEach(MEHatchChannel::bind);
        rulesChanged();
    }

    private void rulesChanged() {
        restricted = input || configuration.hasConfig();
        transferDue = true;
        channels.forEach(MEHatchChannel::rulesChanged);
        MEHatchPulls pulls = gridNode.getPulls();
        if (pulls != null) pulls.invalidate();
    }

    boolean isRestricted() {
        return restricted;
    }

    boolean acceptsOutput(MEHatchChannel channel) {
        return !outputsWaiting
                && (!restricted || channel.config() != null)
                && (!configuration.isStorageMode() || cellFor(channel) != null);
    }

    private @Nullable MEStorage cellFor(MEHatchChannel channel) {
        MEHatchCellHost host = channel.isFluid() ? fluidCell : itemCell;
        return host == null ? null : host.getCell();
    }

    @Override
    protected void tickTransfer() {
        syncConnectionSide();
        if (input) tickInput();
        else tickOutput();
    }

    private boolean isTransferDue() {
        return transferDue || configuration.isStorageMode()
                || Math.floorMod(level.getGameTime() + worldPosition.hashCode(), getTransferInterval()) == 0;
    }

    private void tickInput() {
        if (!isTransferDue()) return;
        MEStorage network = gridNode.getNetworkStorage();
        MEHatchPulls pulls = gridNode.getPulls();
        transferDue = network == null || pulls == null;
        if (transferDue) return;

        demand.update(level, controllerPos, configuration.isSmartPull(), getTransferInterval(), channels, pulls);
        for (MEHatchChannel channel : channels) {
            channel.pull(network, pulls, level.getGameTime(), gridNode.getActionSource());
        }
    }

    private void tickOutput() {
        updateCells();
        boolean holding = holdsStock();
        if (!holding && configuration.isStorageMode()) return;
        boolean due = isTransferDue();
        if (!due && (!holding || outputsWaiting)) return;

        MEStorage network = gridNode.getNetworkStorage();
        if (due) transferDue = network == null;
        if (due && network != null && !configuration.isStorageMode()) {
            cells.forEach(cell -> cell.emptyInto(network, gridNode.getActionSource()));
        }
        if (holding) channels.forEach(channel -> pushOutput(channel, network));
        outputsWaiting = holding && holdsStock();
    }

    private void pushOutput(MEHatchChannel channel, @Nullable MEStorage network) {
        MEStorage cell = cellFor(channel);
        MEStorage target = cell != null || configuration.isStorageMode() ? cell : network;
        if (target != null) channel.push(target, channel.amount(), gridNode.getActionSource());
    }

    private boolean holdsStock() {
        for (MEHatchChannel channel : channels) {
            if (channel.amount() > 0) return true;
        }
        return false;
    }

    private void updateCells() {
        boolean changed = false;
        for (MEHatchCellHost cell : cells) {
            changed |= cell.pollChanged();
        }
        if (changed) {
            gridNode.setExtraIdlePowerUsage(cells.stream().mapToDouble(MEHatchCellHost::getIdleDrain).sum());
            rulesChanged();
        }
        if (shouldMountCells() != cellsMounted) gridNode.requestStorageUpdate();
    }

    private boolean hasCell() {
        for (MEHatchCellHost cell : cells) {
            if (cell.getCell() != null) return true;
        }
        return false;
    }

    private boolean shouldMountCells() {
        return configuration.isStorageMode() && gridNode.isActive() && hasCell();
    }

    @Override
    public void mountInventories(IStorageMounts storageMounts) {
        cellsMounted = shouldMountCells();
        if (!cellsMounted) return;
        for (MEHatchCellHost cell : cells) {
            if (cell.getCell() != null) storageMounts.mount(new MEHatchCellHost.ExtractOnlyStorage(cell), getPriority());
        }
    }

    void countMissing(MEHatchPulls pulls) {
        if (!gridNode.isActive()) return;
        for (MEHatchChannel channel : channels) {
            channel.countMissing(pulls, getPriority());
        }
    }

    public void linkController(BlockPos controller) {
        controllerPos = controller.immutable();
        transferDue = true;
    }

    @Override
    public void unlink() {
        super.unlink();
        controllerPos = null;
    }

    public @Nullable GenericStack getConfig(boolean fluid, int index) {
        return configuration.getConfig(fluid, index);
    }

    public boolean setConfigFromServer(boolean fluid, int index, @Nullable GenericStack config) {
        if (!configuration.setConfig(fluid, index, config)) return false;
        rulesChanged();
        setChanged();
        return true;
    }

    public void setInputTarget(boolean fluid, int index, long amount) {
        GenericStack current = getConfig(fluid, index);
        if (input && current != null && amount > 0) {
            setConfigFromServer(fluid, index, new GenericStack(current.what(), amount));
        }
    }

    public CompoundTag saveConfiguration(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        configuration.writeNbt(tag, registries);
        return tag;
    }

    public void loadConfiguration(CompoundTag tag, HolderLookup.Provider registries) {
        configuration.readNbt(tag, registries, false);
        if (!input) gridNode.requestStorageUpdate();
        setChanged();
    }

    public int getTransferInterval() {
        return configuration.getTransferInterval();
    }

    public void setTransferInterval(int ticks) {
        configuration.setTransferInterval(ticks);
        setChanged();
    }

    public boolean isSmartPull() {
        return configuration.isSmartPull();
    }

    public void setSmartPull(boolean smartPull) {
        configuration.setSmartPull(smartPull);
        transferDue = true;
        setChanged();
    }

    public boolean isStorageMode() {
        return configuration.isStorageMode();
    }

    public void setStorageMode(boolean storageMode) {
        configuration.setStorageMode(storageMode);
        rulesChanged();
        setChanged();
    }

    @Override
    public int getPriority() {
        return configuration.getPriority();
    }

    @Override
    public void setPriority(int priority) {
        configuration.setPriority(priority);
        if (input) rulesChanged();
        else gridNode.requestStorageUpdate();
        setChanged();
    }

    public MEHatchGui.Data collectGuiData() {
        List<MEHatchGui.Channel> items = new ArrayList<>();
        List<MEHatchGui.Channel> fluids = new ArrayList<>();
        for (MEHatchChannel channel : channels) {
            (channel.isFluid() ? fluids : items).add(
                    new MEHatchGui.Channel(channel.config(), channel.stock(), input ? channel.target() : 0L));
        }
        return new MEHatchGui.Data(items, fluids, getTransferInterval(), isSmartPull(), isStorageMode(), getPriority(), hasCell());
    }

    public static @Nullable MEHatchBlockEntity openedBy(PacketContext context, int syncId) {
        context.assertServerbound();
        return context.getPlayer() instanceof ServerPlayer player
                && player.containerMenu instanceof MachineMenuServer menu
                && menu.containerId == syncId
                && menu.stillValid(player)
                && menu.blockEntity instanceof MEHatchBlockEntity hatch ? hatch : null;
    }

    public boolean openEditor(ServerPlayer player, MenuType<?> type) {
        player.doCloseContainer();
        if (MenuOpener.open(type, player, MenuLocators.forBlockEntity(this))) return true;
        openMenu(player);
        return false;
    }

    @Override
    public void returnToMainMenu(Player player, ISubMenu subMenu) {
        if (player instanceof ServerPlayer serverPlayer && !isRemoved()) openMenu(serverPlayer);
    }

    @Override
    public boolean shouldTriggerClientSideContainerClosingOnOpen() {
        return false;
    }

    @Override
    public ItemStack getMainMenuIcon() {
        return new ItemStack(getBlockState().getBlock());
    }

    @Override
    public @Nullable IGridNode getGridNode(@Nullable Direction side) {
        return side == null || side == orientation.outputDirection ? gridNode.getGridNode() : null;
    }

    @Override
    public IManagedGridNode getMainNode() {
        return gridNode.getManagedNode();
    }

    @Override
    public AECableType getCableConnectionType(Direction side) {
        return side == orientation.outputDirection ? AECableType.SMART : AECableType.NONE;
    }

    @Override
    public void saveChanges() {
        setChanged();
    }

    public void syncConnectionSide() {
        if (orientation.outputDirection != exposedSide) {
            exposedSide = orientation.outputDirection;
            gridNode.setExposedSide(exposedSide);
        }
    }

    @Override
    public void onPlaced(@Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(placer, itemStack);
        syncConnectionSide();
        if (placer instanceof Player player) gridNode.setOwningPlayer(player);
    }

    @Override
    public boolean useWrench(Player player, InteractionHand hand, BlockHitResult hitResult) {
        boolean used = super.useWrench(player, hand, hitResult);
        syncConnectionSide();
        return used;
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        syncConnectionSide();
        GridHelper.onFirstTick(this, hatch -> hatch.gridNode.create());
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        gridNode.destroy();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        gridNode.destroy();
    }

    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof MEHatchBlockEntity hatch)
                || !hatch.hasUnreachableStock()) {
            return;
        }
        Player player = event.getPlayer();
        if (!hatch.warnedPlayers.add(player.getUUID()) && player.isShiftKeyDown()) {
            hatch.voidStockOnRemoval = true;
            return;
        }
        player.displayClientMessage(IO.text().meHatchBreakWouldLoseStock(), false);
        event.setCanceled(true);
    }

    private boolean hasUnreachableStock() {
        MEStorage network = gridNode.getNetworkStorage();
        if (network == null) return holdsStock();
        return channels.stream().anyMatch(channel -> !channel.fitsInto(network, gridNode.getActionSource()));
    }

    @Override
    public List<ItemStack> dropExtra() {
        MEStorage network = gridNode.getNetworkStorage();
        for (MEHatchChannel channel : channels) {
            if (network != null) channel.push(network, channel.amount(), gridNode.getActionSource());
            long voided = channel.discardAbove(voidStockOnRemoval ? 0L : (long) channel.maxStackSize() * MAX_DROPPED_STACKS);
            if (voided > 0 && !voidStockOnRemoval) {
                IO.LOGGER.warn("ME hatch at {} voided {} of a resource its network would not take back", worldPosition, voided);
            }
        }
        voidStockOnRemoval = false;
        return super.dropExtra();
    }

    @Override
    public List<Component> getTooltips(Item.TooltipContext ctx) {
        return input
                ? List.of(IO.text().meHatchInputDescription(), IO.text().meHatchConnectionFace())
                : List.of(IO.text().meHatchOutputDescription(), IO.text().meHatchOutputFiltering(),
                        IO.text().meHatchConnectionFace());
    }

    public static void registerGridNodeApi(BlockEntityType<?> type) {
        MICapabilities.onEvent(event -> event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST, type, (be, ctx) -> (MEHatchBlockEntity) be));
    }
}

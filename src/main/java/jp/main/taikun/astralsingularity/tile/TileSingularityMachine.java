package jp.main.taikun.astralsingularity.tile;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import jp.main.taikun.astralsingularity.singularity.SingularityStorage;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.providers.IBlockProvider;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableItemStack;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ISlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.ISustainedData;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.NBTUtils;
import mekanism.common.util.WorldUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 圧縮機と展開機の共通部分。
 *
 * <p>Mekanism の機械は親のコンストラクタの中で presetVariables と getInitialInventory を呼び出す。
 * そこで代入するフィールドに初期化子を付けると、代入したあとで上書きされて消える。
 */
public abstract class TileSingularityMachine extends TileEntityConfigurableMachine implements ISustainedData {

    public static final int SETTING_TARGET = 0;
    public static final int SETTING_DUMP = 1;

    /** 画面に出す段の数。 */
    public static final int SHOWN_TIERS = 4;
    private static final int VISITED_TIERS = 16;

    private static final String NBT_STORAGE = "aspStorage";
    private static final String NBT_TARGET = "aspTarget";

    protected SingularityStorage storage;
    protected int targetTier;
    /** 画面に出す中身。クライアントにだけ入る。 */
    private ItemStack shownItem;
    private int[] shownTiers;
    private int[] shownCounts;
    protected BasicInventorySlot inputSlot;
    protected BasicInventorySlot outputSlot;

    protected TileSingularityMachine(IBlockProvider blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
        configComponent = new TileComponentConfig(this, TransmissionType.ITEM);
        ConfigInfo config = configComponent.getConfig(TransmissionType.ITEM);
        if (config != null) {
            config.addSlotInfo(DataType.INPUT, new InventorySlotInfo(true, false, inputSlot));
            config.addSlotInfo(DataType.OUTPUT, new InventorySlotInfo(false, true, outputSlot));
            config.addSlotInfo(DataType.INPUT_OUTPUT, new InventorySlotInfo(true, true, inputSlot, outputSlot));
            config.setDefaults();
            config.setEjecting(true);
        }
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
    }

    @Override
    protected void presetVariables() {
        super.presetVariables();
        storage = new SingularityStorage();
        targetTier = minTarget();
        shownItem = ItemStack.EMPTY;
        shownTiers = new int[SHOWN_TIERS];
        shownCounts = new int[SHOWN_TIERS];
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this::getDirection, this::getConfig);
        builder.addSlot(inputSlot = createInputSlot(listener, 8, 17));
        builder.addSlot(outputSlot = new BulkOutputSlot(this::refillOutput, listener, 152, 17));
        return builder.build();
    }

    protected abstract BasicInventorySlot createInputSlot(IContentsListener listener, int x, int y);

    public abstract int minTarget();

    public abstract int maxTarget();

    /** 入力を中に取り込む。何か進んだら true。 */
    protected abstract boolean takeIn();

    /** 出してよい段の下限。 */
    protected abstract int lowestOutput();

    /** 出してよい段の上限。 */
    protected abstract int highestOutput();

    /** 次に出す段。出すものがなければ -1。 */
    private int outputTier() {
        return storage.highest(lowestOutput(), highestOutput());
    }

    /**
     * {@code stack} と同じものを {@code count} 個受け取る。{@code stack} の個数は見ない。
     *
     * @return 受け取れた個数
     */
    public abstract long insertBulk(ItemStack stack, long count, boolean simulate);

    /**
     * 段 {@code tier} の {@code item} を取り出す。0 段は元のアイテム。
     *
     * @return 取り出せた個数
     */
    public long extractBulk(Item item, int tier, long count, boolean simulate) {
        if (!MekanismUtils.canFunction(this)) {
            return 0;
        }
        int fromStorage = 0;
        if (storage.item() == item && tier >= lowestOutput() && tier <= highestOutput()) {
            fromStorage = (int) Math.min(count, storage.count(tier));
        }
        int fromSlot = 0;
        if (ItemStack.isSameItemSameTags(outputSlot.getStack(), stackOf(item, tier, 1))) {
            fromSlot = (int) Math.min(count - fromStorage, outputSlot.getCount());
        }
        if (!simulate) {
            removeMoved(tier, fromStorage);
            if (fromSlot > 0) {
                outputSlot.shrinkStack(fromSlot, Action.EXECUTE);
            }
        }
        return (long) fromStorage + fromSlot;
    }

    @FunctionalInterface
    public interface OutputVisitor {
        void visit(Item item, int tier, long count);
    }

    /** {@link #extractBulk} で取り出せるものを並べる。同じものを 2 回に分けて渡すことがある。 */
    public void forEachOutput(OutputVisitor visitor) {
        if (!MekanismUtils.canFunction(this)) {
            return;
        }
        Item item = storage.item();
        if (item != null) {
            // 上の段を崩した残りは何億段にもなりうるので、先に出ていく上の段だけを並べる。
            int tier = outputTier();
            for (int i = 0; i < VISITED_TIERS && tier >= 0; i++) {
                visitor.visit(item, tier, storage.count(tier));
                tier = storage.highest(lowestOutput(), tier - 1);
            }
        }
        ItemStack slot = outputSlot.getStack();
        if (!slot.isEmpty()) {
            SingularityContent content = SingularityApi.read(slot);
            visitor.visit(content == null ? slot.getItem() : content.item(), content == null ? 0 : content.tier(), slot.getCount());
        }
    }

    public boolean canInsertFrom(Direction side) {
        ISlotInfo info = slotInfo(side);
        return info != null && info.canInput();
    }

    public boolean canExtractFrom(Direction side) {
        ISlotInfo info = slotInfo(side);
        return info != null && info.canOutput();
    }

    @Nullable
    private ISlotInfo slotInfo(Direction side) {
        return configComponent.getSlotInfo(TransmissionType.ITEM, side);
    }

    /** 隣のブロックに long 単位で渡す。渡せた個数を返す。 */
    @FunctionalInterface
    public interface NetworkOutput {
        long insert(BlockEntity target, Direction face, ItemStack stack, long count);
    }

    private static NetworkOutput networkOutput = (target, face, stack, count) -> 0;

    /** AE2 があるときに、ME ネットワークへの渡し方を登録する。 */
    public static void setNetworkOutput(NetworkOutput output) {
        networkOutput = output;
    }

    public SingularityStorage getStorage() {
        return storage;
    }

    public int getTargetTier() {
        return targetTier;
    }

    /** 画面で入力した段を、サーバーから届くまでの間だけ表示に使う。 */
    public void previewTargetTier(int tier) {
        targetTier = tier;
    }

    protected void setTargetTier(int tier) {
        int clamped = Math.max(minTarget(), Math.min(maxTarget(), tier));
        if (clamped != targetTier) {
            targetTier = clamped;
            markForSave();
        }
    }

    /** 画面からの設定。値はクライアントから届いたものなので、範囲を確かめる。 */
    public void handleSetting(int key, int value) {
        if (key == SETTING_TARGET) {
            setTargetTier(value);
        }
    }

    @Override
    protected void onUpdateServer() {
        super.onUpdateServer();
        boolean active = false;
        if (MekanismUtils.canFunction(this)) {
            active = takeIn();
            active |= pushToNeighbors();
            active |= refillOutput();
        }
        setActive(active);
    }

    private static ItemStack stackOf(Item item, int tier, int count) {
        return tier == 0 ? new ItemStack(item, count) : SingularityApi.create(item, tier, count);
    }

    private boolean refillOutput() {
        int tier = outputTier();
        Item item = storage.item();
        if (tier < 0 || item == null) {
            return false;
        }
        ItemStack stack = stackOf(item, tier, storage.count(tier));
        ItemStack rest = outputSlot.insertItem(stack, Action.EXECUTE, AutomationType.INTERNAL);
        return removeMoved(tier, stack.getCount() - rest.getCount());
    }

    private boolean removeMoved(int tier, int moved) {
        if (moved <= 0) {
            return false;
        }
        storage.remove(tier, moved);
        markForSave();
        return true;
    }

    /**
     * 隣の Mekanism 機械には、1 スタックを超える個数のまま渡す。
     * 受け取れる個数は相手のスロットの上限で決まる (AME を入れると約 10.7 億個になる)。
     */
    private boolean pushToNeighbors() {
        ConfigInfo config = configComponent.getConfig(TransmissionType.ITEM);
        if (config == null || !config.isEjecting()) {
            return false;
        }
        boolean moved = false;
        for (Direction side : config.getSidesForOutput(DataType.OUTPUT)) {
            Neighbor neighbor = neighbor(side);
            if (neighbor == null) {
                moved |= pushToNetwork(side);
                continue;
            }
            for (int slot = 0; slot < neighbor.handler.getSlots(); slot++) {
                int tier = outputTier();
                Item item = storage.item();
                if (tier < 0 || item == null) {
                    return moved;
                }
                ItemStack stack = stackOf(item, tier, storage.count(tier));
                ItemStack rest = neighbor.handler.insertItem(slot, stack, false);
                moved |= removeMoved(tier, stack.getCount() - rest.getCount());
            }
        }
        return moved;
    }

    private boolean pushToNetwork(Direction side) {
        BlockEntity target = WorldUtils.getTileEntity(level, worldPosition.relative(side));
        int tier = outputTier();
        Item item = storage.item();
        if (target == null || tier < 0 || item == null) {
            return false;
        }
        return removeMoved(tier, (int) networkOutput.insert(target, side.getOpposite(), stackOf(item, tier, 1), storage.count(tier)));
    }

    protected Set<Direction> inputSides() {
        ConfigInfo config = configComponent.getConfig(TransmissionType.ITEM);
        return config == null ? Set.of() : config.getSidesForOutput(DataType.INPUT);
    }

    /** {@code side} の隣が Mekanism の機械で、こちら向きの面がアイテムを扱えるときだけ返す。 */
    @Nullable
    protected Neighbor neighbor(Direction side) {
        TileEntityMekanism tile = WorldUtils.getTileEntity(TileEntityMekanism.class, level, worldPosition.relative(side));
        if (tile == null) {
            return null;
        }
        IItemHandler handler = tile.getCapability(ForgeCapabilities.ITEM_HANDLER, side.getOpposite()).resolve().orElse(null);
        return handler == null ? null : new Neighbor(tile, handler, side.getOpposite());
    }

    protected record Neighbor(TileEntityMekanism tile, IItemHandler handler, Direction face) {
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableItemStack.create(
                () -> storage.item() == null ? ItemStack.EMPTY : new ItemStack(storage.item()),
                stack -> shownItem = stack));
        for (int i = 0; i < SHOWN_TIERS; i++) {
            int row = i;
            container.track(SyncableInt.create(() -> rowTier(row), tier -> shownTiers[row] = tier));
            container.track(SyncableInt.create(() -> storage.count(rowTier(row)), count -> shownCounts[row] = count));
        }
        container.track(SyncableInt.create(this::getTargetTier, tier -> targetTier = tier));
    }

    /** 画面の {@code row} 行目に出す段。中身がそこまで無ければ -1。 */
    private int rowTier(int row) {
        List<Integer> tiers = storage.shown(SHOWN_TIERS);
        return row < tiers.size() ? tiers.get(row) : -1;
    }

    public ItemStack getShownItem() {
        return shownItem;
    }

    public int getShownTier(int row) {
        return shownTiers[row];
    }

    /** 0 なら、その行には何も出さない。 */
    public int getShownCount(int row) {
        return shownCounts[row];
    }

    // 中身と設定はブロックを壊したときのドロップにも残す。ルートテーブルの copy_nbt と対になっている。

    @Override
    public void writeSustainedData(CompoundTag data) {
        data.put(NBT_STORAGE, storage.write());
        data.putInt(NBT_TARGET, targetTier);
    }

    @Override
    public void readSustainedData(CompoundTag data) {
        NBTUtils.setCompoundIfPresent(data, NBT_STORAGE, storage::read);
        NBTUtils.setIntIfPresent(data, NBT_TARGET,
                tier -> targetTier = Math.max(minTarget(), Math.min(maxTarget(), tier)));
    }

    @Override
    public Map<String, String> getTileDataRemap() {
        Map<String, String> remap = new HashMap<>();
        remap.put(NBT_STORAGE, NBT_STORAGE);
        remap.put(NBT_TARGET, NBT_TARGET);
        return remap;
    }
}

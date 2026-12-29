package jp.main.taikun.astralsingularity.tile;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import jp.main.taikun.astralsingularity.registry.ASPBlocks;
import mekanism.api.Action;
import mekanism.api.IContentsListener;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableBoolean;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.NBTUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;

/** 元のアイテムと、目標より低い段の圧縮シンギュラリティを受け取り、目標の段まで繰り上げて出す。 */
public class TileSingularityCompressor extends TileSingularityMachine {

    private static final String NBT_DUMPING = "aspDumping";

    /** 圧縮をやめて、たまっている分をそのまま出している。空になると終わる。 */
    private boolean dumping;

    public TileSingularityCompressor(BlockPos pos, BlockState state) {
        super(ASPBlocks.SINGULARITY_COMPRESSOR, pos, state);
    }

    @Override
    protected BasicInventorySlot createInputSlot(IContentsListener listener, int x, int y) {
        return new BulkInputSlot(this::canAccept, this::absorb, listener, x, y);
    }

    @Override
    public int minTarget() {
        return 1;
    }

    @Override
    public int maxTarget() {
        return SingularityApi.maxTier();
    }

    public boolean isDumping() {
        return dumping;
    }

    @Override
    public void handleSetting(int key, int value) {
        if (key == SETTING_DUMP) {
            dumping = value != 0 && !storage.isEmpty();
            markForSave();
        } else {
            super.handleSetting(key, value);
        }
    }

    @Override
    protected void setTargetTier(int tier) {
        super.setTargetTier(tier);
        storage.carryUpTo(targetTier);
    }

    private boolean canAccept(ItemStack stack) {
        return accept(stack, 1, true) > 0;
    }

    @Override
    public long insertBulk(ItemStack stack, long count, boolean simulate) {
        return MekanismUtils.canFunction(this) ? accept(stack, count, simulate) : 0;
    }

    private long accept(ItemStack stack, long count, boolean simulate) {
        if (dumping) {
            return 0;
        }
        SingularityContent content = SingularityApi.read(stack);
        if (content != null) {
            return content.tier() < targetTier ? accept(content.item(), content.tier(), count, simulate) : 0;
        }
        return SingularityApi.canCompress(stack) ? accept(stack.getItem(), 0, count, simulate) : 0;
    }

    private long accept(Item item, int tier, long count, boolean simulate) {
        long accepted = storage.insert(item, tier, count, targetTier, simulate);
        if (!simulate && accepted > 0) {
            markForSave();
        }
        return accepted;
    }

    private ItemStack absorb(ItemStack stack, Action action) {
        int accepted = (int) insertBulk(stack, stack.getCount(), action.simulate());
        return accepted == 0 ? stack : stack.copyWithCount(stack.getCount() - accepted);
    }

    @Override
    protected boolean takeIn() {
        boolean moved = false;
        if (!inputSlot.isEmpty()) {
            int accepted = (int) accept(inputSlot.getStack(), inputSlot.getCount(), false);
            if (accepted > 0) {
                inputSlot.shrinkStack(accepted, Action.EXECUTE);
                moved = true;
            }
        }
        for (Direction side : inputSides()) {
            Neighbor neighbor = neighbor(side);
            if (neighbor != null) {
                moved |= pullFrom(neighbor);
            }
        }
        return moved;
    }

    /**
     * 隣の機械の搬出スロットから、個数の上限なしで吸い出す。
     * extractItem は 1 回に 1 スタックまでなので、取り出せる面かどうかの確認だけに使い、スロットを直接減らす。
     */
    private boolean pullFrom(Neighbor neighbor) {
        boolean moved = false;
        List<IInventorySlot> slots = neighbor.tile().getInventorySlots(neighbor.face());
        for (int i = 0; i < Math.min(slots.size(), neighbor.handler().getSlots()); i++) {
            IInventorySlot slot = slots.get(i);
            if (slot.isEmpty()) {
                continue;
            }
            ItemStack stack = slot.getStack().copy();
            int acceptable = (int) accept(stack, stack.getCount(), true);
            if (acceptable > 0 && !neighbor.handler().extractItem(i, 1, true).isEmpty()) {
                accept(stack, slot.shrinkStack(acceptable, Action.EXECUTE), false);
                moved = true;
            }
        }
        return moved;
    }

    @Override
    protected int lowestOutput() {
        return dumping ? 0 : targetTier;
    }

    @Override
    protected int highestOutput() {
        // 目標を下げた直後は、目標より上の段も残っている。
        return SingularityApi.TIER_LIMIT;
    }

    @Override
    protected void onUpdateServer() {
        super.onUpdateServer();
        if (dumping && storage.isEmpty()) {
            dumping = false;
            markForSave();
        }
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableBoolean.create(this::isDumping, value -> dumping = value));
    }

    @Override
    public void writeSustainedData(CompoundTag data) {
        super.writeSustainedData(data);
        data.putBoolean(NBT_DUMPING, dumping);
    }

    @Override
    public void readSustainedData(CompoundTag data) {
        super.readSustainedData(data);
        NBTUtils.setBooleanIfPresent(data, NBT_DUMPING, value -> dumping = value);
    }

    @Override
    public Map<String, String> getTileDataRemap() {
        Map<String, String> remap = super.getTileDataRemap();
        remap.put(NBT_DUMPING, NBT_DUMPING);
        return remap;
    }
}

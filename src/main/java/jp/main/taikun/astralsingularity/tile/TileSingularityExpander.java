package jp.main.taikun.astralsingularity.tile;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import jp.main.taikun.astralsingularity.registry.ASPBlocks;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** 圧縮シンギュラリティを 1 個ずつ、選んだ段まで戻して出す。出し切るまで次の 1 個には進まない。 */
public class TileSingularityExpander extends TileSingularityMachine {

    public TileSingularityExpander(BlockPos pos, BlockState state) {
        super(ASPBlocks.SINGULARITY_EXPANDER, pos, state);
    }

    @Override
    protected BasicInventorySlot createInputSlot(IContentsListener listener, int x, int y) {
        return InputInventorySlot.at(this::canExpand, listener, x, y);
    }

    @Override
    public int minTarget() {
        return 0;
    }

    @Override
    public int maxTarget() {
        return SingularityApi.maxTier() - 1;
    }

    private boolean canExpand(ItemStack stack) {
        SingularityContent content = SingularityApi.read(stack);
        return content != null && content.tier() > targetTier;
    }

    @Override
    protected boolean takeIn() {
        boolean loaded = false;
        if (storage.isEmpty() && !inputSlot.isEmpty()) {
            SingularityContent content = SingularityApi.read(inputSlot.getStack());
            if (content != null && content.tier() > targetTier) {
                storage.load(content.item(), content.tier());
                inputSlot.shrinkStack(1, Action.EXECUTE);
                markForSave();
                loaded = true;
            }
        }
        // 目標を途中で上げると、目標より下の段が残る。それを出し切ってから次を崩す。
        if (storage.highest(0, targetTier) < 0) {
            storage.breakDownTo(targetTier);
        }
        return loaded;
    }

    @Override
    protected int lowestOutput() {
        return 0;
    }

    @Override
    protected int highestOutput() {
        return targetTier;
    }

    @Override
    public long insertBulk(ItemStack stack, long count, boolean simulate) {
        ItemStack offered = stack.copyWithCount((int) Math.min(count, stack.getMaxStackSize()));
        Action action = simulate ? Action.SIMULATE : Action.EXECUTE;
        return offered.getCount() - inputSlot.insertItem(offered, action, AutomationType.EXTERNAL).getCount();
    }
}

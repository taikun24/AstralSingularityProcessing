package jp.main.taikun.astralsingularity.tile;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** 取り出されたその場で次の 1 スタックを補充する。1 tick に何度も取り出すパイプを待たせないため。 */
class BulkOutputSlot extends BasicInventorySlot {

    private final Runnable refill;

    BulkOutputSlot(Runnable refill, @Nullable IContentsListener listener, int x, int y) {
        super(alwaysTrueBi, internalOnly, alwaysTrue, listener, x, y);
        this.refill = refill;
        setSlotType(ContainerSlotType.OUTPUT);
    }

    @Override
    public ItemStack extractItem(int amount, Action action, AutomationType automationType) {
        ItemStack extracted = super.extractItem(amount, action, automationType);
        if (action.execute() && !extracted.isEmpty()) {
            refill.run();
        }
        return extracted;
    }
}

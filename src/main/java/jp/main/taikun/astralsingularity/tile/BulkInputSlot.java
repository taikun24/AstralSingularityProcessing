package jp.main.taikun.astralsingularity.tile;

import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.common.inventory.slot.InputInventorySlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/** 自動搬入された分はスロットに置かず、個数の上限なしで機械の中へ直接入れる。手で入れた分は普通に置く。 */
class BulkInputSlot extends InputInventorySlot {

    /** 入りきらなかった分を返す。 */
    @FunctionalInterface
    interface Absorber {
        ItemStack absorb(ItemStack stack, Action action);
    }

    private final Absorber absorber;

    BulkInputSlot(Predicate<ItemStack> valid, Absorber absorber, @Nullable IContentsListener listener, int x, int y) {
        super(alwaysTrue, valid, listener, x, y);
        this.absorber = absorber;
    }

    @Override
    public ItemStack insertItem(ItemStack stack, Action action, AutomationType automationType) {
        if (automationType == AutomationType.EXTERNAL) {
            return stack.isEmpty() || !isItemValid(stack) ? stack : absorber.absorb(stack, action);
        }
        return super.insertItem(stack, action, automationType);
    }
}

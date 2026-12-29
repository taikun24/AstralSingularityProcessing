package jp.main.taikun.astralsingularity.mixin;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import jp.main.taikun.astralsingularity.upgrade.SingularityGate;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BasicInventorySlot.class, remap = false)
public abstract class BasicInventorySlotMixin implements SingularityGate {

    @Unique
    @Nullable
    private TileEntityMekanism astral_singularity$owner;

    @Override
    public void astral_singularity$setOwner(TileEntityMekanism tile) {
        astral_singularity$owner = tile;
    }

    @Unique
    private boolean astral_singularity$rejects(ItemStack stack, AutomationType automationType) {
        return astral_singularity$owner != null && automationType != AutomationType.INTERNAL
                && SingularityApi.isSingularity(stack) && !ProcessingUpgrade.isInstalled(astral_singularity$owner);
    }

    // isItemValid には入れない。工場の段を上げるときの中身の引き継ぎが setStack 経由で例外になる。
    @Inject(method = "insertItem", at = @At("HEAD"), cancellable = true)
    private void astral_singularity$insertItem(ItemStack stack, Action action, AutomationType automationType,
                                               CallbackInfoReturnable<ItemStack> cir) {
        if (astral_singularity$rejects(stack, automationType)) {
            cir.setReturnValue(stack);
        }
    }

    @Inject(method = "isItemValidForInsertion", at = @At("HEAD"), cancellable = true)
    private void astral_singularity$isItemValidForInsertion(ItemStack stack, AutomationType automationType,
                                                            CallbackInfoReturnable<Boolean> cir) {
        if (astral_singularity$rejects(stack, automationType)) {
            cir.setReturnValue(false);
        }
    }
}

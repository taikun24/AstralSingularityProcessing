package jp.main.taikun.astralsingularity.mixin;

import jp.main.taikun.astralsingularity.upgrade.SingularityMachines;
import mekanism.api.Upgrade;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentUpgrade;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 蓄電量は加工の tick 数にも左右される。機械は recalculateUpgrades の中で super を呼び出したあとに
 * tick 数を更新するので、recalculateUpgrades の中ではなく呼び出し終わったあとで計算する。
 */
@Mixin(value = TileComponentUpgrade.class, remap = false)
public abstract class TileComponentUpgradeMixin {

    @Shadow
    @Final
    private TileEntityMekanism tile;

    @Inject(method = "addUpgrades", at = @At("RETURN"))
    private void astral_singularity$added(Upgrade upgrade, int maxAvailable, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() > 0) {
            SingularityMachines.onUpgradesChanged(tile);
        }
    }

    @Inject(method = "removeUpgrade", at = @At("RETURN"))
    private void astral_singularity$removed(Upgrade upgrade, boolean removeAll, CallbackInfo ci) {
        SingularityMachines.onUpgradesChanged(tile);
    }

    @Inject(method = "read", at = @At("RETURN"))
    private void astral_singularity$loaded(CompoundTag tag, CallbackInfo ci) {
        SingularityMachines.onUpgradesChanged(tile);
    }
}

package jp.main.taikun.astralsingularity.mixin;

import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import jp.main.taikun.astralsingularity.upgrade.SingularityEnergy;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.tile.base.TileEntityMekanism;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MachineEnergyContainer.class, remap = false)
public abstract class MachineEnergyContainerMixin {

    @Shadow
    @Final
    protected TileEntityMekanism tile;

    @Unique
    private boolean astral_singularity$boosted;

    /**
     * 元の処理のあとに掛け直すのではなく、先に終わらせる。
     * setMaxEnergy は上限を超えた電力を捨てるので、一度でも元の上限に戻すと、読み込みのたびに電力が消える。
     */
    @Inject(method = "updateMaxEnergy", at = @At("HEAD"), cancellable = true)
    private void astral_singularity$updateMaxEnergy(CallbackInfo ci) {
        MachineEnergyContainer<?> self = (MachineEnergyContainer<?>) (Object) this;
        if (ProcessingUpgrade.isInstalled(tile)) {
            astral_singularity$boosted = true;
            self.setMaxEnergy(SingularityEnergy.storage(tile, self));
            ci.cancel();
        } else if (astral_singularity$boosted) {
            astral_singularity$boosted = false;
            self.setMaxEnergy(SingularityEnergy.normalStorage(tile, self));
            ci.cancel();
        }
    }
}

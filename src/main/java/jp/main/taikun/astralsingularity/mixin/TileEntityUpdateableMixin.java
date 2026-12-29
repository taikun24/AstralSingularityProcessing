package jp.main.taikun.astralsingularity.mixin;

import jp.main.taikun.astralsingularity.upgrade.SingularityMachines;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.base.TileEntityUpdateable;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** setLevel を持っているのは TileEntityMekanism ではなくこの親クラス。 */
@Mixin(TileEntityUpdateable.class)
public abstract class TileEntityUpdateableMixin {

    @Inject(method = "setLevel", at = @At("TAIL"))
    private void astral_singularity$attach(Level level, CallbackInfo ci) {
        if ((Object) this instanceof TileEntityMekanism tile) {
            SingularityMachines.attach(tile);
        }
    }
}

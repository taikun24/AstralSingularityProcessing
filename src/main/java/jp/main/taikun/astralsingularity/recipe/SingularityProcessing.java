package jp.main.taikun.astralsingularity.recipe;

import jp.main.taikun.astralsingularity.mixin.CachedRecipeAccessor;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import jp.main.taikun.astralsingularity.upgrade.SingularityEnergy;
import mekanism.api.math.FloatingLongSupplier;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.common.tile.base.TileEntityMekanism;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

public final class SingularityProcessing {

    private SingularityProcessing() {
    }

    /**
     * 機械が組み立てた加工に、電力の倍率とアップグレードの有無を足す。
     * 有無は毎 tick 見る。加工の途中で外されたとき、入力が残っている限り同じ CachedRecipe が使われ続けるため。
     */
    public static void adapt(CachedRecipe<?> cached, TileEntityMekanism tile) {
        CachedRecipeAccessor accessor = (CachedRecipeAccessor) cached;
        FloatingLongSupplier energy = accessor.astral_singularity$getPerTickEnergy();
        IntSupplier ticks = accessor.astral_singularity$getRequiredTicks();
        accessor.astral_singularity$setPerTickEnergy(() -> SingularityEnergy.perTick(energy.get(), ticks.getAsInt()));
        BooleanSupplier canFunction = accessor.astral_singularity$getCanHolderFunction();
        cached.setCanHolderFunction(() -> canFunction.getAsBoolean() && ProcessingUpgrade.isInstalled(tile));
    }
}

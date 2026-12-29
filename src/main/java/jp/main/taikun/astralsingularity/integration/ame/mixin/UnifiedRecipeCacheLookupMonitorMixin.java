package jp.main.taikun.astralsingularity.integration.ame.mixin;

import astral_mekanism.generalrecipe.cachedrecipe.GeneralCachedRecipe;
import astral_mekanism.generalrecipe.cachedrecipe.ICachedRecipe;
import astral_mekanism.generalrecipe.lookup.handler.IUnifiedRecipeLookUpHandler;
import astral_mekanism.generalrecipe.lookup.monitor.UnifiedRecipeCacheLookupMonitor;
import jp.main.taikun.astralsingularity.recipe.SingularityRecipe;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import jp.main.taikun.astralsingularity.upgrade.SingularityEnergy;
import mekanism.api.math.FloatingLongSupplier;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

/** Mekanism 側の RecipeCacheLookupMonitorMixin と同じことを、AME 独自の監視クラスに行う。 */
@Mixin(value = UnifiedRecipeCacheLookupMonitor.class, remap = false)
public abstract class UnifiedRecipeCacheLookupMonitorMixin {

    @Shadow
    @Final
    private IUnifiedRecipeLookUpHandler<?> handler;

    @Inject(method = "createNewCachedRecipe", at = @At("RETURN"))
    private void astral_singularity$adapt(Recipe<?> recipe, int cacheIndex, CallbackInfoReturnable<ICachedRecipe<?>> cir) {
        if (recipe instanceof SingularityRecipe && handler instanceof TileEntityMekanism tile
                && cir.getReturnValue() instanceof GeneralCachedRecipe<?> cached) {
            GeneralCachedRecipeAccessor accessor = (GeneralCachedRecipeAccessor) cached;
            FloatingLongSupplier energy = accessor.astral_singularity$getPerTickEnergy();
            IntSupplier ticks = accessor.astral_singularity$getRequiredTicks();
            accessor.astral_singularity$setPerTickEnergy(() -> SingularityEnergy.perTick(energy.get(), ticks.getAsInt()));
            BooleanSupplier canFunction = accessor.astral_singularity$getCanHolderFunction();
            cached.setCanHolderFunction(() -> canFunction.getAsBoolean() && ProcessingUpgrade.isInstalled(tile));
        }
    }
}

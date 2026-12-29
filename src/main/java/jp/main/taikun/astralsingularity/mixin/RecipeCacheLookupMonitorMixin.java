package jp.main.taikun.astralsingularity.mixin;

import jp.main.taikun.astralsingularity.recipe.SingularityProcessing;
import jp.main.taikun.astralsingularity.recipe.SingularityRecipe;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.common.recipe.lookup.IRecipeLookupHandler;
import mekanism.common.recipe.lookup.monitor.RecipeCacheLookupMonitor;
import mekanism.common.tile.base.TileEntityMekanism;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RecipeCacheLookupMonitor.class, remap = false)
public abstract class RecipeCacheLookupMonitorMixin {

    @Shadow
    @Final
    private IRecipeLookupHandler<?> handler;

    @Inject(method = "createNewCachedRecipe", at = @At("RETURN"))
    private void astral_singularity$adapt(MekanismRecipe recipe, int cacheIndex,
                                          CallbackInfoReturnable<CachedRecipe<?>> cir) {
        CachedRecipe<?> cached = cir.getReturnValue();
        if (recipe instanceof SingularityRecipe && cached != null && handler instanceof TileEntityMekanism tile) {
            SingularityProcessing.adapt(cached, tile);
        }
    }
}

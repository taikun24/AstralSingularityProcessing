package jp.main.taikun.astralsingularity.mixin;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import jp.main.taikun.astralsingularity.recipe.SingularityRecipes;
import jp.main.taikun.astralsingularity.upgrade.SingularityMachines;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.cache.AbstractInputRecipeCache;
import mekanism.common.recipe.lookup.cache.SingleInputRecipeCache;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/** 圧縮シンギュラリティで検索されたら、中身のアイテムで検索し直し、見つかったレシピを読み替えて返す。 */
@Mixin(value = SingleInputRecipeCache.class, remap = false)
public abstract class SingleInputRecipeCacheMixin extends AbstractInputRecipeCache<MekanismRecipe> {

    @Unique
    private final SingularityRecipes.Cache<MekanismRecipe> astral_singularity$converted = new SingularityRecipes.Cache<>();

    private SingleInputRecipeCacheMixin(MekanismRecipeType<MekanismRecipe, ?> recipeType) {
        super(recipeType);
    }

    @Shadow
    public abstract MekanismRecipe findFirstRecipe(Level level, Object input);

    @Shadow
    public abstract MekanismRecipe findTypeBasedRecipe(Level level, Object input, Predicate<MekanismRecipe> matchCriteria);

    @Unique
    private SingularityContent astral_singularity$read(ItemStack stack) {
        return SingularityMachines.isSupportedRecipeType(recipeType) ? SingularityApi.read(stack) : null;
    }

    @Inject(method = "clear", at = @At("TAIL"))
    private void astral_singularity$clear(CallbackInfo ci) {
        astral_singularity$converted.clear();
    }

    @Inject(method = "containsInput(Lnet/minecraft/world/level/Level;Ljava/lang/Object;)Z", at = @At("HEAD"), cancellable = true)
    private void astral_singularity$containsInput(Level level, Object input, CallbackInfoReturnable<Boolean> cir) {
        if (input instanceof ItemStack stack && SingularityApi.isSingularity(stack)) {
            cir.setReturnValue(findTypeBasedRecipe(level, stack, recipe -> true) != null);
        }
    }

    @Inject(method = "findFirstRecipe(Lnet/minecraft/world/level/Level;Ljava/lang/Object;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"), cancellable = true)
    private void astral_singularity$findFirstRecipe(Level level, Object input, CallbackInfoReturnable<MekanismRecipe> cir) {
        if (input instanceof ItemStack stack && SingularityApi.isSingularity(stack)) {
            SingularityContent content = astral_singularity$read(stack);
            cir.setReturnValue(content == null ? null : astral_singularity$converted.convert(
                    findFirstRecipe(level, content.innerStack(stack.getCount())), content));
        }
    }

    @Inject(method = "findTypeBasedRecipe(Lnet/minecraft/world/level/Level;Ljava/lang/Object;Ljava/util/function/Predicate;)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"), cancellable = true)
    private void astral_singularity$findTypeBasedRecipe(Level level, Object input, Predicate<MekanismRecipe> matchCriteria,
                                                        CallbackInfoReturnable<MekanismRecipe> cir) {
        if (input instanceof ItemStack stack && SingularityApi.isSingularity(stack)) {
            SingularityContent content = astral_singularity$read(stack);
            if (content == null) {
                cir.setReturnValue(null);
                return;
            }
            // 条件には出力スロットとの照合が入るので、元のレシピではなく読み替えたあとのレシピで判定する。
            MekanismRecipe base = findTypeBasedRecipe(level, content.innerStack(stack.getCount()), recipe -> {
                MekanismRecipe converted = astral_singularity$converted.convert(recipe, content);
                return converted != null && matchCriteria.test(converted);
            });
            cir.setReturnValue(astral_singularity$converted.convert(base, content));
        }
    }
}

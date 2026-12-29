package jp.main.taikun.astralsingularity.mixin;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import jp.main.taikun.astralsingularity.recipe.SingularityRecipes;
import jp.main.taikun.astralsingularity.upgrade.SingularityMachines;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.InputIngredient;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.cache.AbstractInputRecipeCache;
import mekanism.common.recipe.lookup.cache.DoubleInputRecipeCache;
import mekanism.common.recipe.lookup.cache.type.IInputCache;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * 入力が 2 つのレシピの検索。どちらかが圧縮シンギュラリティなら、その中身で元のレシピを探し、読み替えたものを返す。
 * 2 つ目の入力は結合機ではアイテム、それ以外では化学物質になる。
 */
@Mixin(value = DoubleInputRecipeCache.class, remap = false)
@SuppressWarnings({"rawtypes", "unchecked"})
public abstract class DoubleInputRecipeCacheMixin extends AbstractInputRecipeCache<MekanismRecipe> {

    @Unique
    private final SingularityRecipes.Cache<MekanismRecipe> astral_singularity$converted = new SingularityRecipes.Cache<>();

    @Shadow
    @Final
    private Set<MekanismRecipe> complexIngredientA;
    @Shadow
    @Final
    private Set<MekanismRecipe> complexIngredientB;
    @Shadow
    @Final
    private Function<MekanismRecipe, InputIngredient> inputAExtractor;
    @Shadow
    @Final
    private Function<MekanismRecipe, InputIngredient> inputBExtractor;
    @Shadow
    @Final
    private IInputCache cacheA;
    @Shadow
    @Final
    private IInputCache cacheB;

    private DoubleInputRecipeCacheMixin(MekanismRecipeType<MekanismRecipe, ?> recipeType) {
        super(recipeType);
    }

    @Unique
    private static boolean astral_singularity$isSingularity(Object input) {
        return input instanceof ItemStack stack && SingularityApi.isSingularity(stack);
    }

    @Unique
    private static boolean astral_singularity$isEmpty(Object input) {
        return input == null || input instanceof ItemStack stack && stack.isEmpty()
                || input instanceof ChemicalStack<?> chemical && chemical.isEmpty();
    }

    /** 読み替えたレシピのうち、空でない入力のすべてに種類が合うものを探す。段の違いは材料の側で判定される。 */
    @Unique
    private MekanismRecipe astral_singularity$find(Level level, Object inputA, Object inputB, Predicate<MekanismRecipe> criteria) {
        boolean byA = astral_singularity$isSingularity(inputA);
        ItemStack key = (ItemStack) (byA ? inputA : inputB);
        SingularityContent content = SingularityMachines.isSupportedRecipeType(recipeType) ? SingularityApi.read(key) : null;
        if (content == null) {
            return null;
        }
        initCacheIfNeeded(level);
        Predicate<MekanismRecipe> matches = base -> {
            MekanismRecipe recipe = astral_singularity$converted.convertPair(base, content.tier());
            return recipe != null
                    && (astral_singularity$isEmpty(inputA) || inputAExtractor.apply(recipe).testType(inputA))
                    && (astral_singularity$isEmpty(inputB) || inputBExtractor.apply(recipe).testType(inputB))
                    && criteria.test(recipe);
        };
        MekanismRecipe base = (MekanismRecipe) (byA ? cacheA : cacheB).findFirstRecipe(content.innerStack(key.getCount()), matches);
        if (base == null) {
            base = findFirstRecipe(byA ? complexIngredientA : complexIngredientB, matches);
        }
        return astral_singularity$converted.convertPair(base, content.tier());
    }

    @Inject(method = "clear", at = @At("TAIL"))
    private void astral_singularity$clear(CallbackInfo ci) {
        astral_singularity$converted.clear();
    }

    @Inject(method = "containsInputA", at = @At("HEAD"), cancellable = true)
    private void astral_singularity$containsInputA(Level level, Object input, CallbackInfoReturnable<Boolean> cir) {
        if (astral_singularity$isSingularity(input)) {
            cir.setReturnValue(astral_singularity$find(level, input, null, recipe -> true) != null);
        }
    }

    @Inject(method = "containsInputB", at = @At("HEAD"), cancellable = true)
    private void astral_singularity$containsInputB(Level level, Object input, CallbackInfoReturnable<Boolean> cir) {
        if (astral_singularity$isSingularity(input)) {
            cir.setReturnValue(astral_singularity$find(level, null, input, recipe -> true) != null);
        }
    }

    @Inject(method = {"containsInputAB", "containsInputBA"}, at = @At("HEAD"), cancellable = true)
    private void astral_singularity$containsPair(Level level, Object inputA, Object inputB, CallbackInfoReturnable<Boolean> cir) {
        if (astral_singularity$isSingularity(inputA) || astral_singularity$isSingularity(inputB)) {
            cir.setReturnValue(astral_singularity$find(level, inputA, inputB, recipe -> true) != null);
        }
    }

    @Inject(method = "findFirstRecipe(Lnet/minecraft/world/level/Level;Ljava/lang/Object;Ljava/lang/Object;Z)Lmekanism/api/recipes/MekanismRecipe;",
            at = @At("HEAD"), cancellable = true)
    private void astral_singularity$findFirstRecipe(Level level, Object inputA, Object inputB, boolean useCacheA,
                                                    CallbackInfoReturnable<MekanismRecipe> cir) {
        if (astral_singularity$isSingularity(inputA) || astral_singularity$isSingularity(inputB)) {
            cir.setReturnValue(astral_singularity$isEmpty(inputA) || astral_singularity$isEmpty(inputB) ? null
                    : astral_singularity$find(level, inputA, inputB, recipe -> ((BiPredicate) recipe).test(inputA, inputB)));
        }
    }

    @Inject(method = "findTypeBasedRecipe", at = @At("HEAD"), cancellable = true)
    private void astral_singularity$findTypeBasedRecipe(Level level, Object inputA, Object inputB, Predicate<MekanismRecipe> matchCriteria,
                                                        CallbackInfoReturnable<MekanismRecipe> cir) {
        if (astral_singularity$isSingularity(inputA) || astral_singularity$isSingularity(inputB)) {
            cir.setReturnValue(astral_singularity$isEmpty(inputA) ? null
                    : astral_singularity$find(level, inputA, inputB, matchCriteria));
        }
    }
}

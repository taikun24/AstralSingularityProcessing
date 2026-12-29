package jp.main.taikun.astralsingularity.integration.ame.mixin;

import astral_mekanism.generalrecipe.lookup.cache.recipe.SingleInputGeneralRecipeCache;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import jp.main.taikun.astralsingularity.recipe.SingularityRecipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/** Mekanism 側の SingleInputRecipeCacheMixin と同じ。精錬以外のレシピは読み替えの結果が null になる。 */
@Mixin(value = SingleInputGeneralRecipeCache.class, remap = false)
public abstract class SingleInputGeneralRecipeCacheMixin {

    @Unique
    private final SingularityRecipes.Cache<Recipe<?>> astral_singularity$converted = new SingularityRecipes.Cache<>();

    @Shadow
    public abstract Recipe<?> findFirstRecipe(Level level, Object input);

    @Shadow
    public abstract Recipe<?> findTypeBasedRecipe(Level level, Object input, Predicate<Recipe<?>> matchCriteria);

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

    @Inject(method = "findFirstRecipe(Lnet/minecraft/world/level/Level;Ljava/lang/Object;)Lnet/minecraft/world/item/crafting/Recipe;",
            at = @At("HEAD"), cancellable = true)
    private void astral_singularity$findFirstRecipe(Level level, Object input, CallbackInfoReturnable<Recipe<?>> cir) {
        if (input instanceof ItemStack stack && SingularityApi.isSingularity(stack)) {
            SingularityContent content = SingularityApi.read(stack);
            cir.setReturnValue(content == null ? null : astral_singularity$converted.convert(
                    findFirstRecipe(level, content.innerStack(stack.getCount())), content));
        }
    }

    @Inject(method = "findTypeBasedRecipe(Lnet/minecraft/world/level/Level;Ljava/lang/Object;Ljava/util/function/Predicate;)Lnet/minecraft/world/item/crafting/Recipe;",
            at = @At("HEAD"), cancellable = true)
    private void astral_singularity$findTypeBasedRecipe(Level level, Object input, Predicate<Recipe<?>> matchCriteria,
                                                        CallbackInfoReturnable<Recipe<?>> cir) {
        if (input instanceof ItemStack stack && SingularityApi.isSingularity(stack)) {
            SingularityContent content = SingularityApi.read(stack);
            if (content == null) {
                cir.setReturnValue(null);
                return;
            }
            Recipe<?> base = findTypeBasedRecipe(level, content.innerStack(stack.getCount()), recipe -> {
                Recipe<?> converted = astral_singularity$converted.convert(recipe, content);
                return converted != null && matchCriteria.test(converted);
            });
            cir.setReturnValue(astral_singularity$converted.convert(base, content));
        }
    }
}

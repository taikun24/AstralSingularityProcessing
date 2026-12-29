package jp.main.taikun.astralsingularity.recipe;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ChemicalDissolutionRecipe;
import mekanism.api.recipes.CombinerRecipe;
import mekanism.api.recipes.ItemStackGasToItemStackRecipe;
import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.api.recipes.MetallurgicInfuserRecipe;
import mekanism.api.recipes.SawmillRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.ingredients.creator.IngredientCreatorAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraftforge.common.crafting.StrictNBTIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** 既存のレシピの個数を、圧縮シンギュラリティの個数にそのまま読み替える。段数は入力と出力で同じ。 */
public final class SingularityRecipes {

    private SingularityRecipes() {
    }

    /** 出力に圧縮できないアイテムが入るレシピは {@code null}。 */
    @Nullable
    private static Recipe<?> convert(Recipe<?> base, SingularityContent content) {
        if (base instanceof ItemStackToItemStackRecipe recipe) {
            int needed = neededAmount(recipe.getInput(), content);
            if (needed <= 0) {
                return null;
            }
            ItemStack output = compress(recipe.getOutput(content.innerStack(needed)), content.tier());
            return isMissing(output) ? null
                    : new SingularityItemRecipe(recipe, ingredient(content, needed), output);
        }
        if (base instanceof SawmillRecipe recipe) {
            int needed = neededAmount(recipe.getInput(), content);
            if (needed <= 0) {
                return null;
            }
            ItemStack main = compress(first(recipe.getMainOutputDefinition()), content.tier());
            ItemStack secondary = compress(first(recipe.getSecondaryOutputDefinition()), content.tier());
            return main == null || secondary == null ? null
                    : new SingularitySawmillRecipe(recipe, ingredient(content, needed), main, secondary);
        }
        if (base instanceof SmeltingRecipe recipe) {
            // バニラの精錬は固定の結果を返すので、RegistryAccess は使われない。
            ItemStack output = compress(recipe.getResultItem(null), content.tier());
            return isMissing(output) ? null
                    : new SingularitySmeltingRecipe(recipe, vanillaIngredient(content), output);
        }
        return null;
    }

    /**
     * 入力が 2 つのレシピ。液体と化学物質は圧縮できないので、化学物質を使うレシピでは量を {@link SingularityApi#UNIT} 倍する。
     * 2 段目では long を超えるため、1 段目だけにする。
     */
    @Nullable
    private static Recipe<?> convertPair(Recipe<?> base, int tier) {
        if (base instanceof CombinerRecipe recipe) {
            ItemStack output = compress(first(recipe.getOutputDefinition()), tier);
            return isMissing(output) ? null : new SingularityCombinerRecipe(recipe, tier, output);
        }
        if (tier != 1) {
            return null;
        }
        if (base instanceof ItemStackGasToItemStackRecipe recipe) {
            ItemStack output = compress(first(recipe.getOutputDefinition()), tier);
            return isMissing(output) ? null : new SingularityGasItemRecipe(recipe, tier, output);
        }
        if (base instanceof MetallurgicInfuserRecipe recipe) {
            ItemStack output = compress(first(recipe.getOutputDefinition()), tier);
            return isMissing(output) ? null : new SingularityInfusingRecipe(recipe, tier, output);
        }
        if (base instanceof ChemicalDissolutionRecipe recipe) {
            ChemicalStack<?> output = recipe.getOutputDefinition().get(0).getChemicalStack().copy();
            if (output.getAmount() > Long.MAX_VALUE / SingularityApi.UNIT) {
                return null;
            }
            output.setAmount(output.getAmount() * SingularityApi.UNIT);
            return new SingularityDissolutionRecipe(recipe, tier, output);
        }
        return null;
    }

    private static boolean isMissing(@Nullable ItemStack output) {
        return output == null || output.isEmpty();
    }

    private static int neededAmount(ItemStackIngredient input, SingularityContent content) {
        return (int) Math.min(Integer.MAX_VALUE, input.getNeededAmount(content.innerStack(1)));
    }

    private static ItemStackIngredient ingredient(SingularityContent content, int amount) {
        return IngredientCreatorAccess.item().from(vanillaIngredient(content), amount);
    }

    private static Ingredient vanillaIngredient(SingularityContent content) {
        return StrictNBTIngredient.of(SingularityApi.create(content, 1));
    }

    private static ItemStack first(List<ItemStack> stacks) {
        return stacks.isEmpty() ? ItemStack.EMPTY : stacks.get(0);
    }

    /** 空のスタックは空のまま返す。圧縮できなければ {@code null}。 */
    @Nullable
    static ItemStack compress(ItemStack output, int tier) {
        if (output.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return SingularityApi.canCompress(output) ? SingularityApi.create(output.getItem(), tier, output.getCount()) : null;
    }

    /**
     * 読み替えた結果を覚えておく。Mekanism の機械はレシピのインスタンスが変わらないことを前提に進み具合を持つ。
     * シングルプレイではクライアントとサーバーの両方のスレッドから呼び出される。
     */
    public static final class Cache<RECIPE extends Recipe<?>> {

        private final ConcurrentHashMap<Key, Optional<Recipe<?>>> converted = new ConcurrentHashMap<>();

        @Nullable
        public RECIPE convert(@Nullable RECIPE base, SingularityContent content) {
            return base == null ? null : get(new Key(base, content), () -> SingularityRecipes.convert(base, content));
        }

        /** 入力が 2 つのレシピを読み替える。中身のアイテムは読み替えたレシピが自分で確かめる。 */
        @Nullable
        public RECIPE convertPair(@Nullable RECIPE base, int tier) {
            return base == null ? null : get(new Key(base, tier), () -> SingularityRecipes.convertPair(base, tier));
        }

        @Nullable
        @SuppressWarnings("unchecked") // 読み替えたレシピは元のレシピと同じ基底クラスになる。
        private RECIPE get(Key key, Supplier<Recipe<?>> converter) {
            return (RECIPE) converted.computeIfAbsent(key, ignored -> Optional.ofNullable(converter.get())).orElse(null);
        }

        public void clear() {
            converted.clear();
        }

        private record Key(Recipe<?> base, Object variant) {
        }
    }
}

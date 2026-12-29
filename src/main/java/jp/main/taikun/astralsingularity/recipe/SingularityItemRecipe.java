package jp.main.taikun.astralsingularity.recipe;

import mekanism.api.recipes.ItemStackToItemStackRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** 粉砕・濃縮・精錬のレシピを圧縮シンギュラリティに読み替えたもの。レシピ一覧には登録しない。 */
class SingularityItemRecipe extends ItemStackToItemStackRecipe implements SingularityRecipe {

    private final ItemStackToItemStackRecipe base;

    SingularityItemRecipe(ItemStackToItemStackRecipe base, ItemStackIngredient input, ItemStack output) {
        super(base.getId(), input, output);
        this.base = base;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return base.getSerializer();
    }

    @Override
    public RecipeType<?> getType() {
        return base.getType();
    }
}

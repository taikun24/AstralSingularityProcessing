package jp.main.taikun.astralsingularity.recipe;

import mekanism.api.recipes.SawmillRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** 製材のレシピを圧縮シンギュラリティに読み替えたもの。副産物は圧縮シンギュラリティ 1 個を単位に抽選する。 */
class SingularitySawmillRecipe extends SawmillRecipe implements SingularityRecipe {

    private final SawmillRecipe base;

    SingularitySawmillRecipe(SawmillRecipe base, ItemStackIngredient input, ItemStack main, ItemStack secondary) {
        super(base.getId(), input, main, secondary, base.getSecondaryChance());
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

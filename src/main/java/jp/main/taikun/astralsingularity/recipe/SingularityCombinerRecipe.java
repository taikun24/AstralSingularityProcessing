package jp.main.taikun.astralsingularity.recipe;

import mekanism.api.recipes.CombinerRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** 結合のレシピを圧縮シンギュラリティに読み替えたもの。2 つの入力は同じ段に限る。 */
class SingularityCombinerRecipe extends CombinerRecipe implements SingularityRecipe {

    private final CombinerRecipe base;

    SingularityCombinerRecipe(CombinerRecipe base, int tier, ItemStack output) {
        super(base.getId(), new SingularityIngredient(base.getMainInput(), tier),
                new SingularityIngredient(base.getExtraInput(), tier), output);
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

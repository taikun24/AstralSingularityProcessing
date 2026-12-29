package jp.main.taikun.astralsingularity.recipe;

import mekanism.api.recipes.MetallurgicInfuserRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** 冶金吹込のレシピを圧縮シンギュラリティに読み替えたもの。 */
class SingularityInfusingRecipe extends MetallurgicInfuserRecipe implements SingularityRecipe {

    private final MetallurgicInfuserRecipe base;

    SingularityInfusingRecipe(MetallurgicInfuserRecipe base, int tier, ItemStack output) {
        super(base.getId(), new SingularityIngredient(base.getItemInput(), tier),
                new ScaledChemicalIngredient.OfInfusion(base.getChemicalInput()), output);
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

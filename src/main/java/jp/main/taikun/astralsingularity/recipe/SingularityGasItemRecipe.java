package jp.main.taikun.astralsingularity.recipe;

import mekanism.api.recipes.ItemStackGasToItemStackRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** 浄化・注入・圧縮のレシピを圧縮シンギュラリティに読み替えたもの。 */
class SingularityGasItemRecipe extends ItemStackGasToItemStackRecipe implements SingularityRecipe {

    private final ItemStackGasToItemStackRecipe base;

    SingularityGasItemRecipe(ItemStackGasToItemStackRecipe base, int tier, ItemStack output) {
        super(base.getId(), new SingularityIngredient(base.getItemInput(), tier),
                new ScaledChemicalIngredient.OfGas(base.getChemicalInput()), output);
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

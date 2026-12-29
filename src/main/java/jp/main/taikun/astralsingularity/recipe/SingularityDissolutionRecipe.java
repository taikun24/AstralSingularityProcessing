package jp.main.taikun.astralsingularity.recipe;

import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ChemicalDissolutionRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** 溶解のレシピを圧縮シンギュラリティに読み替えたもの。出力は普通の化学物質になる。 */
class SingularityDissolutionRecipe extends ChemicalDissolutionRecipe implements SingularityRecipe {

    private final ChemicalDissolutionRecipe base;

    SingularityDissolutionRecipe(ChemicalDissolutionRecipe base, int tier, ChemicalStack<?> output) {
        super(base.getId(), new SingularityIngredient(base.getItemInput(), tier),
                new ScaledChemicalIngredient.OfGas(base.getGasInput()), output);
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

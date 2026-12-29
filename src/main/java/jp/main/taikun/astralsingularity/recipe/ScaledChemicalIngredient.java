package jp.main.taikun.astralsingularity.recipe;

import com.google.gson.JsonElement;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.infuse.InfuseType;
import mekanism.api.chemical.infuse.InfusionStack;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import net.minecraft.network.FriendlyByteBuf;

import java.util.List;

/** 元のレシピの化学物質の量を {@link SingularityApi#UNIT} 倍したもの。 */
abstract class ScaledChemicalIngredient<CHEMICAL extends Chemical<CHEMICAL>, STACK extends ChemicalStack<CHEMICAL>>
        implements ChemicalStackIngredient<CHEMICAL, STACK> {

    private final ChemicalStackIngredient<CHEMICAL, STACK> base;

    private ScaledChemicalIngredient(ChemicalStackIngredient<CHEMICAL, STACK> base) {
        this.base = base;
    }

    @Override
    public boolean test(STACK stack) {
        return testType(stack) && stack.getAmount() >= getNeededAmount(stack);
    }

    @Override
    public boolean testType(STACK stack) {
        return base.testType(stack);
    }

    @Override
    public boolean testType(CHEMICAL chemical) {
        return base.testType(chemical);
    }

    @Override
    public STACK getMatchingInstance(STACK stack) {
        return withAmount(stack, test(stack) ? getNeededAmount(stack) : 0);
    }

    @Override
    public long getNeededAmount(STACK stack) {
        return base.getNeededAmount(stack) * SingularityApi.UNIT;
    }

    @Override
    public List<STACK> getRepresentations() {
        return base.getRepresentations().stream()
                .map(stack -> withAmount(stack, stack.getAmount() * SingularityApi.UNIT))
                .toList();
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        throw new UnsupportedOperationException();
    }

    @Override
    public JsonElement serialize() {
        throw new UnsupportedOperationException();
    }

    /** 0 mB なら空になる。 */
    protected abstract STACK withAmount(STACK stack, long amount);

    static final class OfGas extends ScaledChemicalIngredient<Gas, GasStack> implements ChemicalStackIngredient.GasStackIngredient {

        OfGas(ChemicalStackIngredient<Gas, GasStack> base) {
            super(base);
        }

        @Override
        protected GasStack withAmount(GasStack stack, long amount) {
            return new GasStack(stack, amount);
        }
    }

    static final class OfInfusion extends ScaledChemicalIngredient<InfuseType, InfusionStack>
            implements ChemicalStackIngredient.InfusionStackIngredient {

        OfInfusion(ChemicalStackIngredient<InfuseType, InfusionStack> base) {
            super(base);
        }

        @Override
        protected InfusionStack withAmount(InfusionStack stack, long amount) {
            return new InfusionStack(stack, amount);
        }
    }
}

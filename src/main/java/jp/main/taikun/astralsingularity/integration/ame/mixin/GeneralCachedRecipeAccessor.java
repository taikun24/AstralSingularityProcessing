package jp.main.taikun.astralsingularity.integration.ame.mixin;

import astral_mekanism.generalrecipe.cachedrecipe.GeneralCachedRecipe;
import mekanism.api.math.FloatingLongSupplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

@Mixin(value = GeneralCachedRecipe.class, remap = false)
public interface GeneralCachedRecipeAccessor {

    @Accessor("perTickEnergy")
    FloatingLongSupplier astral_singularity$getPerTickEnergy();

    @Accessor("perTickEnergy")
    void astral_singularity$setPerTickEnergy(FloatingLongSupplier supplier);

    @Accessor("requiredTicks")
    IntSupplier astral_singularity$getRequiredTicks();

    @Accessor("canHolderFunction")
    BooleanSupplier astral_singularity$getCanHolderFunction();
}

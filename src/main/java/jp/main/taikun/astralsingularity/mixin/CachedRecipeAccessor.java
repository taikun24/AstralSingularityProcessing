package jp.main.taikun.astralsingularity.mixin;

import mekanism.api.math.FloatingLongSupplier;
import mekanism.api.recipes.cache.CachedRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

@Mixin(value = CachedRecipe.class, remap = false)
public interface CachedRecipeAccessor {

    @Accessor("perTickEnergy")
    FloatingLongSupplier astral_singularity$getPerTickEnergy();

    @Accessor("perTickEnergy")
    void astral_singularity$setPerTickEnergy(FloatingLongSupplier supplier);

    @Accessor("requiredTicks")
    IntSupplier astral_singularity$getRequiredTicks();

    @Accessor("canHolderFunction")
    BooleanSupplier astral_singularity$getCanHolderFunction();
}

package jp.main.taikun.astralsingularity.recipe;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/**
 * バニラの精錬レシピを圧縮シンギュラリティに読み替えたもの。AME の精錬機がこの形のまま使う。
 * 経験値は電力と同じ扱いで、段数によらず 1 段目の個数分にする。
 */
class SingularitySmeltingRecipe extends SmeltingRecipe implements SingularityRecipe {

    SingularitySmeltingRecipe(SmeltingRecipe base, Ingredient input, ItemStack output) {
        super(base.getId(), base.getGroup(), base.category(), input, output,
                base.getExperience() * SingularityApi.UNIT, base.getCookingTime());
    }
}

package jp.main.taikun.astralsingularity.recipe;

import com.google.gson.JsonElement;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** 元の材料に合うアイテムを中身に持つ、段 {@code tier} の圧縮シンギュラリティ。 */
final class SingularityIngredient extends ItemStackIngredient {

    private final ItemStackIngredient base;
    private final int tier;

    SingularityIngredient(ItemStackIngredient base, int tier) {
        this.base = base;
        this.tier = tier;
    }

    /** 段が違うときは {@code null}。 */
    @Nullable
    private ItemStack unwrap(ItemStack stack) {
        SingularityContent content = SingularityApi.read(stack);
        return content == null || content.tier() != tier ? null : content.innerStack(stack.getCount());
    }

    @Override
    public boolean test(ItemStack stack) {
        ItemStack inner = unwrap(stack);
        return inner != null && base.test(inner);
    }

    @Override
    public boolean testType(ItemStack stack) {
        ItemStack inner = unwrap(stack);
        return inner != null && base.testType(inner);
    }

    @Override
    public ItemStack getMatchingInstance(ItemStack stack) {
        return test(stack) ? stack.copyWithCount((int) getNeededAmount(stack)) : ItemStack.EMPTY;
    }

    @Override
    public long getNeededAmount(ItemStack stack) {
        ItemStack inner = unwrap(stack);
        return inner == null ? 0 : base.getNeededAmount(inner);
    }

    @Override
    public List<ItemStack> getRepresentations() {
        return base.getRepresentations().stream()
                .filter(SingularityApi::canCompress)
                .map(stack -> SingularityApi.create(stack.getItem(), tier, stack.getCount()))
                .toList();
    }

    // 読み替えたレシピは一覧に登録しないので、保存も同期もされない。
    @Override
    public void write(FriendlyByteBuf buffer) {
        throw new UnsupportedOperationException();
    }

    @Override
    public JsonElement serialize() {
        throw new UnsupportedOperationException();
    }
}

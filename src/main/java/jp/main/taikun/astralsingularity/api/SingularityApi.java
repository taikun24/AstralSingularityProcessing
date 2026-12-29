package jp.main.taikun.astralsingularity.api;

import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.config.ASPConfig;
import jp.main.taikun.astralsingularity.item.SingularityItem;
import jp.main.taikun.astralsingularity.registry.ASPItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;

/**
 * 普通のアイテムと圧縮シンギュラリティの変換。
 * ほかの Mod (InsaneAE など) からも呼び出すので、Mekanism と AE2 の型を出さない。
 */
public final class SingularityApi {

    /** 1 段上がるのに必要な個数。 */
    public static final int UNIT = Integer.MAX_VALUE;
    public static final BigInteger BIG_UNIT = BigInteger.valueOf(UNIT);

    /** 設定できる段数の上限。 */
    public static final int TIER_LIMIT = Integer.MAX_VALUE;

    public static final TagKey<Item> UNCOMPRESSIBLE =
            TagKey.create(Registries.ITEM, AstralSingularity.rl("uncompressible"));

    private static final String NBT_ID = "id";
    private static final String NBT_TIER = "tier";

    private SingularityApi() {
    }

    /** 設定で許可されている段数の上限。 */
    public static int maxTier() {
        return ASPConfig.maxTier();
    }

    /** 段 {@code tier} の 1 個に入っている元のアイテムの個数。0 段は 1 個。1 段につき 31 ビット増えるので、低い段だけで使うこと。 */
    public static BigInteger unitsOf(int tier) {
        return BIG_UNIT.pow(tier);
    }

    public static boolean isSingularity(ItemStack stack) {
        return stack.getItem() instanceof SingularityItem;
    }

    /** NBT 付きのアイテムは {@code false}。中身を NBT 込みで区別しないため。 */
    public static boolean canCompress(ItemStack stack) {
        return !stack.isEmpty() && !stack.hasTag() && canCompress(stack.getItem());
    }

    public static boolean canCompress(Item item) {
        if (item == Items.AIR || item instanceof SingularityItem) {
            return false;
        }
        ItemStack stack = new ItemStack(item);
        return stack.getMaxStackSize() > 1 && !stack.isDamageableItem() && !stack.is(UNCOMPRESSIBLE);
    }

    /** 中身が読めないとき (元の Mod が抜けたなど) は {@code null}。 */
    @Nullable
    public static SingularityContent read(ItemStack stack) {
        return isSingularity(stack) ? read(stack.getTag()) : null;
    }

    @Nullable
    public static SingularityContent read(@Nullable CompoundTag tag) {
        if (tag == null || !tag.contains(NBT_ID, Tag.TAG_STRING)) {
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(NBT_ID));
        int tier = tag.getInt(NBT_TIER);
        if (id == null || tier < 1) {
            return null;
        }
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null || item == Items.AIR ? null : new SingularityContent(item, tier);
    }

    public static ItemStack create(SingularityContent content, int count) {
        return create(content.item(), content.tier(), count);
    }

    public static ItemStack create(Item item, int tier, int count) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(ASPItems.SINGULARITY.get(), count);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(NBT_ID, id.toString());
        tag.putInt(NBT_TIER, tier);
        return stack;
    }
}

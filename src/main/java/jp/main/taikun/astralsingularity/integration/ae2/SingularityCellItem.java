package jp.main.taikun.astralsingularity.integration.ae2;

import appeng.api.config.FuzzyMode;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.core.localization.Tooltips;
import appeng.items.contents.CellConfig;
import appeng.util.ConfigInventory;
import jp.main.taikun.astralsingularity.ASPLang;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.item.SingularityItem;
import jp.main.taikun.astralsingularity.singularity.TierDigits;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** 入れるアイテムはセルワークベンチで制限できる。元のアイテムと圧縮シンギュラリティのどちらで設定しても同じ。 */
public class SingularityCellItem extends Item implements ICellWorkbenchItem {

    /** 低い段と、中身のいちばん上の段を出す。取り出す段は制限しない。 */
    public static final int SHOWN_AUTO = Integer.MAX_VALUE;
    /** 続けて並べる段の上限。 */
    public static final int MAX_SHOWN = 3;

    private static final String NBT_SHOWN = "shownTier";

    public SingularityCellItem(Properties properties) {
        super(properties);
    }

    /** 端末に出すいちばん上の段。0 なら元のアイテムだけを出す。 */
    public static int shownTier(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(NBT_SHOWN, Tag.TAG_INT)
                ? Math.max(0, Math.min(maxShown(), tag.getInt(NBT_SHOWN))) : SHOWN_AUTO;
    }

    private static int maxShown() {
        return Math.min(MAX_SHOWN, SingularityApi.maxTier());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            int shown = shownTier(stack);
            if (shown == 0) {
                stack.removeTagKey(NBT_SHOWN);
            } else {
                stack.getOrCreateTag().putInt(NBT_SHOWN, shown == SHOWN_AUTO ? maxShown() : shown - 1);
            }
            player.displayClientMessage(shownText(stack), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static Component shownText(ItemStack stack) {
        int shown = shownTier(stack);
        if (shown == SHOWN_AUTO) {
            return ASPLang.CELL_SHOWN_AUTO.translate();
        }
        return shown == 0 ? ASPLang.CELL_SHOWN_NONE.translate() : ASPLang.CELL_SHOWN.translate(SingularityItem.tierName(shown));
    }

    /** 個数には上限がないので、入っている数だけを出す。種類の文章は AE2 のセルと同じものを使う。 */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        SingularityCellInventory cell = new SingularityCellInventory(stack, null);
        tooltip.add(ASPLang.CELL_AMOUNT.translate(TierDigits.format(cell.contents().values())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Tooltips.typesUsed(cell.types(), SingularityCellInventory.MAX_TYPES));
    }

    @Override
    public ConfigInventory getConfigInventory(ItemStack stack) {
        return CellConfig.create(key -> {
            SingularityKeys.ItemTier content = SingularityKeys.read(key);
            return content != null && SingularityApi.canCompress(content.item());
        }, stack);
    }

    @Override
    public IUpgradeInventory getUpgrades(ItemStack stack) {
        return UpgradeInventories.forItem(stack, 1);
    }

    /** 中身は NBT を持たないアイテムだけなので、あいまい検索はない。 */
    @Override
    public FuzzyMode getFuzzyMode(ItemStack stack) {
        return FuzzyMode.IGNORE_ALL;
    }

    @Override
    public void setFuzzyMode(ItemStack stack, FuzzyMode mode) {
    }
}

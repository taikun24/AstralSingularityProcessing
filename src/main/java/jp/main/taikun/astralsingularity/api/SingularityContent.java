package jp.main.taikun.astralsingularity.api;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 圧縮シンギュラリティの中身。{@code tier} は 1 から始まる段数。 */
public record SingularityContent(Item item, int tier) {

    public SingularityContent {
        if (tier < 1) {
            throw new IllegalArgumentException("tier must be positive: " + tier);
        }
    }

    public ItemStack innerStack(int count) {
        return new ItemStack(item, count);
    }

    public SingularityContent withItem(Item newItem) {
        return new SingularityContent(newItem, tier);
    }
}

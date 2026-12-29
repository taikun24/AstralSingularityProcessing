package jp.main.taikun.astralsingularity.integration.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import appeng.core.definitions.AEItems;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.singularity.TierDigits;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * ME シンギュラリティセルの在庫。種類ごとに全部をまとめた量だけを持ち、
 * 元のアイテムとしても圧縮シンギュラリティとしても出し入れできる。
 */
public final class SingularityCellInventory implements StorageCell {

    public static final int MAX_TYPES = 63;

    private static final double IDLE_DRAIN = 5;
    private static final String NBT_CONTENTS = "contents";
    private static final String NBT_ID = "id";
    private static final String NBT_TIERS = "tiers";
    /** 総数を整数のまま持っていたころの保存形式。 */
    private static final String NBT_OLD_AMOUNT = "amount";

    private final ItemStack stack;
    @Nullable
    private final ISaveProvider host;
    private final int shownTier;
    /** セルワークベンチで設定したアイテム。空なら制限しない。 */
    private final Set<Item> filter = new HashSet<>();
    /** 反転カードが入っていて、設定したアイテムのほうを入れない。 */
    private final boolean inverted;
    private final Map<Item, TierDigits> amounts = new LinkedHashMap<>();
    /** 元の Mod が抜けて読めない分。戻したときに復元できるように、そのまま書き戻す。 */
    private final ListTag unreadable = new ListTag();
    private boolean persisted = true;

    public SingularityCellInventory(ItemStack stack, @Nullable ISaveProvider host) {
        this.stack = stack;
        this.host = host;
        this.shownTier = SingularityCellItem.shownTier(stack);
        if (stack.getItem() instanceof SingularityCellItem cell) {
            for (AEKey key : cell.getConfigInventory(stack).keySet()) {
                SingularityKeys.ItemTier content = SingularityKeys.read(key);
                if (content != null) {
                    filter.add(content.item());
                }
            }
            inverted = cell.getUpgrades(stack).isInstalled(AEItems.INVERTER_CARD);
        } else {
            inverted = false;
        }
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            for (Tag entry : tag.getList(NBT_CONTENTS, Tag.TAG_COMPOUND)) {
                load((CompoundTag) entry);
            }
        }
    }

    private void load(CompoundTag entry) {
        ResourceLocation id = ResourceLocation.tryParse(entry.getString(NBT_ID));
        Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
        if (item == null || item == Items.AIR || amounts.containsKey(item)) {
            unreadable.add(entry);
            return;
        }
        TierDigits amount = new TierDigits();
        byte[] old = entry.getByteArray(NBT_OLD_AMOUNT);
        if (old.length > 0) {
            amount = TierDigits.of(new BigInteger(old));
        } else {
            amount.read(entry.getCompound(NBT_TIERS));
        }
        if (!amount.isZero()) {
            amounts.put(item, amount);
        }
    }

    public Map<Item, TierDigits> contents() {
        return Collections.unmodifiableMap(amounts);
    }

    public int types() {
        return amounts.size() + unreadable.size();
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        SingularityKeys.ItemTier content = SingularityKeys.read(what);
        if (amount <= 0 || content == null || !accepts(content.item())) {
            return 0;
        }
        if (mode == Actionable.MODULATE) {
            amounts.computeIfAbsent(content.item(), item -> new TierDigits()).add(content.tier(), amount);
            changed();
        }
        return amount;
    }

    private boolean accepts(Item item) {
        if (!isAllowed(item)) {
            return false;
        }
        return amounts.containsKey(item) || types() < MAX_TYPES && SingularityApi.canCompress(item);
    }

    private boolean isAllowed(Item item) {
        return filter.isEmpty() || filter.contains(item) != inverted;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        SingularityKeys.ItemTier content = SingularityKeys.read(what);
        if (amount <= 0 || content == null || content.tier() > shownTier) {
            return 0;
        }
        TierDigits total = amounts.get(content.item());
        if (total == null) {
            return 0;
        }
        long taken = Math.min(amount, total.countAt(content.tier()));
        if (mode == Actionable.MODULATE && taken > 0) {
            total.subtract(content.tier(), taken);
            if (total.isZero()) {
                amounts.remove(content.item());
            }
            changed();
        }
        return taken;
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        amounts.forEach((item, total) -> {
            SingularityKeys.report(out, item, total, 0, Math.min(shownTier, SingularityCellItem.MAX_SHOWN));
            int top = (int) Math.min(total.highest(0, Integer.MAX_VALUE), SingularityApi.maxTier());
            if (shownTier == SingularityCellItem.SHOWN_AUTO && top > SingularityCellItem.MAX_SHOWN) {
                // 高い段で入れたものが見えなくならないように、いちばん上の段も出す。
                SingularityKeys.report(out, SingularityKeys.of(item, top), total.countAt(top));
            }
        });
    }

    @Override
    public boolean isPreferredStorageFor(AEKey what, IActionSource source) {
        SingularityKeys.ItemTier content = SingularityKeys.read(what);
        return content != null && (amounts.containsKey(content.item()) || !filter.isEmpty() && !inverted && filter.contains(content.item()));
    }

    private void changed() {
        persisted = false;
        if (host != null) {
            host.saveChanges();
        } else {
            persist();
        }
    }

    @Override
    public void persist() {
        if (persisted) {
            return;
        }
        ListTag list = unreadable.copy();
        amounts.forEach((item, amount) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString(NBT_ID, String.valueOf(ForgeRegistries.ITEMS.getKey(item)));
            entry.put(NBT_TIERS, amount.write());
            list.add(entry);
        });
        if (list.isEmpty()) {
            stack.removeTagKey(NBT_CONTENTS);
        } else {
            stack.getOrCreateTag().put(NBT_CONTENTS, list);
        }
        persisted = true;
    }

    @Override
    public CellState getStatus() {
        int types = types();
        return types == 0 ? CellState.EMPTY : types < MAX_TYPES ? CellState.NOT_EMPTY : CellState.TYPES_FULL;
    }

    @Override
    public double getIdleDrain() {
        return IDLE_DRAIN;
    }

    @Override
    public boolean canFitInsideCell() {
        return types() == 0;
    }

    @Override
    public Component getDescription() {
        return stack.getHoverName();
    }
}

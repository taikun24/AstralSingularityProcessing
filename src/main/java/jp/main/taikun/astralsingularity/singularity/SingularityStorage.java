package jp.main.taikun.astralsingularity.singularity;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** 機械の中身。1 種類のアイテムを、段ごとの個数で持つ。0 段が元のアイテム。 */
public final class SingularityStorage {

    private static final int UNIT = SingularityApi.UNIT;
    private static final String NBT_ID = "id";
    private static final String NBT_TIERS = "tiers";
    /** 段が 8 までだったころの保存形式。 */
    private static final String NBT_OLD_DIGITS = "digits";

    @Nullable
    private Item item;
    private final TierDigits digits = new TierDigits();

    @Nullable
    public Item item() {
        return item;
    }

    public int count(int tier) {
        return digits.get(tier);
    }

    public boolean isEmpty() {
        return item == null;
    }

    public boolean matches(Item other) {
        return item == null || item == other;
    }

    /**
     * 段 {@code tier} を {@code count} 個足し、{@code target} まで繰り上げる。{@code target} の桁だけは繰り上がらずにたまる。
     *
     * @return 受け取れた個数
     */
    public long insert(Item what, int tier, long count, int target, boolean simulate) {
        if (count <= 0 || tier > target || !matches(what)) {
            return 0;
        }
        long accepted = Math.min(count, room(tier, target));
        if (!simulate && accepted > 0) {
            item = what;
            digits.add(tier, accepted, target);
        }
        return accepted;
    }

    /** 段 {@code tier} で数えて、あと何個入るか。long に収まらなければ {@link Long#MAX_VALUE}。 */
    private long room(int tier, int target) {
        long room = UNIT - digits.get(target);
        for (long t = target - 1L; t >= tier; t--) {
            long gap = UNIT - 1L - digits.get(t);
            if (room == 0 && gap == 0) {
                t = Math.max(tier, digits.runStart(t));
                continue;
            }
            if (room > (Long.MAX_VALUE - Math.max(gap, 0)) / UNIT) {
                return Long.MAX_VALUE;
            }
            room = room * UNIT + gap;
            // 目標を下げて上げ直すと、目標の下の段まで上限にある。負のまま続けると long があふれて正に戻る。
            if (room < 0) {
                return 0;
            }
        }
        return room;
    }

    /** 目標の段を上げたときに、上限までたまっていた桁を繰り上げる。 */
    public void carryUpTo(int target) {
        for (long tier = digits.lowest(0); tier >= 0 && tier < target; tier = digits.lowest(digits.runEnd(tier))) {
            if (digits.get(tier) != UNIT) {
                continue;
            }
            long full = Math.min(target, digits.runEnd(tier)) - 1;
            long next = full + 1;
            if (digits.get(next) == UNIT) {
                break;
            }
            if (digits.get(next) == UNIT - 1) {
                next = Math.min(target, digits.runEnd(next));
            }
            if (digits.get(next) == UNIT) {
                // 1 つ上が満杯なので、その手前で止まる。
                digits.fill(full, next - 1, 0);
                digits.set(next - 1, UNIT);
                tier = next - 2;
            } else {
                digits.fill(full, next, 0);
                digits.set(next, digits.get(next) + 1);
                tier = next - 1;
            }
        }
    }

    public void remove(int tier, int count) {
        int held = digits.get(tier);
        if (count < 0 || count > held) {
            throw new IllegalArgumentException("cannot remove " + count + " of tier " + tier + ", have " + held);
        }
        digits.set(tier, held - count);
        if (digits.isZero()) {
            item = null;
        }
    }

    /** 中身が 1 個のシンギュラリティだけの状態にする。空のときだけ呼び出すこと。 */
    public void load(Item what, int tier) {
        if (!isEmpty()) {
            throw new IllegalStateException("storage is not empty");
        }
        item = what;
        digits.set(tier, 1);
    }

    /** {@code target} が 0 個なら、上の段を 1 個崩して作る。 */
    public void breakDownTo(int target) {
        if (digits.get(target) > 0) {
            return;
        }
        long from = digits.lowest(target);
        if (from < 0) {
            return;
        }
        digits.set(from, digits.get(from) - 1);
        digits.fill(target + 1L, from, UNIT - 1);
        digits.set(target, UNIT);
    }

    /** {@code from} から {@code to} までで、中身のあるいちばん上の段。なければ -1。 */
    public int highest(int from, int to) {
        return (int) digits.highest(from, to);
    }

    public List<Integer> shown(int limit) {
        return digits.shown(limit);
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        ResourceLocation id = item == null ? null : ForgeRegistries.ITEMS.getKey(item);
        if (id != null) {
            tag.putString(NBT_ID, id.toString());
            tag.put(NBT_TIERS, digits.write());
        }
        return tag;
    }

    public void read(CompoundTag tag) {
        item = null;
        digits.clear();
        ResourceLocation id = tag.contains(NBT_ID, Tag.TAG_STRING) ? ResourceLocation.tryParse(tag.getString(NBT_ID)) : null;
        Item saved = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
        if (saved == null || saved == Items.AIR) {
            return;
        }
        digits.read(tag.getCompound(NBT_TIERS));
        int[] old = tag.getIntArray(NBT_OLD_DIGITS);
        for (int tier = 0; tier < old.length; tier++) {
            digits.set(tier, Math.max(0, old[tier]));
        }
        item = digits.isZero() ? null : saved;
    }
}

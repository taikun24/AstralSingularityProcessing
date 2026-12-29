package jp.main.taikun.astralsingularity.singularity;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import net.minecraft.nbt.CompoundTag;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 段ごとの個数。{@link SingularityApi#UNIT} 進法の桁にあたる。
 *
 * <p>段は 2^31 - 1 まであり、総数にすると約 660 億ビットになるので、{@link BigInteger} では持てない。
 * 上の段を 1 個崩すと、その下の全部の段が同じ個数になる。そこで、同じ個数が続く範囲を 1 つにまとめて持つ。
 */
public final class TierDigits {

    private static final int UNIT = SingularityApi.UNIT;
    private static final String NBT_STARTS = "starts";
    private static final String NBT_VALUES = "values";

    /** 範囲の始まりの段と、次の範囲までの個数。最初の範囲より下は 0 個。隣り合う範囲の個数は必ず違う。 */
    private final TreeMap<Long, Integer> steps = new TreeMap<>();

    public int get(long tier) {
        Map.Entry<Long, Integer> step = steps.floorEntry(tier);
        return step == null ? 0 : step.getValue();
    }

    public void set(long tier, int count) {
        fill(tier, tier + 1, count);
    }

    /** {@code from} 以上 {@code to} 未満の段を、すべて {@code count} 個にする。 */
    public void fill(long from, long to, int count) {
        if (from >= to) {
            return;
        }
        int before = get(from - 1);
        int after = get(to);
        steps.subMap(from, true, to, true).clear();
        if (before != count) {
            steps.put(from, count);
        }
        if (after != count) {
            steps.put(to, after);
        }
    }

    public void clear() {
        steps.clear();
    }

    public boolean isZero() {
        return steps.isEmpty();
    }

    /** {@code tier} と同じ個数が続く範囲の、次の段。 */
    public long runEnd(long tier) {
        Long next = steps.higherKey(tier);
        return next == null ? Long.MAX_VALUE : next;
    }

    /** {@code tier} と同じ個数が続く範囲の、最初の段。 */
    public long runStart(long tier) {
        Long start = steps.floorKey(tier);
        return start == null ? 0 : start;
    }

    /** {@code from} から {@code to} までで、1 個以上あるいちばん上の段。なければ -1。 */
    public long highest(long from, long to) {
        long tier = to;
        while (tier >= from) {
            if (get(tier) != 0) {
                return tier;
            }
            tier = runStart(tier) - 1;
        }
        return -1;
    }

    /** {@code from} 以上で、1 個以上あるいちばん下の段。なければ -1。 */
    public long lowest(long from) {
        long tier = from;
        while (get(tier) == 0) {
            tier = runEnd(tier);
            if (tier == Long.MAX_VALUE) {
                return -1;
            }
        }
        return tier;
    }

    /** 段 {@code tier} を {@code count} 個足して繰り上げる。{@code last} の段からは繰り上げない。 */
    public void add(long tier, long count, long last) {
        long carry = count;
        long at = tier;
        while (carry > 0 && at < last) {
            if (carry == 1 && get(at) == UNIT - 1) {
                long end = Math.min(last, runEnd(at));
                fill(at, end, 0);
                at = end;
                continue;
            }
            long digit = get(at) + carry % UNIT;
            carry /= UNIT;
            if (digit >= UNIT) {
                digit -= UNIT;
                carry++;
            }
            set(at++, (int) digit);
        }
        if (carry > 0) {
            set(last, Math.toIntExact(get(last) + carry));
        }
    }

    public void add(long tier, long count) {
        add(tier, count, Long.MAX_VALUE - 1);
    }

    /** 段 {@code tier} を {@code count} 個引き、足りなければ上の段を崩す。{@link #countAt} 以下の個数で呼び出すこと。 */
    public void subtract(long tier, long count) {
        if (count > countAt(tier)) {
            throw new IllegalArgumentException("cannot subtract " + count + " of tier " + tier);
        }
        long borrow = count;
        long at = tier;
        while (borrow > 0) {
            if (borrow == 1 && get(at) == 0) {
                long end = runEnd(at);
                fill(at, end, UNIT - 1);
                at = end;
                continue;
            }
            long digit = get(at) - borrow % UNIT;
            borrow /= UNIT;
            if (digit < 0) {
                digit += UNIT;
                borrow++;
            }
            set(at++, (int) digit);
        }
    }

    /** 全部をまとめたときに、段 {@code tier} が何個になるか。long に収まらなければ {@link Long#MAX_VALUE}。 */
    public long countAt(long tier) {
        long top = highest(tier, Long.MAX_VALUE - 1);
        if (top - tier > 2) {
            return Long.MAX_VALUE;
        }
        long count = 0;
        for (long at = top; at >= tier; at--) {
            int digit = get(at);
            if (count > (Long.MAX_VALUE - digit) / UNIT) {
                return Long.MAX_VALUE;
            }
            count = count * UNIT + digit;
        }
        return count;
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putLongArray(NBT_STARTS, List.copyOf(steps.keySet()));
        tag.putIntArray(NBT_VALUES, List.copyOf(steps.values()));
        return tag;
    }

    public void read(CompoundTag tag) {
        clear();
        long[] starts = tag.getLongArray(NBT_STARTS);
        int[] values = tag.getIntArray(NBT_VALUES);
        // 最後の範囲は必ず 0 個。壊れたデータで終わりのない範囲を作らない。
        for (int i = 0; i + 1 < Math.min(starts.length, values.length); i++) {
            if (starts[i] >= 0 && starts[i] < starts[i + 1]) {
                fill(starts[i], starts[i + 1], Math.max(0, values[i]));
            }
        }
    }

    /** 以前の保存形式。総数をそのまま持っていた。 */
    public static TierDigits of(BigInteger total) {
        TierDigits digits = new TierDigits();
        BigInteger rest = total;
        for (long tier = 0; rest.signum() > 0; tier++) {
            BigInteger[] parts = rest.divideAndRemainder(SingularityApi.BIG_UNIT);
            digits.set(tier, parts[1].intValue());
            rest = parts[0];
        }
        return digits;
    }

    /** 元のアイテムに直した合計。10^15 以上は、上の桁だけの「1.23×10^45」の形にする。 */
    public static String format(Collection<TierDigits> amounts) {
        long top = 0;
        for (TierDigits amount : amounts) {
            top = Math.max(top, amount.highest(0, Long.MAX_VALUE - 1));
        }
        // 総数は大きすぎて持てないことがあるので、いちばん上の段の個数と対数から求める。
        double tops = 0;
        for (TierDigits amount : amounts) {
            tops += amount.get(top) + amount.get(top - 1) / (double) UNIT;
        }
        double log = tops == 0 ? 0 : Math.log10(tops) + top * Math.log10(UNIT);
        if (log < 15) {
            return String.format("%,d", amounts.stream().mapToLong(amount -> amount.countAt(0)).sum());
        }
        long exponent = (long) Math.floor(log);
        // 四捨五入で 10.00 にならないように切り捨てる。
        double head = Math.floor(Math.pow(10, log - exponent) * 100 + 1.0E-3) / 100;
        return String.format("%.2f×10^%d", head, exponent);
    }

    /**
     * 画面に出す段。上から順に {@code limit} 個まで。入り切らないときは、最後の 1 つをいちばん下の段にする。
     */
    public List<Integer> shown(int limit) {
        List<Integer> tiers = new ArrayList<>(limit);
        long tier = highest(0, Integer.MAX_VALUE);
        while (tier >= 0 && tiers.size() < limit) {
            tiers.add((int) tier);
            tier = highest(0, tier - 1);
        }
        if (tier >= 0) {
            tiers.set(limit - 1, (int) lowest(0));
        }
        return tiers;
    }
}

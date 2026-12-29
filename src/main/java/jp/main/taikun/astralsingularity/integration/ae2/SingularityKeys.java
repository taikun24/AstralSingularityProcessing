package jp.main.taikun.astralsingularity.integration.ae2;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import jp.main.taikun.astralsingularity.singularity.TierDigits;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 圧縮シンギュラリティと AE2 のキーの変換。0 段は元のアイテムを指す。 */
public final class SingularityKeys {

    public record ItemTier(Item item, int tier) {
    }

    /**
     * 在庫として申告する個数の上限。{@link KeyCounter} の足し算は long を超えると負に折り返すので、
     * あとから同じキーを足すほかのセルのために半分を空けておく。
     */
    private static final long REPORT_LIMIT = Long.MAX_VALUE / 2;

    /** キーを作り置きする段の上限。InsaneAE に渡す組と、端末に並べる段もこの範囲にする。 */
    public static final int LOW_TIERS = 10;

    private static final Map<Item, AEItemKey[]> KEYS = new ConcurrentHashMap<>();
    /** {@link #forms} の結果。段数の設定とタグで変わるので、どちらかが読み直されたら捨てる。 */
    private static final Map<Item, Map<AEKey, BigInteger>> FORMS = new ConcurrentHashMap<>();

    private SingularityKeys() {
    }

    public static AEItemKey of(Item item, int tier) {
        if (tier > LOW_TIERS) {
            return AEItemKey.of(SingularityApi.create(item, tier, 1));
        }
        AEItemKey[] keys = KEYS.computeIfAbsent(item, i -> new AEItemKey[LOW_TIERS + 1]);
        AEItemKey key = keys[tier];
        if (key == null) {
            key = tier == 0 ? AEItemKey.of(item) : AEItemKey.of(SingularityApi.create(item, tier, 1));
            keys[tier] = key;
        }
        return key;
    }

    /** 名前などの余分な NBT が付いたものは、個数だけにすると失われるので {@code null} にする。 */
    @Nullable
    public static ItemTier read(AEKey what) {
        if (!(what instanceof AEItemKey key)) {
            return null;
        }
        ItemTier result = new ItemTier(key.getItem(), 0);
        if (SingularityApi.isSingularity(key.getReadOnlyStack())) {
            SingularityContent content = SingularityApi.read(key.getTag());
            if (content == null) {
                return null;
            }
            result = new ItemTier(content.item(), content.tier());
        }
        return key.equals(of(result.item(), result.tier())) ? result : null;
    }

    /**
     * {@code what} と同じ中身を表すキーの一覧と、1 個が元のアイテムの何個分か。圧縮できないものは {@code null}。
     * InsaneAE の超次元 ME セルに渡す。1 個分の個数を整数で渡すので、{@link #LOW_TIERS} より上の段は組に入れない。
     */
    @Nullable
    public static Map<AEKey, BigInteger> forms(AEKey what) {
        ItemTier read = read(what);
        if (read == null || read.tier() > LOW_TIERS) {
            return null;
        }
        Map<AEKey, BigInteger> forms = FORMS.computeIfAbsent(read.item(), SingularityKeys::createForms);
        return forms.containsKey(what) ? forms : null;
    }

    private static Map<AEKey, BigInteger> createForms(Item item) {
        if (!SingularityApi.canCompress(item)) {
            return Map.of();
        }
        Map<AEKey, BigInteger> forms = new LinkedHashMap<>();
        for (int tier = 0; tier <= Math.min(LOW_TIERS, SingularityApi.maxTier()); tier++) {
            forms.put(of(item, tier), SingularityApi.unitsOf(tier));
        }
        return Collections.unmodifiableMap(forms);
    }

    static void clearForms() {
        FORMS.clear();
    }

    /** 段 {@code from} から {@code to} までの在庫として申告する。 */
    public static void report(KeyCounter out, Item item, TierDigits amount, int from, int to) {
        for (int tier = from; tier <= to; tier++) {
            long count = amount.countAt(tier);
            if (count == 0) {
                return;
            }
            report(out, of(item, tier), count);
        }
    }

    public static void report(KeyCounter out, AEKey key, long count) {
        long added = Math.min(count, REPORT_LIMIT - Math.max(out.get(key), 0));
        if (added > 0) {
            out.add(key, added);
        }
    }
}

package jp.main.taikun.astralsingularity.gametest;

import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.item.SingularityItem;
import jp.main.taikun.astralsingularity.registry.ASPBlocks;
import jp.main.taikun.astralsingularity.singularity.SingularityStorage;
import jp.main.taikun.astralsingularity.singularity.TierDigits;
import jp.main.taikun.astralsingularity.tile.TileSingularityCompressor;
import jp.main.taikun.astralsingularity.tile.TileSingularityExpander;
import jp.main.taikun.astralsingularity.tile.TileSingularityMachine;
import mekanism.api.RelativeSide;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.ISideConfiguration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

import java.math.BigInteger;
import java.util.List;
import java.util.Random;

import static jp.main.taikun.astralsingularity.gametest.MachineRig.singularity;
import static jp.main.taikun.astralsingularity.gametest.MachineRig.toItems;
import static jp.main.taikun.astralsingularity.gametest.MachineRig.total;

@GameTestHolder(AstralSingularity.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompressorTests {

    private static final String EMPTY = "empty";
    private static final int UNIT = SingularityApi.UNIT;
    private static final BlockPos NEXT = MachineRig.POS.east();

    private static TileSingularityMachine tile(MachineRig rig) {
        return (TileSingularityMachine) rig.tile;
    }

    private static MachineRig compressor(GameTestHelper helper, int target) {
        MachineRig rig = new MachineRig(helper, ASPBlocks.SINGULARITY_COMPRESSOR.getBlock());
        setTarget(rig, target);
        return rig;
    }

    private static MachineRig expander(GameTestHelper helper, BlockPos pos, int target) {
        MachineRig rig = new MachineRig(helper, ASPBlocks.SINGULARITY_EXPANDER.getBlock(), pos);
        setTarget(rig, target);
        return rig;
    }

    private static void setTarget(MachineRig rig, int target) {
        tile(rig).handleSetting(TileSingularityMachine.SETTING_TARGET, target);
        rig.helper.assertTrue(tile(rig).getTargetTier() == target, "target was not set to " + target);
    }

    private static void allSides(MachineRig rig, DataType type) {
        TileComponentConfig component = ((ISideConfiguration) rig.tile).getConfig();
        for (RelativeSide side : RelativeSide.values()) {
            component.getConfig(TransmissionType.ITEM).setDataType(type, side);
            component.sideChanged(TransmissionType.ITEM, side);
        }
    }

    private static IItemHandler handler(MachineRig rig) {
        return rig.tile.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve().orElseThrow();
    }

    private static IInventorySlot input(MachineRig rig) {
        return rig.tile.getInventorySlots(null).get(0);
    }

    private static IInventorySlot output(MachineRig rig) {
        return rig.tile.getInventorySlots(null).get(1);
    }

    /** 中身と出力スロットを合わせた、元のアイテムの個数。 */
    private static BigInteger held(MachineRig rig) {
        return total(tile(rig).getStorage()::count).add(items(output(rig).getStack())).add(items(input(rig).getStack()));
    }

    private static BigInteger items(ItemStack stack) {
        var content = SingularityApi.read(stack);
        return toItems(content == null ? 0 : content.tier(), stack.getCount());
    }

    private static void assertAmount(GameTestHelper helper, BigInteger actual, BigInteger expected, String what) {
        helper.assertTrue(actual.equals(expected), what + ": expected " + expected + " but was " + actual);
    }

    @GameTest(template = EMPTY)
    public static void storageCountsLikeBigInteger(GameTestHelper helper) {
        Random random = new Random(20261229);
        for (int round = 0; round < 2000; round++) {
            SingularityStorage storage = new SingularityStorage();
            BigInteger expected = BigInteger.ZERO;
            for (int step = 0; step < 30; step++) {
                int target = 1 + random.nextInt(4);
                storage.carryUpTo(target);
                assertAmount(helper, total(storage::count), expected, "after carry");
                int tier = random.nextInt(target + 1);
                long count = switch (random.nextInt(4)) {
                    case 0 -> 1 + random.nextInt(100);
                    case 1 -> UNIT - random.nextInt(3);
                    case 2 -> Long.MAX_VALUE;
                    default -> random.nextLong(1, 1L << (1 + random.nextInt(62)));
                };
                long simulated = storage.insert(Items.IRON_INGOT, tier, count, target, true);
                assertAmount(helper, total(storage::count), expected, "after simulate");
                long accepted = storage.insert(Items.IRON_INGOT, tier, count, target, false);
                helper.assertTrue(simulated == accepted && accepted <= count, "simulate differs");
                expected = expected.add(toItems(tier, accepted));
                assertAmount(helper, total(storage::count), expected, "after insert");
                int from = storage.highest(random.nextInt(3), SingularityApi.TIER_LIMIT);
                if (from >= 0 && random.nextBoolean()) {
                    int removed = 1 + random.nextInt(storage.count(from));
                    storage.remove(from, removed);
                    expected = expected.subtract(toItems(from, removed));
                }
                storage.breakDownTo(random.nextInt(4));
                assertAmount(helper, total(storage::count), expected, "after break down");
                for (int t = 0; t <= 8; t++) {
                    helper.assertTrue(storage.count(t) >= 0, "negative count of tier " + t);
                }
                helper.assertTrue(storage.isEmpty() == (expected.signum() == 0), "isEmpty is wrong");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void tierDigitsCountLikeBigInteger(GameTestHelper helper) {
        Random random = new Random(20261230);
        for (int round = 0; round < 1000; round++) {
            TierDigits digits = new TierDigits();
            BigInteger expected = BigInteger.ZERO;
            for (int step = 0; step < 40; step++) {
                int tier = random.nextInt(6);
                long count = random.nextInt(4) == 0 ? UNIT - random.nextInt(3) : random.nextLong(1, 1L << (1 + random.nextInt(62)));
                long held = digits.countAt(tier);
                BigInteger exact = expected.divide(SingularityApi.unitsOf(tier));
                helper.assertTrue(held == (exact.bitLength() > 63 ? Long.MAX_VALUE : exact.longValue()), "count of tier " + tier + ": " + held);
                if (held > 0 && random.nextBoolean()) {
                    long taken = random.nextInt(4) == 0 ? held : Math.min(held, count);
                    digits.subtract(tier, taken);
                    expected = expected.subtract(toItems(tier, taken));
                } else {
                    digits.add(tier, count);
                    expected = expected.add(toItems(tier, count));
                }
                assertAmount(helper, total(digits::get), expected, "after step " + step);
                helper.assertTrue(digits.isZero() == (expected.signum() == 0), "isZero is wrong");
                TierDigits loaded = new TierDigits();
                loaded.read(digits.write());
                assertAmount(helper, total(loaded::get), expected, "after loading");
                assertAmount(helper, total(TierDigits.of(expected)::get), expected, "from BigInteger");
            }
        }
        helper.succeed();
    }

    /** いちばん上の段を 1 個崩して元のアイテムを取り出し、戻すと 1 個に戻る。 */
    @GameTest(template = EMPTY)
    public static void highestTierBreaksDownAndComesBack(GameTestHelper helper) {
        int max = SingularityApi.TIER_LIMIT;
        SingularityStorage storage = new SingularityStorage();
        storage.load(Items.RAW_IRON, max);
        storage.breakDownTo(0);
        helper.assertTrue(storage.count(0) == UNIT && storage.count(1) == UNIT - 1 && storage.count(max - 1) == UNIT - 1
                && storage.count(max) == 0, "wrong digits");
        helper.assertTrue(storage.shown(4).equals(List.of(max - 1, max - 2, max - 3, 0)), "shown " + storage.shown(4));
        storage.remove(0, UNIT);
        SingularityStorage loaded = new SingularityStorage();
        loaded.read(storage.write());
        helper.assertTrue(loaded.insert(Items.RAW_IRON, 0, Long.MAX_VALUE, max, true) == Long.MAX_VALUE, "no room");
        helper.assertTrue(loaded.insert(Items.RAW_IRON, 0, UNIT, max, false) == UNIT, "not accepted");
        helper.assertTrue(loaded.count(max) == 1 && loaded.shown(4).equals(List.of(max)), "came back as " + loaded.write());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void machinesReachTheHighestTier(GameTestHelper helper) {
        int max = SingularityApi.maxTier();
        helper.assertTrue(max == Integer.MAX_VALUE, "default limit is " + max);
        MachineRig to = compressor(helper, max);
        allSides(to, DataType.INPUT);
        handler(to).insertItem(0, singularity(Items.RAW_IRON, max - 1, UNIT), false);
        to.tick();
        to.assertStack(output(to).getStack(), singularity(Items.RAW_IRON, max, 1), "compressed");
        helper.destroyBlock(MachineRig.POS);

        MachineRig from = expander(helper, MachineRig.POS, 0);
        allSides(from, DataType.OUTPUT);
        input(from).setStack(singularity(Items.RAW_IRON, max, 1));
        from.tick();
        from.assertStack(output(from).getStack(), new ItemStack(Items.RAW_IRON, 64), "expanded to items");
        // 目標を上げると、残りの約 21 億段が全部出せる段になる。それでも一覧はすぐに終わる。
        setTarget(from, max - 1);
        int[] visited = {0};
        tile(from).forEachOutput((item, tier, count) -> visited[0]++);
        helper.assertTrue(visited[0] > 0 && visited[0] < 100, "visited " + visited[0]);
        from.tick();
        helper.succeed();
    }

    /** 段が 8 までだったころのデータを読む。 */
    @GameTest(template = EMPTY)
    public static void oldStorageIsLoaded(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:raw_iron");
        tag.putIntArray("digits", new int[]{5, 0, 7, 0, 0, 0, 0, 0, 1});
        SingularityStorage storage = new SingularityStorage();
        storage.read(tag);
        helper.assertTrue(storage.item() == Items.RAW_IRON && storage.shown(4).equals(List.of(8, 2, 0))
                && storage.count(0) == 5 && storage.count(2) == 7 && storage.count(8) == 1, "loaded " + storage.write());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void totalsAreFormatted(GameTestHelper helper) {
        TierDigits items = new TierDigits();
        assertText(helper, TierDigits.format(List.of()), "0");
        items.add(0, 10_000_000_000L);
        assertText(helper, TierDigits.format(List.of(items)), "10,000,000,000");
        TierDigits tier3 = new TierDigits();
        tier3.add(3, 2);
        assertText(helper, TierDigits.format(List.of(items, tier3)), "1.98×10^28");
        TierDigits highest = new TierDigits();
        highest.add(Integer.MAX_VALUE, 1);
        // 2147483647 * log10(2147483647) = 約 20040166780
        String text = TierDigits.format(List.of(items, highest));
        java.math.BigDecimal log = new java.math.BigDecimal(Math.log10(UNIT)).multiply(java.math.BigDecimal.valueOf(UNIT));
        helper.assertTrue(text.endsWith("×10^" + log.toBigInteger()), "highest tier: " + text);
        helper.succeed();
    }

    private static void assertText(GameTestHelper helper, String actual, String expected) {
        helper.assertTrue(actual.equals(expected), "expected " + expected + " but was " + actual);
    }

    @GameTest(template = EMPTY)
    public static void tierNamesSwitchToDigits(GameTestHelper helper) {
        for (var entry : java.util.Map.of(1, "I", 9, "IX", 10, "X", 11, "11", Integer.MAX_VALUE, "2147483647").entrySet()) {
            helper.assertTrue(SingularityItem.tierName(entry.getKey()).equals(entry.getValue()), "tier " + entry.getKey());
        }
        helper.succeed();
    }

    /** 端数付きで入れて、できたシンギュラリティと残りを合わせると元の個数になる。 */
    @GameTest(template = EMPTY)
    public static void compressorMakesFirstTier(GameTestHelper helper) {
        MachineRig rig = compressor(helper, 1);
        allSides(rig, DataType.INPUT_OUTPUT);
        IItemHandler handler = handler(rig);
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.RAW_IRON, UNIT), false).isEmpty(), "first");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.RAW_IRON, 64), false).isEmpty(), "second");
        rig.tick();
        rig.assertStack(output(rig).getStack(), singularity(Items.RAW_IRON, 1, 1), "output");
        helper.assertTrue(tile(rig).getStorage().count(0) == 64, "remainder: " + tile(rig).getStorage().count(0));
        ItemStack other = new ItemStack(Items.RAW_GOLD, 5);
        rig.assertStack(handler.insertItem(0, other, false), other, "another item");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void compressorMakesSecondTierFromFirst(GameTestHelper helper) {
        MachineRig rig = compressor(helper, 2);
        allSides(rig, DataType.INPUT);
        IItemHandler handler = handler(rig);
        handler.insertItem(0, singularity(Items.RAW_IRON, 1, UNIT - 1), false);
        rig.tick();
        helper.assertTrue(output(rig).isEmpty(), "too early");
        handler.insertItem(0, new ItemStack(Items.RAW_IRON, UNIT), false);
        rig.tick();
        rig.assertStack(output(rig).getStack(), singularity(Items.RAW_IRON, 2, 1), "output");
        helper.assertTrue(tile(rig).getStorage().isEmpty(), "remainder");
        ItemStack same = singularity(Items.RAW_IRON, 2, 1);
        rig.assertStack(handler.insertItem(0, same, false), same, "target tier must be refused");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void compressorTakesFromInputSlot(GameTestHelper helper) {
        MachineRig rig = compressor(helper, 1);
        input(rig).setStack(new ItemStack(Items.RAW_IRON, 64));
        rig.tick();
        helper.assertTrue(input(rig).isEmpty() && tile(rig).getStorage().count(0) == 64, "not taken in");
        helper.succeed();
    }

    /** 展開機から取り出し続けると、ちょうど 1 個分で終わる。 */
    @GameTest(template = EMPTY)
    public static void expanderReturnsEverything(GameTestHelper helper) {
        for (int tier = 1; tier <= 2; tier++) {
            MachineRig rig = expander(helper, MachineRig.POS, tier - 1);
            allSides(rig, DataType.OUTPUT);
            input(rig).setStack(singularity(Items.RAW_IRON, tier, 2));
            rig.tick();
            helper.assertTrue(input(rig).getCount() == 1, "takes one at a time");
            assertAmount(helper, held(rig), toItems(tier, 2), "held");
            int taken = 0;
            for (int i = 0; i < 1000; i++) {
                ItemStack out = handler(rig).extractItem(0, 64, false);
                helper.assertTrue(out.getCount() == 64, "extraction " + i + " gave " + out);
                taken += out.getCount();
            }
            assertAmount(helper, held(rig).add(toItems(tier - 1, taken)),
                    toItems(tier, 2), "after extraction");
            // 残りを少しだけにして、次の 1 個へ移るところを見る。
            SingularityStorage storage = tile(rig).getStorage();
            storage.remove(tier - 1, storage.count(tier - 1) - 10);
            handler(rig).extractItem(0, 64, false);
            handler(rig).extractItem(0, 64, false);
            helper.assertTrue(storage.isEmpty() && output(rig).isEmpty(), "leftover");
            rig.tick();
            helper.assertTrue(input(rig).isEmpty(), "second one was not taken");
            assertAmount(helper, held(rig), SingularityApi.unitsOf(tier), "second one");
            helper.destroyBlock(MachineRig.POS);
        }
        helper.succeed();
    }

    /** 展開機の隣に圧縮機を置くと、同じ個数のまま元のシンギュラリティに戻る。 */
    @GameTest(template = EMPTY)
    public static void expandThenCompressIsLossless(GameTestHelper helper) {
        for (int tier = 1; tier <= 2; tier++) {
            MachineRig from = expander(helper, MachineRig.POS, 0);
            allSides(from, DataType.OUTPUT);
            MachineRig to = new MachineRig(helper, ASPBlocks.SINGULARITY_COMPRESSOR.getBlock(), NEXT);
            setTarget(to, tier);
            allSides(to, DataType.INPUT);
            input(from).setStack(singularity(Items.RAW_IRON, tier, 1));
            BigInteger all = SingularityApi.unitsOf(tier);
            for (int i = 0; i < 5; i++) {
                from.tick();
                to.tick();
                assertAmount(helper, held(from).add(held(to)), all, "tick " + i);
            }
            if (tier == 1) {
                to.assertStack(output(to).getStack(), singularity(Items.RAW_IRON, 1, 1), "round trip");
                helper.assertTrue(held(from).signum() == 0, "expander is not empty");
            }
            helper.destroyBlock(MachineRig.POS);
            helper.destroyBlock(NEXT);
        }
        helper.succeed();
    }

    /** 1 スタックを超えてたまった隣の機械の搬出スロットを、1 tick で空にする。 */
    @GameTest(template = EMPTY)
    public static void compressorPullsWholeNeighborOutput(GameTestHelper helper) {
        MachineRig rig = compressor(helper, 1);
        allSides(rig, DataType.INPUT);
        MachineRig crusher = new MachineRig(helper, MekanismBlocks.CRUSHER.getBlock(), NEXT);
        Item dust = MachineTests.ironDust();
        ItemStack big = new ItemStack(dust, 1_000_000_000);
        crusher.output().setStack(big);
        crusher.input().setStack(new ItemStack(Items.IRON_INGOT, 10));

        allSides(crusher, DataType.INPUT);
        rig.tick();
        helper.assertTrue(crusher.output().getCount() == 1_000_000_000, "pulled through an input face");
        allSides(crusher, DataType.INPUT_OUTPUT);
        rig.tick();
        helper.assertTrue(crusher.output().isEmpty(), "left " + crusher.output().getCount());
        helper.assertTrue(tile(rig).getStorage().count(0) == 1_000_000_000, "stored " + tile(rig).getStorage().count(0));
        helper.assertTrue(crusher.input().getCount() == 10, "input was pulled");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void changingTargetKeepsContents(GameTestHelper helper) {
        MachineRig rig = compressor(helper, 3);
        allSides(rig, DataType.INPUT);
        IItemHandler handler = handler(rig);
        handler.insertItem(0, singularity(Items.RAW_IRON, 2, 3), false);
        handler.insertItem(0, singularity(Items.RAW_IRON, 1, 70), false);
        handler.insertItem(0, new ItemStack(Items.RAW_IRON, 5), false);
        BigInteger all = held(rig);
        rig.tick();
        helper.assertTrue(output(rig).isEmpty(), "nothing reaches tier 3");
        setTarget(rig, 1);
        rig.tick();
        rig.assertStack(output(rig).getStack(), singularity(Items.RAW_IRON, 2, 3), "higher tier comes out first");
        assertAmount(helper, held(rig), all, "after lowering");
        output(rig).setEmpty();
        rig.tick();
        rig.assertStack(output(rig).getStack(), singularity(Items.RAW_IRON, 1, 64), "then the target");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void dumpingReleasesTheRemainder(GameTestHelper helper) {
        MachineRig rig = compressor(helper, 1);
        allSides(rig, DataType.INPUT_OUTPUT);
        IItemHandler handler = handler(rig);
        handler.insertItem(0, new ItemStack(Items.RAW_IRON, 100), false);
        rig.tick();
        helper.assertTrue(output(rig).isEmpty(), "came out before dumping");
        TileSingularityCompressor compressor = (TileSingularityCompressor) rig.tile;
        compressor.handleSetting(TileSingularityMachine.SETTING_DUMP, 1);
        ItemStack more = new ItemStack(Items.RAW_IRON, 1);
        rig.assertStack(handler.insertItem(0, more, false), more, "accepts while dumping");
        rig.tick();
        rig.assertStack(handler.extractItem(1, 64, false), new ItemStack(Items.RAW_IRON, 64), "first");
        rig.assertStack(handler.extractItem(1, 64, false), new ItemStack(Items.RAW_IRON, 36), "second");
        rig.tick();
        helper.assertTrue(!compressor.isDumping(), "still dumping");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.RAW_GOLD, 1), false).isEmpty(), "another item after emptying");
        helper.succeed();
    }

    /** 出力が詰まっても、入り切らない分は受け取らずに相手へ返す。 */
    @GameTest(template = EMPTY)
    public static void fullCompressorRefusesInput(GameTestHelper helper) {
        MachineRig rig = compressor(helper, 1);
        allSides(rig, DataType.INPUT);
        SingularityStorage storage = tile(rig).getStorage();
        storage.insert(Items.RAW_IRON, 1, UNIT, 1, false);
        storage.insert(Items.RAW_IRON, 0, UNIT - 11, 1, false);
        ItemStack rest = handler(rig).insertItem(0, new ItemStack(Items.RAW_IRON, 64), false);
        rig.assertStack(rest, new ItemStack(Items.RAW_IRON, 54), "rest");
        assertAmount(helper, total(storage::count), toItems(1, UNIT).add(BigInteger.valueOf(UNIT - 1)), "total");
        helper.succeed();
    }

    /** 壊して置き直しても、中身・目標・スロットの中が変わらない。 */
    @GameTest(template = EMPTY)
    public static void contentsSurviveBreaking(GameTestHelper helper) {
        MachineRig rig = compressor(helper, 2);
        allSides(rig, DataType.INPUT);
        handler(rig).insertItem(0, new ItemStack(Items.RAW_IRON, 1_234_567_890), false);
        handler(rig).insertItem(0, singularity(Items.RAW_IRON, 1, 77), false);
        output(rig).setStack(singularity(Items.RAW_IRON, 2, 5));
        BigInteger all = held(rig);
        BlockPos pos = rig.tile.getBlockPos();
        List<ItemStack> drops = Block.getDrops(rig.tile.getBlockState(), helper.getLevel(), pos, rig.tile);
        helper.assertTrue(drops.size() == 1, "drops: " + drops);
        ItemStack dropped = ItemStack.of(drops.get(0).save(new CompoundTag()));
        helper.destroyBlock(MachineRig.POS);

        MachineRig placed = new MachineRig(helper, ASPBlocks.SINGULARITY_COMPRESSOR.getBlock());
        placed.tile.getBlockState().getBlock().setPlacedBy(helper.getLevel(), pos, placed.tile.getBlockState(), null, dropped);
        assertAmount(helper, held(placed), all, "after placing");
        helper.assertTrue(tile(placed).getTargetTier() == 2, "target");
        placed.assertStack(output(placed).getStack(), singularity(Items.RAW_IRON, 2, 5), "output slot");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void contentsSurviveReload(GameTestHelper helper) {
        MachineRig rig = expander(helper, MachineRig.POS, 1);
        input(rig).setStack(singularity(Items.RAW_IRON, 3, 2));
        rig.tick();
        BigInteger all = held(rig);
        CompoundTag saved = rig.tile.saveWithFullMetadata();
        TileSingularityExpander loaded = new TileSingularityExpander(rig.tile.getBlockPos(), rig.tile.getBlockState());
        loaded.load(saved);
        helper.assertTrue(loaded.getTargetTier() == 1, "target");
        BigInteger after = total(loaded.getStorage()::count)
                .add(items(loaded.getInventorySlots(null).get(0).getStack()))
                .add(items(loaded.getInventorySlots(null).get(1).getStack()));
        assertAmount(helper, after, all, "after reload");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void unsupportedItemsAreRefused(GameTestHelper helper) {
        MachineRig rig = compressor(helper, 1);
        allSides(rig, DataType.INPUT);
        ItemStack named = new ItemStack(Items.RAW_IRON, 3);
        named.setHoverName(Component.literal("x"));
        for (ItemStack stack : List.of(named, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.WATER_BUCKET))) {
            rig.assertStack(handler(rig).insertItem(0, stack, false), stack, "refused");
        }
        helper.succeed();
    }
}

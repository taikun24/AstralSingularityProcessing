package jp.main.taikun.astralsingularity.gametest;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.CraftingSubmitErrorCode;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSubmitResult;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.storage.cells.StorageCell;
import appeng.api.util.AEColor;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import com.google.common.util.concurrent.Futures;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.integration.ae2.Ae2Compat;
import jp.main.taikun.astralsingularity.integration.ae2.SingularityCellInventory;
import jp.main.taikun.astralsingularity.integration.ae2.SingularityKeys;
import jp.main.taikun.astralsingularity.registry.ASPBlocks;
import jp.main.taikun.astralsingularity.singularity.TierDigits;
import jp.main.taikun.astralsingularity.tile.TileSingularityMachine;
import mekanism.api.RelativeSide;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.DataType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.math.BigInteger;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

import static jp.main.taikun.astralsingularity.gametest.MachineRig.singularity;
import static jp.main.taikun.astralsingularity.gametest.MachineRig.toItems;

/** AE2 があるときだけ {@link Ae2TestRegistration} が登録する。 */
@PrefixGameTestTemplate(false)
public class Ae2Tests {

    private static final String NAMESPACE = "astral_singularity";
    private static final String EMPTY = "empty";
    private static final long UNIT = SingularityApi.UNIT;
    private static final IActionSource SOURCE = IActionSource.empty();
    private static final AEItemKey IRON = AEItemKey.of(Items.RAW_IRON);

    private static final BlockPos ENERGY = new BlockPos(0, 1, 1);
    private static final BlockPos DRIVE = new BlockPos(1, 1, 1);
    private static final BlockPos INTERFACE = new BlockPos(2, 1, 1);
    private static final BlockPos MACHINE = new BlockPos(3, 1, 1);

    private static AEItemKey iron(int tier) {
        return SingularityKeys.of(Items.RAW_IRON, tier);
    }

    private static ItemStack newCell() {
        return new ItemStack(Ae2Compat.SINGULARITY_CELL.get());
    }

    private static StorageCell open(ItemStack stack) {
        return StorageCells.getCellInventory(stack, null);
    }

    private static void assertCount(GameTestHelper helper, long actual, long expected, String what) {
        helper.assertTrue(actual == expected, what + ": expected " + expected + " but was " + actual);
    }

    private static BigInteger total(StorageCell cell) {
        return MachineRig.total(((SingularityCellInventory) cell).contents().getOrDefault(Items.RAW_IRON, new TierDigits())::get);
    }

    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void cellShowsItemsAndSingularities(GameTestHelper helper) {
        ItemStack stack = newCell();
        StorageCell cell = open(stack);
        assertCount(helper, cell.insert(IRON, 10_000_000_000L, Actionable.SIMULATE, SOURCE), 10_000_000_000L, "simulated");
        assertCount(helper, cell.getAvailableStacks().size(), 0, "after simulation");
        cell.insert(IRON, 10_000_000_000L, Actionable.MODULATE, SOURCE);
        KeyCounter shown = cell.getAvailableStacks();
        assertCount(helper, shown.get(IRON), 10_000_000_000L, "items");
        assertCount(helper, shown.get(iron(1)), 4, "tier 1");
        assertCount(helper, shown.get(iron(2)), 0, "tier 2");

        assertCount(helper, cell.extract(iron(1), 10, Actionable.MODULATE, SOURCE), 4, "extracted");
        assertCount(helper, cell.getAvailableStacks().get(IRON), 10_000_000_000L - 4 * UNIT, "left");
        cell.insert(iron(2), 1, Actionable.MODULATE, SOURCE);
        shown = open(stack).getAvailableStacks();
        assertCount(helper, shown.get(iron(2)), 1, "tier 2 after insert, reopened");
        assertCount(helper, shown.get(IRON), UNIT * UNIT + 10_000_000_000L - 4 * UNIT, "items after insert, reopened");
        helper.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void cellHoldsMoreThanLong(GameTestHelper helper) {
        StorageCell cell = open(newCell());
        StorageCell other = open(newCell());
        for (StorageCell each : new StorageCell[]{cell, other}) {
            each.insert(iron(3), 5, Actionable.MODULATE, SOURCE);
            each.insert(IRON, Long.MAX_VALUE, Actionable.MODULATE, SOURCE);
        }
        BigInteger expected = toItems(3, 5).add(BigInteger.valueOf(Long.MAX_VALUE));
        helper.assertTrue(total(cell).equals(expected), "total " + total(cell));
        KeyCounter both = new KeyCounter();
        cell.getAvailableStacks(both);
        other.getAvailableStacks(both);
        both.add(IRON, 1_000_000);
        helper.assertTrue(both.get(IRON) > 0, "overflowed: " + both.get(IRON));
        assertCount(helper, both.get(iron(3)), 10, "tier 3 of both");
        assertCount(helper, cell.extract(IRON, Long.MAX_VALUE, Actionable.MODULATE, SOURCE), Long.MAX_VALUE, "extracted");
        helper.assertTrue(total(cell).equals(toItems(3, 5)), "left " + total(cell));
        helper.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void cellRefusesUnsupportedItems(GameTestHelper helper) {
        ItemStack stack = newCell();
        StorageCell cell = open(stack);
        ItemStack named = new ItemStack(Items.RAW_IRON).setHoverName(Component.literal("x"));
        ItemStack namedSingularity = singularity(Items.RAW_IRON, 1, 1).setHoverName(Component.literal("x"));
        for (ItemStack refused : new ItemStack[]{named, namedSingularity, new ItemStack(Items.IRON_PICKAXE), newCell(),
                new ItemStack(Items.WATER_BUCKET)}) {
            assertCount(helper, cell.insert(AEItemKey.of(refused), 1, Actionable.MODULATE, SOURCE), 0, refused.toString());
        }
        int types = 0;
        for (Item item : ForgeRegistries.ITEMS) {
            if (SingularityApi.canCompress(item)) {
                long inserted = cell.insert(AEItemKey.of(item), 1, Actionable.MODULATE, SOURCE);
                assertCount(helper, inserted, types < SingularityCellInventory.MAX_TYPES ? 1 : 0, "type " + types);
                if (++types > SingularityCellInventory.MAX_TYPES + 5) {
                    break;
                }
            }
        }
        assertCount(helper, ((SingularityCellInventory) open(stack)).types(), SingularityCellInventory.MAX_TYPES, "types after reopening");
        helper.succeed();
    }

    /** 元の Mod が抜けた分は見えないだけで、消えない。 */
    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void cellKeepsUnknownContents(GameTestHelper helper) {
        ItemStack stack = newCell();
        open(stack).insert(IRON, 7, Actionable.MODULATE, SOURCE);
        CompoundTag entry = stack.getOrCreateTag().getList("contents", Tag.TAG_COMPOUND).getCompound(0);
        entry.putString("id", "removed_mod:thing");
        StorageCell cell = open(stack);
        assertCount(helper, cell.getAvailableStacks().size(), 0, "visible");
        helper.assertTrue(!cell.canFitInsideCell(), "looks empty");
        cell.insert(iron(1), 1, Actionable.MODULATE, SOURCE);
        cell.extract(iron(1), 1, Actionable.MODULATE, SOURCE);
        entry = stack.getOrCreateTag().getList("contents", Tag.TAG_COMPOUND).getCompound(0);
        helper.assertTrue(entry.getString("id").equals("removed_mod:thing"), "lost: " + stack.getTag());
        entry.putString("id", "minecraft:raw_iron");
        assertCount(helper, open(stack).getAvailableStacks().get(IRON), 7, "restored");
        helper.succeed();
    }

    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void cellHidesTiersAboveSetting(GameTestHelper helper) {
        ItemStack stack = newCell();
        open(stack).insert(iron(2), 1, Actionable.MODULATE, SOURCE);
        stack.getOrCreateTag().putInt("shownTier", 1);
        StorageCell cell = open(stack);
        KeyCounter shown = cell.getAvailableStacks();
        assertCount(helper, shown.get(iron(1)), UNIT, "tier 1");
        assertCount(helper, shown.get(iron(2)), 0, "tier 2");
        assertCount(helper, cell.extract(iron(2), 1, Actionable.SIMULATE, SOURCE), 0, "hidden tier");
        assertCount(helper, cell.insert(iron(2), 1, Actionable.SIMULATE, SOURCE), 1, "insert of a hidden tier");
        helper.succeed();
    }

    /** いちばん上の段を入れ、元のアイテムを 1 個だけ取り出して戻す。 */
    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void cellHoldsTheHighestTier(GameTestHelper helper) {
        int max = Integer.MAX_VALUE;
        ItemStack stack = newCell();
        assertCount(helper, open(stack).insert(iron(max), 2, Actionable.MODULATE, SOURCE), 2, "inserted");
        KeyCounter shown = open(stack).getAvailableStacks();
        assertCount(helper, shown.get(iron(max)), 2, "highest tier");
        assertCount(helper, shown.size(), 5, "kinds shown");
        assertCount(helper, open(stack).extract(IRON, 1, Actionable.MODULATE, SOURCE), 1, "one item");
        assertCount(helper, open(stack).getAvailableStacks().get(iron(max)), 1, "after taking one item");
        assertCount(helper, open(stack).extract(iron(max), 5, Actionable.SIMULATE, SOURCE), 1, "extractable");
        open(stack).insert(IRON, 1, Actionable.MODULATE, SOURCE);
        assertCount(helper, open(stack).extract(iron(max), 5, Actionable.MODULATE, SOURCE), 2, "after returning it");
        helper.assertTrue(open(stack).canFitInsideCell(), "not empty");
        helper.succeed();
    }

    /** 総数を整数で持っていたころのセルを読む。 */
    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void oldCellIsLoaded(GameTestHelper helper) {
        BigInteger amount = toItems(3, 5).add(BigInteger.valueOf(Long.MAX_VALUE));
        CompoundTag entry = new CompoundTag();
        entry.putString("id", "minecraft:raw_iron");
        entry.putByteArray("amount", amount.toByteArray());
        ListTag list = new ListTag();
        list.add(entry);
        ItemStack stack = newCell();
        stack.getOrCreateTag().put("contents", list);
        helper.assertTrue(total(open(stack)).equals(amount), "total " + total(open(stack)));
        open(stack).insert(IRON, 1, Actionable.MODULATE, SOURCE);
        helper.assertTrue(total(open(stack)).equals(amount.add(BigInteger.ONE)), "after saving " + total(open(stack)));
        helper.succeed();
    }

    /** セルワークベンチの設定。圧縮シンギュラリティで設定しても、中身のアイテムで見る。 */
    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void cellFollowsWorkbenchFilter(GameTestHelper helper) {
        AEItemKey gold = AEItemKey.of(Items.RAW_GOLD);
        ItemStack stack = newCell();
        ICellWorkbenchItem item = (ICellWorkbenchItem) stack.getItem();
        helper.assertTrue(StorageCells.isCellHandled(stack), "not a cell");
        open(stack).insert(gold, 5, Actionable.MODULATE, SOURCE);
        item.getConfigInventory(stack).setStack(0, new GenericStack(iron(2), 1));
        item.getConfigInventory(stack).setStack(1, new GenericStack(AEItemKey.of(Items.IRON_PICKAXE), 1));
        assertCount(helper, item.getConfigInventory(stack).keySet().size(), 1, "filter entries");
        assertCount(helper, open(stack).insert(IRON, 3, Actionable.MODULATE, SOURCE), 3, "listed item");
        assertCount(helper, open(stack).insert(iron(1), 3, Actionable.MODULATE, SOURCE), 3, "listed singularity");
        assertCount(helper, open(stack).insert(gold, 3, Actionable.MODULATE, SOURCE), 0, "unlisted item");
        assertCount(helper, open(stack).extract(gold, 5, Actionable.MODULATE, SOURCE), 5, "unlisted item already inside");
        helper.assertTrue(item.getUpgrades(stack).addItems(AEItems.INVERTER_CARD.stack()).isEmpty(), "inverter card was refused");
        assertCount(helper, open(stack).insert(IRON, 3, Actionable.MODULATE, SOURCE), 0, "listed item, inverted");
        assertCount(helper, open(stack).insert(gold, 3, Actionable.MODULATE, SOURCE), 3, "unlisted item, inverted");
        helper.succeed();
    }

    /** 超次元 ME セルに渡す組。圧縮できないものと、余分な NBT の付いたものは組にしない。 */
    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void keyFormsCoverAllTiers(GameTestHelper helper) {
        var forms = SingularityKeys.forms(iron(2));
        helper.assertTrue(forms != null && forms.equals(SingularityKeys.forms(IRON)), "not the same group");
        assertCount(helper, forms.size(), SingularityKeys.LOW_TIERS + 1, "forms");
        for (int tier = 0; tier <= SingularityKeys.LOW_TIERS; tier++) {
            helper.assertTrue(SingularityApi.unitsOf(tier).equals(forms.get(iron(tier))), "unit of tier " + tier);
        }
        helper.assertTrue(SingularityKeys.forms(AEItemKey.of(Items.IRON_PICKAXE)) == null, "tool");
        helper.assertTrue(SingularityKeys.forms(AEItemKey.of(new ItemStack(Items.RAW_IRON).setHoverName(Component.literal("x")))) == null, "named");
        helper.succeed();
    }

    /** 電源とドライブを置く。セルはシンギュラリティセルが 1 枚。 */
    private static void network(GameTestHelper helper) {
        helper.setBlock(ENERGY, AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(DRIVE, AEBlocks.DRIVE.block());
        ((DriveBlockEntity) helper.getBlockEntity(DRIVE)).getInternalInventory().addItems(newCell());
    }

    private static IGrid grid(GameTestHelper helper) {
        var node = ((DriveBlockEntity) helper.getBlockEntity(DRIVE)).getMainNode();
        helper.assertTrue(node.isActive(), "network is not ready");
        return node.getGrid();
    }

    private static MEStorage inventory(GameTestHelper helper) {
        return grid(helper).getStorageService().getInventory();
    }

    private static TileSingularityMachine machine(GameTestHelper helper, BlockPos pos, Block block, int target, DataType sides) {
        helper.setBlock(pos, block);
        TileSingularityMachine tile = (TileSingularityMachine) helper.getBlockEntity(pos);
        for (RelativeSide side : RelativeSide.values()) {
            tile.getConfig().getConfig(TransmissionType.ITEM).setDataType(sides, side);
            tile.getConfig().sideChanged(TransmissionType.ITEM, side);
        }
        tile.handleSetting(TileSingularityMachine.SETTING_TARGET, target);
        return tile;
    }

    /** 展開機の隣が ME インターフェースなら、1 個分がまとめてネットワークに入る。 */
    @GameTest(templateNamespace = NAMESPACE, template = EMPTY, timeoutTicks = 200)
    public static void expanderFillsNetworkThroughInterface(GameTestHelper helper) {
        network(helper);
        helper.setBlock(INTERFACE, AEBlocks.INTERFACE.block());
        TileSingularityMachine tile = machine(helper, MACHINE, ASPBlocks.SINGULARITY_EXPANDER.getBlock(), 0, DataType.OUTPUT);
        tile.getInventorySlots(null).get(0).setStack(singularity(Items.RAW_IRON, 1, 3));
        helper.succeedWhen(() -> {
            assertCount(helper, inventory(helper).getAvailableStacks().get(IRON), 3 * UNIT, "in network");
            helper.assertTrue(tile.getStorage().isEmpty(), "expander is not empty");
        });
    }

    /** ストレージバス越しに、圧縮機へ 1 回で 21 億個を入れて、できたものをネットワークから取り出す。 */
    @GameTest(templateNamespace = NAMESPACE, template = EMPTY, timeoutTicks = 200)
    public static void storageBusReachesCompressor(GameTestHelper helper) {
        helper.setBlock(ENERGY, AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(DRIVE, AEBlocks.DRIVE.block());
        BlockPos cable = INTERFACE;
        PartHelper.setPart(helper.getLevel(), helper.absolutePos(cable), null, null, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        PartHelper.setPart(helper.getLevel(), helper.absolutePos(cable), Direction.EAST, null, AEParts.STORAGE_BUS.asItem());
        TileSingularityMachine tile = machine(helper, MACHINE, ASPBlocks.SINGULARITY_COMPRESSOR.getBlock(), 1, DataType.INPUT_OUTPUT);
        helper.startSequence()
                .thenWaitUntil(() -> assertCount(helper,
                        inventory(helper).insert(IRON, UNIT + 5, Actionable.SIMULATE, SOURCE), UNIT + 5, "simulated insert"))
                .thenExecute(() -> assertCount(helper,
                        inventory(helper).insert(IRON, UNIT + 5, Actionable.MODULATE, SOURCE), UNIT + 5, "insert"))
                .thenIdle(3)
                .thenExecute(() -> {
                    MEStorage network = inventory(helper);
                    KeyCounter shown = network.getAvailableStacks();
                    assertCount(helper, shown.get(iron(1)), 1, "singularity in network");
                    assertCount(helper, shown.get(IRON), 0, "remainder must not be shown");
                    assertCount(helper, network.extract(iron(1), 5, Actionable.SIMULATE, SOURCE), 1, "simulated extract");
                    assertCount(helper, network.extract(iron(1), 5, Actionable.MODULATE, SOURCE), 1, "extract");
                    assertCount(helper, tile.getStorage().count(0), 5, "remainder");
                    helper.assertTrue(tile.getInventorySlots(null).get(1).isEmpty(), "output slot");
                })
                .thenSucceed();
    }

    /** 在庫が二重に見えるので計算は通るが、開始時に足りないと分かって全部戻る。 */
    @GameTest(templateNamespace = NAMESPACE, template = EMPTY, timeoutTicks = 400)
    public static void failedCraftReturnsEverything(GameTestHelper helper) {
        network(helper);
        helper.setBlock(DRIVE.south(), AEBlocks.CRAFTING_STORAGE_1K.block());
        helper.setBlock(DRIVE.above(), AEBlocks.PATTERN_PROVIDER.block());
        ItemStack pattern = PatternDetailsHelper.encodeProcessingPattern(
                new GenericStack[]{new GenericStack(IRON, 1), new GenericStack(iron(1), 1)},
                new GenericStack[]{new GenericStack(AEItemKey.of(Items.DIAMOND), 1)});
        ((PatternProviderBlockEntity) helper.getBlockEntity(DRIVE.above())).getLogic().getPatternInv().addItems(pattern);
        AtomicReference<Future<ICraftingPlan>> plan = new AtomicReference<>();
        AEKey diamond = AEItemKey.of(Items.DIAMOND);
        // 計算は別のスレッドで動くので、ワールドを読む処理は先に済ませておく。
        IActionSource requester = IActionSource.ofMachine((DriveBlockEntity) helper.getBlockEntity(DRIVE));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(grid(helper).getCraftingService().isCraftable(diamond)
                        && !grid(helper).getCraftingService().getCpus().isEmpty(), "crafting is not ready"))
                .thenExecute(() -> {
                    assertCount(helper, inventory(helper).insert(IRON, UNIT, Actionable.MODULATE, SOURCE), UNIT, "insert");
                })
                .thenIdle(5)
                .thenExecute(() -> plan.set(grid(helper).getCraftingService().beginCraftingCalculation(helper.getLevel(),
                        () -> requester, diamond, 1, CalculationStrategy.REPORT_MISSING_ITEMS)))
                .thenWaitUntil(() -> helper.assertTrue(plan.get().isDone(), "still calculating"))
                .thenExecute(() -> {
                    ICraftingPlan result = Futures.getUnchecked(plan.get());
                    helper.assertTrue(!result.simulation(), "missing: " + result.missingItems().keySet());
                    ICraftingSubmitResult submitted = grid(helper).getCraftingService().submitJob(result, null, null, false, SOURCE);
                    helper.assertTrue(submitted.errorCode() == CraftingSubmitErrorCode.MISSING_INGREDIENT,
                            "job result: " + submitted.errorCode());
                    KeyCounter shown = inventory(helper).getAvailableStacks();
                    assertCount(helper, shown.get(IRON), UNIT, "items after the failed job");
                    assertCount(helper, shown.get(iron(1)), 1, "tier 1 after the failed job");
                })
                .thenSucceed();
    }
}

package jp.main.taikun.astralsingularity.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.integration.ae2.SingularityKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** InsaneAE の超次元 ME セル。InsaneAE のクラスは使わず、IMC で渡した変換が使われていることだけを見る。 */
@PrefixGameTestTemplate(false)
public class InsaneAeTests {

    private static final String NAMESPACE = "astral_singularity";
    private static final String EMPTY = "empty";
    private static final long UNIT = SingularityApi.UNIT;
    private static final IActionSource SOURCE = IActionSource.empty();
    private static final AEItemKey IRON = AEItemKey.of(Items.RAW_IRON);

    private static final BlockPos ENERGY = new BlockPos(0, 1, 1);
    private static final BlockPos DRIVE = new BlockPos(1, 1, 1);

    private static ItemStack newCell() {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("insaneae", "insane_me_cell"));
        return new ItemStack(item);
    }

    private static AEItemKey iron(int tier) {
        return SingularityKeys.of(Items.RAW_IRON, tier);
    }

    private static void assertCount(GameTestHelper helper, long actual, long expected, String what) {
        helper.assertTrue(actual == expected, what + ": expected " + expected + " but was " + actual);
    }

    @GameTest(templateNamespace = NAMESPACE, template = EMPTY)
    public static void insaneCellShowsBothForms(GameTestHelper helper) {
        StorageCell cell = StorageCells.getCellInventory(newCell(), null);
        helper.assertTrue(cell != null, "not a cell");
        cell.insert(IRON, 10_000_000_000L, Actionable.MODULATE, SOURCE);
        KeyCounter shown = cell.getAvailableStacks();
        assertCount(helper, shown.get(IRON), 10_000_000_000L, "items");
        assertCount(helper, shown.get(iron(1)), 4, "tier 1");
        assertCount(helper, cell.extract(iron(1), 10, Actionable.MODULATE, SOURCE), 4, "extracted");
        assertCount(helper, cell.getAvailableStacks().get(IRON), 10_000_000_000L - 4 * UNIT, "left");
        cell.insert(iron(3), 1, Actionable.MODULATE, SOURCE);
        shown = cell.getAvailableStacks();
        assertCount(helper, shown.get(iron(3)), 1, "tier 3");
        assertCount(helper, shown.get(iron(2)), UNIT, "tier 2");
        assertCount(helper, cell.extract(iron(2), UNIT, Actionable.MODULATE, SOURCE), UNIT, "all of tier 2");
        assertCount(helper, cell.getAvailableStacks().get(IRON), 10_000_000_000L - 4 * UNIT, "items at last");
        helper.succeed();
    }

    /** ドライブに入れて、ネットワークから圧縮シンギュラリティを直接取り出す。 */
    @GameTest(templateNamespace = NAMESPACE, template = EMPTY, timeoutTicks = 200)
    public static void insaneCellWorksInNetwork(GameTestHelper helper) {
        helper.setBlock(ENERGY, AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(DRIVE, AEBlocks.DRIVE.block());
        DriveBlockEntity drive = (DriveBlockEntity) helper.getBlockEntity(DRIVE);
        drive.getInternalInventory().addItems(newCell());
        helper.succeedWhen(() -> {
            helper.assertTrue(drive.getMainNode().isActive(), "network is not ready");
            MEStorage network = drive.getMainNode().getGrid().getStorageService().getInventory();
            assertCount(helper, network.insert(IRON, 3 * UNIT + 5, Actionable.MODULATE, SOURCE), 3 * UNIT + 5, "inserted");
            assertCount(helper, network.getAvailableStacks().get(iron(1)), 3, "tier 1");
            assertCount(helper, network.extract(iron(1), 3, Actionable.MODULATE, SOURCE), 3, "extracted");
            assertCount(helper, network.getAvailableStacks().get(IRON), 5, "left");
        });
    }
}

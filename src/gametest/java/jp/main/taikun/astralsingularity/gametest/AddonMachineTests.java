package jp.main.taikun.astralsingularity.gametest;

import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.infuse.InfusionStack;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.math.FloatingLong;
import mekanism.common.registries.MekanismGases;
import mekanism.common.registries.MekanismInfuseTypes;
import mekanism.common.registries.MekanismItems;
import mekanism.common.resource.PrimaryResource;
import mekanism.common.resource.ResourceType;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static jp.main.taikun.astralsingularity.gametest.MachineRig.singularity;

/** ほかの Mod の機械。-PwithAstral=true のときだけテストができる。 */
@GameTestHolder(AstralSingularity.MOD_ID)
@PrefixGameTestTemplate(false)
public class AddonMachineTests {

    @GameTestGenerator
    public static Collection<TestFunction> machines() {
        List<TestFunction> tests = new ArrayList<>();
        Item dust = MachineTests.ironDust();
        add(tests, "astral_mekanism:astral_crusher", Items.IRON_INGOT, 1, dust, 1, 1);
        add(tests, "astral_mekanism:astral_enrichment_chamber", Items.RAW_IRON, 3, dust, 4, 1);
        // 副産物の確率が 25% なので、4 個を 1 回分としてまとめて加工する。
        add(tests, "astral_mekanism:astral_precision_sawmill", Items.OAK_LOG, 4, Items.OAK_PLANKS, 24, 1);
        add(tests, "astral_mekanism:astral_energized_smelter", Items.RAW_IRON, 1, Items.IRON_INGOT, 1, 1);
        add(tests, "astral_mekanism:enchanted_crusher", Items.IRON_INGOT, 1, dust, 1, 200);
        add(tests, "astral_mekanism:essential_energized_smelter", Items.RAW_IRON, 1, Items.IRON_INGOT, 1, 200);
        add(tests, "astral_mekanism:astral_energized_smelting_factory", Items.RAW_IRON, 1, Items.IRON_INGOT, 1, 200);
        add(tests, "astral_mekanism:essential_astral_energized_smelting_factory", Items.RAW_IRON, 1, Items.IRON_INGOT, 1, 1);
        add(tests, "mekanism_extras:absolute_crushing_factory", Items.IRON_INGOT, 1, dust, 1, 200);
        add(tests, "evolvedmekanism:overclocked_crushing_factory", Items.IRON_INGOT, 1, dust, 1, 200);
        add(tests, "emextras:absolute_overclocked_crushing_factory", Items.IRON_INGOT, 1, dust, 1, 200);
        Item clump = MekanismItems.PROCESSED_RESOURCES.get(ResourceType.CLUMP, PrimaryResource.IRON).asItem();
        Item shard = MekanismItems.PROCESSED_RESOURCES.get(ResourceType.SHARD, PrimaryResource.IRON).asItem();
        // 量はレシピの 1 回分に、機械が掛ける倍率 (浄化と注入は 20、圧縮は 200、溶解は 10) を掛けたもの。
        addChemical(tests, "astral_mekanism:astral_purification_chamber", Items.RAW_IRON, 1, MekanismGases.OXYGEN.getStack(20), clump, 2);
        addChemical(tests, "astral_mekanism:astral_chemical_injection_chamber", Items.RAW_IRON, 3, MekanismGases.HYDROGEN_CHLORIDE.getStack(20), shard, 8);
        addChemical(tests, "astral_mekanism:astral_osmium_compressor", Items.GLOWSTONE_DUST, 1, MekanismGases.OSMIUM.getStack(200),
                MekanismItems.REFINED_GLOWSTONE_INGOT.asItem(), 1);
        addChemical(tests, "astral_mekanism:astral_metallurgic_infuser", Items.IRON_INGOT, 1, MekanismInfuseTypes.CARBON.getStack(10),
                MekanismItems.ENRICHED_IRON.asItem(), 1);
        addTest(tests, "astral_mekanism:astral_combiner", AddonMachineTests::combine);
        addTest(tests, "astral_mekanism:astral_dissolution_chamber", AddonMachineTests::dissolve);
        addTest(tests, "astral_mekanism:enchanted_purification_chamber", AddonMachineTests::tooSmall);
        return tests;
    }

    private static void addChemical(List<TestFunction> tests, String block, Item input, int needed, ChemicalStack<?> chemical,
                                    Item output, int made) {
        addTest(tests, block, (helper, id) -> processWithChemical(helper, id, input, needed, chemical, output, made));
    }

    /** 2 回分に少し足りない量を入れて、1 回だけ加工されることを確かめる。 */
    private static void processWithChemical(GameTestHelper helper, ResourceLocation id, Item input, int needed,
                                            ChemicalStack<?> chemical, Item output, int made) {
        MachineRig rig = new MachineRig(helper, ForgeRegistries.BLOCKS.getValue(id)).install();
        long unit = chemical.getAmount() * SingularityApi.UNIT;
        fillTank(rig, chemical, 2 * unit - 1);
        IInventorySlot in = slot(rig, "Input");
        helper.assertTrue(in.insertItem(singularity(input, 2, needed), Action.EXECUTE, AutomationType.EXTERNAL).getCount() == needed,
                "tier 2 was accepted");
        helper.assertTrue(in.insertItem(singularity(input, 1, 2 * needed), Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(), "not accepted");
        FloatingLong perTick = rig.energy().getEnergyPerTick().copy();
        FloatingLong used = rig.run(5);
        rig.assertStack(slot(rig, "Output").getStack(), singularity(output, 1, made), "output");
        rig.assertStack(in.getStack(), singularity(input, 1, needed), "input");
        long left = tank(rig, chemical).getStored();
        helper.assertTrue(left == unit - 1, "chemical left: " + left + ", expected " + (unit - 1));
        rig.assertEnergy(used, perTick.doubleValue() * SingularityApi.UNIT, "energy");
        helper.succeed();
    }

    private static void dissolve(GameTestHelper helper, ResourceLocation id) {
        MachineRig rig = new MachineRig(helper, ForgeRegistries.BLOCKS.getValue(id)).install();
        long acid = 10L * SingularityApi.UNIT;
        fillTank(rig, MekanismGases.SULFURIC_ACID.getStack(1), 5 * acid);
        IInventorySlot in = slot(rig, "Input");
        helper.assertTrue(in.insertItem(singularity(Items.RAW_IRON, 1, 7), Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(), "not accepted");
        rig.run(1);
        long made = rig.tile.getSlurryTanks(null).get(0).getStored();
        helper.assertTrue(made == 2 * 2000L * SingularityApi.UNIT, "slurry: " + made);
        helper.assertTrue(rig.tile.getGasTanks(null).get(0).getStored() == 3 * acid, "acid: " + rig.tile.getGasTanks(null).get(0).getStored());
        rig.assertStack(in.getStack(), singularity(Items.RAW_IRON, 1, 1), "input");
        helper.succeed();
    }

    private static void combine(GameTestHelper helper, ResourceLocation id) {
        MachineRig rig = new MachineRig(helper, ForgeRegistries.BLOCKS.getValue(id)).install();
        List<IInventorySlot> inputs = rig.tile.getInventorySlots(null).stream()
                .filter(slot -> slot.getClass().getSimpleName().contains("InputInventorySlot")).toList();
        inputs.get(0).insertItem(singularity(Items.RAW_IRON, 3, 24), Action.EXECUTE, AutomationType.EXTERNAL);
        inputs.get(1).insertItem(singularity(Items.COBBLESTONE, 3, 2), Action.EXECUTE, AutomationType.EXTERNAL);
        rig.run(1);
        rig.assertStack(slot(rig, "Output").getStack(), singularity(Items.IRON_ORE, 3, 2), "output");
        rig.assertStack(inputs.get(0).getStack(), singularity(Items.RAW_IRON, 3, 8), "input");
        helper.assertTrue(inputs.get(1).isEmpty(), "extra input remains");
        helper.succeed();
    }

    private static void tooSmall(GameTestHelper helper, ResourceLocation id) {
        MachineRig rig = new MachineRig(helper, ForgeRegistries.BLOCKS.getValue(id));
        helper.assertTrue(!rig.tile.getComponent().supports(ProcessingUpgrade.get()), "upgrade is supported");
        helper.assertTrue(slot(rig, "Input").insertItem(singularity(Items.RAW_IRON, 1, 1), Action.EXECUTE, AutomationType.EXTERNAL)
                .getCount() == 1, "accepted");
        helper.succeed();
    }

    private static IChemicalTank<?, ?> tank(MachineRig rig, ChemicalStack<?> chemical) {
        return chemical instanceof GasStack ? rig.tile.getGasTanks(null).get(0) : rig.tile.getInfusionTanks(null).get(0);
    }

    private static void fillTank(MachineRig rig, ChemicalStack<?> chemical, long amount) {
        if (chemical instanceof GasStack gas) {
            rig.tile.getGasTanks(null).get(0).insert(new GasStack(gas, amount), Action.EXECUTE, AutomationType.INTERNAL);
        } else {
            rig.tile.getInfusionTanks(null).get(0).insert(new InfusionStack((InfusionStack) chemical, amount), Action.EXECUTE, AutomationType.INTERNAL);
        }
        rig.helper.assertTrue(tank(rig, chemical).getStored() == amount, "tank holds " + tank(rig, chemical).getStored());
    }

    private static void add(List<TestFunction> tests, String block, Item input, int needed, Item output, int made, int ticks) {
        addTest(tests, block, (helper, id) -> process(helper, id, input, needed, output, made, ticks));
    }

    private static void addTest(List<TestFunction> tests, String block, BiConsumer<GameTestHelper, ResourceLocation> test) {
        ResourceLocation id = new ResourceLocation(block);
        if (!ModList.get().isLoaded(id.getNamespace())) {
            return;
        }
        Consumer<GameTestHelper> body = helper -> test.accept(helper, id);
        tests.add(new TestFunction("addon", "addon." + id.getNamespace() + "." + id.getPath(),
                AstralSingularity.MOD_ID + ":empty", Rotation.NONE, 100, 0, true, body));
    }

    private static void process(GameTestHelper helper, ResourceLocation id, Item input, int needed, Item output, int made, int ticks) {
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        helper.assertTrue(ForgeRegistries.BLOCKS.containsKey(id), "no such block: " + id);
        MachineRig rig = new MachineRig(helper, block);
        IInventorySlot in = slot(rig, "Input");
        IInventorySlot out = slot(rig, "Output");
        ItemStack stack = singularity(input, 1, needed);
        ItemStack rejected = in.insertItem(stack, Action.EXECUTE, AutomationType.EXTERNAL);
        helper.assertTrue(rejected.getCount() == needed, "accepted without the upgrade");

        rig.install();
        ItemStack rest = in.insertItem(stack, Action.EXECUTE, AutomationType.EXTERNAL);
        helper.assertTrue(rest.isEmpty(), "not accepted: " + MachineRig.describe(rest));
        FloatingLong perTick = rig.energy().getEnergyPerTick().copy();
        FloatingLong used = rig.run(ticks);
        rig.assertStack(out.getStack(), singularity(output, 1, made), "output");
        helper.assertTrue(in.isEmpty(), "input remains: " + MachineRig.describe(in.getStack()));
        AstralSingularity.LOGGER.info("{}: {} J/t, {} J for one operation, storage {}",
                id, perTick, used, rig.energy().getMaxEnergy());
        rig.assertEnergy(used, perTick.doubleValue() * SingularityApi.UNIT, "energy");
        helper.succeed();
    }

    /** AME などは Mekanism のスロットを継承していない独自の型を使うので、名前で探す。 */
    private static IInventorySlot slot(MachineRig rig, String kind) {
        return rig.tile.getInventorySlots(null).stream()
                .filter(slot -> {
                    String name = slot.getClass().getSimpleName();
                    return name.contains(kind) && name.contains("InventorySlot") && !name.contains("Upgrade");
                })
                .findFirst().orElseThrow(() -> new IllegalStateException("no " + kind + " slot in " + rig.tile));
    }
}

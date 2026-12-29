package jp.main.taikun.astralsingularity.gametest;

import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.math.FloatingLong;
import mekanism.common.content.blocktype.FactoryType;
import mekanism.common.inventory.slot.FactoryInputInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import mekanism.common.resource.PrimaryResource;
import mekanism.common.resource.ResourceType;
import mekanism.common.tier.FactoryTier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static jp.main.taikun.astralsingularity.gametest.MachineRig.singularity;

@GameTestHolder(AstralSingularity.MOD_ID)
@PrefixGameTestTemplate(false)
public class MachineTests {

    private static final String EMPTY = "empty";
    /** 粉砕機などの 1 tick あたりの消費 (Mekanism の既定値)。 */
    private static final double USAGE = 50;

    static Item ironDust() {
        return MekanismItems.PROCESSED_RESOURCES.get(ResourceType.DUST, PrimaryResource.IRON).asItem();
    }

    @GameTest(template = EMPTY)
    public static void crusherKeepsTier(GameTestHelper helper) {
        for (int tier : new int[]{1, 2, 3, 11, Integer.MAX_VALUE}) {
            MachineRig rig = new MachineRig(helper, MekanismBlocks.CRUSHER.getBlock()).install();
            ItemStack rest = rig.insert(singularity(Items.IRON_INGOT, tier, 1));
            helper.assertTrue(rest.isEmpty(), "tier " + tier + " was not accepted");
            FloatingLong used = rig.run(200);
            rig.assertStack(rig.output().getStack(), singularity(ironDust(), tier, 1), "output");
            helper.assertTrue(rig.input().isEmpty(), "input remains");
            rig.assertEnergy(used, USAGE * SingularityApi.UNIT, "energy of tier " + tier);
            helper.destroyBlock(MachineRig.POS);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void enrichmentKeepsRatio(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.ENRICHMENT_CHAMBER.getBlock()).install();
        rig.insert(singularity(Items.RAW_IRON, 2, 4));
        rig.run(400);
        rig.assertStack(rig.output().getStack(), singularity(ironDust(), 2, 4), "output");
        rig.assertStack(rig.input().getStack(), singularity(Items.RAW_IRON, 2, 1), "input");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void smelterUsesVanillaRecipes(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.ENERGIZED_SMELTER.getBlock()).install();
        rig.insert(singularity(Items.RAW_IRON, 1, 1));
        rig.run(200);
        rig.assertStack(rig.output().getStack(), singularity(Items.IRON_INGOT, 1, 1), "output");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void sawmillConvertsBothOutputs(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.PRECISION_SAWMILL.getBlock()).install();
        int logs = 8;
        rig.insert(singularity(Items.OAK_LOG, 1, logs));
        rig.run(200 * logs);
        List<IInventorySlot> outputs = rig.slots(OutputInventorySlot.class);
        rig.assertStack(outputs.get(0).getStack(), singularity(Items.OAK_PLANKS, 1, 6 * logs), "main output");
        ItemStack secondary = outputs.get(1).getStack();
        helper.assertTrue(secondary.isEmpty() || SingularityApi.isSingularity(secondary),
                "secondary output: " + MachineRig.describe(secondary));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void factoryProcessesSingularity(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper,
                MekanismBlocks.getFactory(FactoryTier.ULTIMATE, FactoryType.CRUSHING).getBlock()).install();
        List<IInventorySlot> inputs = rig.slots(FactoryInputInventorySlot.class);
        helper.assertTrue(inputs.size() == 9, "processes: " + inputs.size());
        for (IInventorySlot slot : inputs) {
            ItemStack rest = slot.insertItem(singularity(Items.IRON_INGOT, 1, 2), Action.EXECUTE, AutomationType.EXTERNAL);
            helper.assertTrue(rest.isEmpty(), "not accepted");
        }
        FloatingLong used = rig.run(400);
        int total = 0;
        for (IInventorySlot slot : rig.slots(OutputInventorySlot.class)) {
            rig.assertStack(slot.getStack().copyWithCount(1), singularity(ironDust(), 1, 1), "output");
            total += slot.getCount();
        }
        helper.assertTrue(total == 18, "total output: " + total);
        rig.assertEnergy(used, 18 * USAGE * SingularityApi.UNIT, "energy");
        helper.succeed();
    }

    /** 満タンの電力で、すべての並列が普通の加工と同じ長さだけ動けること。 */
    @GameTest(template = EMPTY)
    public static void storageScalesWithSpeed(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.CRUSHER.getBlock());
        double normal = rig.energy().getMaxEnergy().doubleValue();
        rig.install();
        rig.assertEnergy(rig.energy().getMaxEnergy(), normal * SingularityApi.UNIT / 200, "storage");
        rig.tile.getComponent().addUpgrades(Upgrade.SPEED, 8);
        rig.assertEnergy(rig.energy().getMaxEnergy(), normal * SingularityApi.UNIT / 20, "storage with speed upgrades");
        rig.insert(singularity(Items.IRON_INGOT, 1, 1));
        rig.run(20);
        rig.assertStack(rig.output().getStack(), singularity(ironDust(), 1, 1), "output");
        rig.tile.getComponent().removeUpgrade(ProcessingUpgrade.get(), true);
        rig.assertEnergy(rig.energy().getMaxEnergy(), normal, "storage after removal");
        rig.assertStack(rig.tile.getComponent().getUpgradeOutputSlot().getStack(),
                new ItemStack(jp.main.taikun.astralsingularity.registry.ASPItems.PROCESSING_UPGRADE.get()), "returned upgrade");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void rejectedWithoutUpgrade(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.CRUSHER.getBlock());
        ItemStack stack = singularity(Items.IRON_INGOT, 1, 1);
        for (AutomationType type : new AutomationType[]{AutomationType.EXTERNAL, AutomationType.MANUAL}) {
            ItemStack rest = rig.input().insertItem(stack, Action.EXECUTE, type);
            helper.assertTrue(rest.getCount() == 1 && rig.input().isEmpty(), "accepted by " + type);
        }
        // 中身にレシピがないものは、アップグレードがあっても受け取らない。
        rig.install();
        ItemStack rest = rig.insert(singularity(Items.STICK, 1, 1));
        helper.assertTrue(rest.getCount() == 1, "stick singularity was accepted");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void normalItemsAreUnchanged(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.CRUSHER.getBlock()).install();
        rig.insert(new ItemStack(Items.IRON_INGOT, 2));
        FloatingLong used = rig.run(400);
        rig.assertStack(rig.output().getStack(), new ItemStack(ironDust(), 2), "output");
        rig.assertEnergy(used, 2 * 200 * USAGE, "energy");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void fullOutputUsesNothing(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.CRUSHER.getBlock()).install();
        // 段の違う粉が残っているときは、同じ中身でも混ざらない。
        rig.output().setStack(singularity(ironDust(), 2, 1));
        rig.insert(singularity(Items.IRON_INGOT, 1, 1));
        FloatingLong used = rig.run(250);
        rig.assertEnergy(used, 0, "energy");
        rig.assertStack(rig.input().getStack(), singularity(Items.IRON_INGOT, 1, 1), "input");
        rig.assertStack(rig.output().getStack(), singularity(ironDust(), 2, 1), "output");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void removingUpgradeStopsProcessing(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.CRUSHER.getBlock()).install();
        rig.insert(singularity(Items.IRON_INGOT, 1, 1));
        rig.run(100);
        rig.tile.getComponent().removeUpgrade(ProcessingUpgrade.get(), true);
        rig.assertEnergy(rig.run(200), 0, "energy without the upgrade");
        helper.assertTrue(rig.output().isEmpty(), "processed without the upgrade");
        rig.install();
        rig.run(200);
        rig.assertStack(rig.output().getStack(), singularity(ironDust(), 1, 1), "output after reinstalling");
        helper.succeed();
    }

    /** 保存して読み直しても、アップグレードと電力が残り、Mekanism の番号のリストには書かれないこと。 */
    @GameTest(template = EMPTY)
    public static void upgradeSurvivesReload(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.CRUSHER.getBlock()).install();
        rig.tile.getComponent().addUpgrades(Upgrade.SPEED, 3);
        rig.fill();
        FloatingLong stored = rig.energy().getEnergy().copy();
        CompoundTag saved = rig.tile.saveWithFullMetadata();
        ListTag list = saved.getCompound("componentUpgrade").getList("upgrades", 10);
        helper.assertTrue(list.size() == 1, "upgrades list: " + list);

        helper.destroyBlock(MachineRig.POS);
        MachineRig loaded = new MachineRig(helper, MekanismBlocks.CRUSHER.getBlock());
        loaded.tile.load(saved);
        helper.assertTrue(ProcessingUpgrade.isInstalled(loaded.tile), "upgrade was lost");
        helper.assertTrue(loaded.tile.getComponent().getUpgrades(Upgrade.SPEED) == 3, "speed upgrades were lost");
        loaded.assertEnergy(loaded.energy().getEnergy(), stored.doubleValue(), "stored energy");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void combinerNeedsSameTier(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.COMBINER.getBlock()).install();
        List<IInventorySlot> inputs = rig.slots(InputInventorySlot.class);
        IInventorySlot extra = inputs.get(1);
        helper.assertTrue(rig.insert(singularity(Items.RAW_IRON, 2, 16)).isEmpty(), "main input was not accepted");
        for (ItemStack wrong : List.of(singularity(Items.COBBLESTONE, 1, 1), new ItemStack(Items.COBBLESTONE),
                singularity(Items.DIRT, 2, 1))) {
            helper.assertTrue(extra.insertItem(wrong, Action.EXECUTE, AutomationType.EXTERNAL).getCount() == 1,
                    "accepted " + MachineRig.describe(wrong));
        }
        helper.assertTrue(extra.insertItem(singularity(Items.COBBLESTONE, 2, 3), Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(),
                "extra input was not accepted");
        FloatingLong perTick = rig.energy().getEnergyPerTick().copy();
        FloatingLong used = rig.run(400);
        rig.assertStack(rig.output().getStack(), singularity(Items.IRON_ORE, 2, 2), "output");
        rig.assertStack(extra.getStack(), singularity(Items.COBBLESTONE, 2, 1), "extra input");
        helper.assertTrue(rig.input().isEmpty(), "main input remains");
        rig.assertEnergy(used, 2 * perTick.doubleValue() * SingularityApi.UNIT, "energy");
        helper.succeed();
    }

    /** 自動で混ざることはないが、クリエイティブや外部の Mod がスロットへ直接書き込んだ場合。 */
    @GameTest(template = EMPTY)
    public static void combinerIgnoresMixedTiers(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.COMBINER.getBlock()).install();
        List<IInventorySlot> inputs = rig.slots(InputInventorySlot.class);
        inputs.get(0).setStack(singularity(Items.RAW_IRON, 2, 8));
        inputs.get(1).setStack(singularity(Items.COBBLESTONE, 1, 1));
        rig.run(250);
        helper.assertTrue(rig.output().isEmpty(), "output: " + MachineRig.describe(rig.output().getStack()));
        inputs.get(1).setStack(new ItemStack(Items.COBBLESTONE));
        rig.run(250);
        helper.assertTrue(rig.output().isEmpty(), "output: " + MachineRig.describe(rig.output().getStack()));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void combiningFactoryProcessesSingularity(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper,
                MekanismBlocks.getFactory(FactoryTier.BASIC, FactoryType.COMBINING).getBlock()).install();
        List<IInventorySlot> inputs = rig.slots(FactoryInputInventorySlot.class);
        IInventorySlot extra = rig.slots(InputInventorySlot.class).stream()
                .filter(slot -> !(slot instanceof FactoryInputInventorySlot)).findFirst().orElseThrow();
        helper.assertTrue(extra.insertItem(singularity(Items.COBBLESTONE, 1, 6), Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(),
                "extra input was not accepted");
        for (IInventorySlot slot : inputs) {
            helper.assertTrue(slot.insertItem(singularity(Items.RAW_IRON, 1, 16), Action.EXECUTE, AutomationType.EXTERNAL).isEmpty(),
                    "main input was not accepted");
        }
        rig.run(400);
        int total = 0;
        for (IInventorySlot slot : rig.slots(OutputInventorySlot.class)) {
            rig.assertStack(slot.getStack().copyWithCount(1), singularity(Items.IRON_ORE, 1, 1), "output");
            total += slot.getCount();
        }
        helper.assertTrue(total == 2 * inputs.size(), "total output: " + total);
        helper.assertTrue(extra.isEmpty(), "extra input remains: " + extra.getCount());
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void combinerStillCombinesNormalItems(GameTestHelper helper) {
        MachineRig rig = new MachineRig(helper, MekanismBlocks.COMBINER.getBlock()).install();
        rig.insert(new ItemStack(Items.RAW_IRON, 8));
        rig.slots(InputInventorySlot.class).get(1).insertItem(new ItemStack(Items.COBBLESTONE), Action.EXECUTE, AutomationType.EXTERNAL);
        FloatingLong perTick = rig.energy().getEnergyPerTick().copy();
        FloatingLong used = rig.run(200);
        rig.assertStack(rig.output().getStack(), new ItemStack(Items.IRON_ORE), "output");
        rig.assertEnergy(used, 200 * perTick.doubleValue(), "energy");
        helper.succeed();
    }

    /** Mekanism 本体の化学物質タンクは 1 個分も入らないので、アップグレードも投入も受け付けない。 */
    @GameTest(template = EMPTY)
    public static void smallTanksAreUnsupported(GameTestHelper helper) {
        for (Block block : List.of(MekanismBlocks.PURIFICATION_CHAMBER.getBlock(), MekanismBlocks.METALLURGIC_INFUSER.getBlock(),
                MekanismBlocks.CHEMICAL_DISSOLUTION_CHAMBER.getBlock())) {
            MachineRig rig = new MachineRig(helper, block);
            helper.assertTrue(!rig.tile.getComponent().supports(ProcessingUpgrade.get()), "upgrade is supported by " + block);
            Item item = block == MekanismBlocks.METALLURGIC_INFUSER.getBlock() ? Items.IRON_INGOT : Items.RAW_IRON;
            helper.assertTrue(rig.insert(singularity(item, 1, 4)).getCount() == 4, "accepted by " + block);
            helper.assertTrue(rig.insert(new ItemStack(item, 4)).isEmpty(), "normal item was not accepted by " + block);
            helper.destroyBlock(MachineRig.POS);
        }
        helper.succeed();
    }
}

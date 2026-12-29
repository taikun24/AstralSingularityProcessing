package jp.main.taikun.astralsingularity.gametest;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.math.FloatingLong;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.List;

import java.math.BigInteger;
import java.util.function.IntUnaryOperator;

/** Mekanism の機械を 1 台置き、tick を手動で進めて調べる。 */
final class MachineRig {

    static final BlockPos POS = new BlockPos(1, 1, 1);

    final GameTestHelper helper;
    final TileEntityMekanism tile;

    MachineRig(GameTestHelper helper, Block block) {
        this(helper, block, POS);
    }

    MachineRig(GameTestHelper helper, Block block, BlockPos pos) {
        this.helper = helper;
        helper.setBlock(pos, block);
        if (!(helper.getBlockEntity(pos) instanceof TileEntityMekanism mekanism)) {
            throw new IllegalStateException("Not a Mekanism machine: " + block);
        }
        this.tile = mekanism;
    }

    MachineRig install() {
        // addUpgrades は対応していない機械にも入ってしまう。
        helper.assertTrue(tile.getComponent().supports(ProcessingUpgrade.get()), "upgrade is not supported");
        int added = tile.getComponent().addUpgrades(ProcessingUpgrade.get(), 1);
        helper.assertTrue(added == 1, "upgrade was not installed");
        return this;
    }

    MachineEnergyContainer<?> energy() {
        for (IEnergyContainer container : tile.getEnergyContainers(null)) {
            if (container instanceof MachineEnergyContainer<?> machine) {
                return machine;
            }
        }
        throw new IllegalStateException("no energy container");
    }

    List<IInventorySlot> slots(Class<? extends IInventorySlot> type) {
        return tile.getInventorySlots(null).stream().filter(type::isInstance).toList();
    }

    IInventorySlot input() {
        return slots(InputInventorySlot.class).get(0);
    }

    IInventorySlot output() {
        return slots(OutputInventorySlot.class).get(0);
    }

    ItemStack insert(ItemStack stack) {
        return input().insertItem(stack, Action.EXECUTE, AutomationType.EXTERNAL);
    }

    void fill() {
        energy().setEnergy(energy().getMaxEnergy());
    }

    /** 毎 tick 満充電にしながら進め、使った電力の合計を返す。 */
    FloatingLong run(int ticks) {
        FloatingLong used = FloatingLong.ZERO.copy();
        for (int i = 0; i < ticks; i++) {
            fill();
            FloatingLong before = energy().getEnergy().copy();
            tick();
            used = used.plusEqual(before.subtract(energy().getEnergy()));
        }
        return used;
    }

    void tick() {
        TileEntityMekanism.tickServer(tile.getLevel(), tile.getBlockPos(), tile.getBlockState(), tile);
    }

    /** 段 {@code tier} の {@code count} 個を、元のアイテムの個数に直す。低い段だけで使う。 */
    static BigInteger toItems(int tier, long count) {
        return SingularityApi.unitsOf(tier).multiply(BigInteger.valueOf(count));
    }

    static BigInteger total(IntUnaryOperator counts) {
        BigInteger total = BigInteger.ZERO;
        for (int tier = 0; tier <= 12; tier++) {
            total = total.add(toItems(tier, counts.applyAsInt(tier)));
        }
        return total;
    }

    static ItemStack singularity(Item item, int tier, int count) {
        return SingularityApi.create(item, tier, count);
    }

    void assertStack(ItemStack actual, ItemStack expected, String where) {
        helper.assertTrue(ItemStack.matches(actual, expected),
                where + ": expected " + describe(expected) + " but was " + describe(actual));
    }

    void assertEnergy(FloatingLong actual, double expected, String what) {
        helper.assertTrue(Math.abs(actual.doubleValue() - expected) <= Math.max(1, expected * 1e-6),
                what + ": expected " + expected + " but was " + actual);
    }

    static String describe(ItemStack stack) {
        return stack + " " + stack.getTag();
    }
}

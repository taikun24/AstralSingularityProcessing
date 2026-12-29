package jp.main.taikun.astralsingularity.upgrade;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.integration.ame.AmeCompat;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.recipe.lookup.IRecipeLookupHandler;
import mekanism.common.tile.base.TileEntityMekanism;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** どの機械がシンギュラリティ処理アップグレードに対応するか、入れたときに何を変えるか。 */
public final class SingularityMachines {

    private SingularityMachines() {
    }

    /** 圧縮シンギュラリティに読み替えられるレシピか。機械が対応しているかは {@link #isSupported} で調べる。 */
    public static boolean isSupportedRecipeType(MekanismRecipeType<?, ?> type) {
        return type == MekanismRecipeType.CRUSHING.getRecipeType()
                || type == MekanismRecipeType.ENRICHING.getRecipeType()
                || type == MekanismRecipeType.SMELTING.getRecipeType()
                || type == MekanismRecipeType.SAWING.getRecipeType()
                || type == MekanismRecipeType.COMBINING.getRecipeType()
                || usesGas(type)
                || usesInfusion(type);
    }

    private static boolean usesGas(MekanismRecipeType<?, ?> type) {
        return type == MekanismRecipeType.PURIFYING.getRecipeType()
                || type == MekanismRecipeType.INJECTING.getRecipeType()
                || type == MekanismRecipeType.COMPRESSING.getRecipeType()
                || type == MekanismRecipeType.DISSOLUTION.getRecipeType();
    }

    private static boolean usesInfusion(MekanismRecipeType<?, ?> type) {
        return type == MekanismRecipeType.METALLURGIC_INFUSING.getRecipeType();
    }

    public static boolean isSupported(TileEntityMekanism tile) {
        if (!tile.supportsUpgrades()) {
            return false;
        }
        MekanismRecipeType<?, ?> type = recipeType(tile);
        if (type == null) {
            return AmeCompat.isSupported(tile);
        }
        if (usesGas(type)) {
            return holdsOneUnit(tile.getGasTanks(null));
        }
        if (usesInfusion(type)) {
            return holdsOneUnit(tile.getInfusionTanks(null));
        }
        return isSupportedRecipeType(type);
    }

    @Nullable
    private static MekanismRecipeType<?, ?> recipeType(TileEntityMekanism tile) {
        return tile instanceof IRecipeLookupHandler<?> handler ? handler.getRecipeType().getRecipeType() : null;
    }

    /**
     * 化学物質は圧縮できず {@link SingularityApi#UNIT} 倍の量が要るので、Mekanism 本体のタンクでは足りない。
     * 溶解室は出力のタンクも返すが、入力のタンクが先頭になる。
     */
    private static boolean holdsOneUnit(List<? extends IChemicalTank<?, ?>> tanks) {
        return !tanks.isEmpty() && tanks.get(0).getCapacity() >= SingularityApi.UNIT;
    }

    /**
     * ワールドに置かれたときに呼び出す。機械のコンストラクタの中ではレシピの種類がまだ決まっていない
     * (工場は自分のフィールドから種類を求める) ので、そこでは判定できない。
     */
    public static void attach(TileEntityMekanism tile) {
        boolean supported = isSupported(tile);
        if (supported) {
            tile.getComponent().setSupported(ProcessingUpgrade.get());
        }
        MekanismRecipeType<?, ?> type = recipeType(tile);
        if (!supported && (type == null || !isSupportedRecipeType(type))) {
            return;
        }
        // タンクが小さくて対応できない機械も、レシピの検索では圧縮シンギュラリティが見つかるので、スロットで断る。
        for (IInventorySlot slot : tile.getInventorySlots(null)) {
            if (slot instanceof SingularityGate gate) {
                gate.astral_singularity$setOwner(tile);
            }
        }
    }

    /** アップグレードの構成が変わったあとに呼び出す。 */
    public static void onUpgradesChanged(TileEntityMekanism tile) {
        if (tile.getLevel() != null && isSupported(tile)) {
            // AME の強化機械は、速度などのアップグレードでタンクが広がったあとに対応できるようになる。
            tile.getComponent().setSupported(ProcessingUpgrade.get());
        }
        for (IEnergyContainer container : tile.getEnergyContainers(null)) {
            if (container instanceof MachineEnergyContainer<?> machine) {
                machine.updateMaxEnergy();
            }
        }
    }
}

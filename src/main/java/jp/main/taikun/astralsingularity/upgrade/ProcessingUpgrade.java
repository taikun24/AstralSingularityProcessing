package jp.main.taikun.astralsingularity.upgrade;

import mekanism.api.Upgrade;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.EnumMap;
import java.util.Map;

/**
 * Mekanism の {@link Upgrade} に足したシンギュラリティ処理アップグレード。実体は UpgradeMixin が作る。
 *
 * <p>Mekanism は種類を ordinal で保存するため、ほかの Mod の増減で別の種類として読まれる。
 * このアップグレードだけは Mekanism のリストから外し、専用のキーに保存する。
 */
public final class ProcessingUpgrade {

    public static final String RAW_NAME = "singularity_processing";
    private static final String NBT_KEY = "astral_singularity:singularity_processing";

    private static Upgrade value;

    private ProcessingUpgrade() {
    }

    public static Upgrade get() {
        if (value == null) {
            // Upgrade の静的初期化を起こす。
            Upgrade.values();
        }
        return value;
    }

    /** UpgradeMixin 専用。 */
    public static void set(Upgrade upgrade) {
        value = upgrade;
    }

    public static boolean isInstalled(TileEntityMekanism tile) {
        return tile.supportsUpgrades() && tile.getComponent() != null && tile.getComponent().isUpgradeInstalled(get());
    }

    public static Map<Upgrade, Integer> save(Map<Upgrade, Integer> upgrades, CompoundTag tag) {
        Integer amount = upgrades.get(value);
        if (amount == null) {
            return upgrades;
        }
        tag.putInt(NBT_KEY, amount);
        Map<Upgrade, Integer> rest = new EnumMap<>(upgrades);
        rest.remove(value);
        return rest;
    }

    public static Map<Upgrade, Integer> load(Map<Upgrade, Integer> upgrades, CompoundTag tag) {
        if (tag == null || !tag.contains(NBT_KEY, Tag.TAG_INT)) {
            return upgrades;
        }
        int amount = Math.min(tag.getInt(NBT_KEY), value.getMax());
        if (amount <= 0) {
            return upgrades;
        }
        Map<Upgrade, Integer> result = new EnumMap<>(Upgrade.class);
        result.putAll(upgrades);
        result.put(value, amount);
        return result;
    }
}

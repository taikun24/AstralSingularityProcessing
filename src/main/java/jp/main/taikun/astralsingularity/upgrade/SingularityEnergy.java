package jp.main.taikun.astralsingularity.upgrade;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.config.ASPConfig;
import mekanism.api.Upgrade;
import mekanism.api.math.FloatingLong;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.util.MekanismUtils;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * 圧縮シンギュラリティ 1 個の加工に使う電力の合計を「機械の 1 tick の消費 x 2^31-1」にする。
 * 段数で変えないのは、2 段目に倍率を掛けると FloatingLong の上限を超えるため。
 */
public final class SingularityEnergy {

    /**
     * Mekanism Extras や AME の工場は Mekanism の工場を継承していないので、同名のメソッドを探す。
     * AME の工場では protected になっている。
     */
    private static final ClassValue<Optional<Method>> TICKS_GETTER = new ClassValue<>() {
        @Override
        protected Optional<Method> computeValue(Class<?> type) {
            for (Class<?> owner = type; owner != null && owner != TileEntityMekanism.class; owner = owner.getSuperclass()) {
                try {
                    Method method = owner.getDeclaredMethod("getTicksRequired");
                    if (method.getReturnType() == int.class && method.trySetAccessible()) {
                        return Optional.of(method);
                    }
                } catch (NoSuchMethodException ignored) {
                    // 親クラスを探す。
                }
            }
            return Optional.empty();
        }
    };

    private SingularityEnergy() {
    }

    public static FloatingLong perTick(FloatingLong machinePerTick, int ticksRequired) {
        return scale(machinePerTick, ticksRequired);
    }

    /** アップグレードを入れた機械の蓄電量。消費と同じ倍率なので、満タンで動ける時間は入れる前と変わらない。 */
    public static FloatingLong storage(TileEntityMekanism tile, MachineEnergyContainer<?> container) {
        FloatingLong normal = normalStorage(tile, container);
        return scale(normal, ticksRequired(tile)).max(normal);
    }

    public static FloatingLong normalStorage(TileEntityMekanism tile, MachineEnergyContainer<?> container) {
        FloatingLong base = container.getBaseMaxEnergy();
        return tile.supportsUpgrade(Upgrade.ENERGY) ? MekanismUtils.getMaxEnergy(tile, base) : base;
    }

    private static FloatingLong scale(FloatingLong value, int ticksRequired) {
        double multiplier = ASPConfig.energyMultiplier();
        FloatingLong scaled = value.multiply((long) SingularityApi.UNIT);
        if (multiplier != 1.0) {
            scaled = scaled.multiply(multiplier);
        }
        return ticksRequired > 1 ? scaled.divide((long) ticksRequired) : scaled;
    }

    /** 加工にかかる tick 数。取得できない機械 (AME のアストラル機械など) は 1 tick として扱う。 */
    private static int ticksRequired(TileEntityMekanism tile) {
        Optional<Method> getter = TICKS_GETTER.get(tile.getClass());
        if (getter.isPresent()) {
            try {
                return Math.max(1, (int) getter.get().invoke(tile));
            } catch (ReflectiveOperationException e) {
                return 1;
            }
        }
        return 1;
    }
}

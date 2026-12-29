package jp.main.taikun.astralsingularity.integration.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.capabilities.Capabilities;
import jp.main.taikun.astralsingularity.tile.TileSingularityMachine;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/** 圧縮機や展開機の 1 面を、ストレージバスから long 単位で出し入れできるようにする。 */
final class MachineStorage implements MEStorage {

    private final TileSingularityMachine tile;
    private final Direction side;

    private MachineStorage(TileSingularityMachine tile, Direction side) {
        this.tile = tile;
        this.side = side;
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        return amount > 0 && what instanceof AEItemKey key && tile.canInsertFrom(side)
                ? tile.insertBulk(key.toStack(), amount, mode.isSimulate()) : 0;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        SingularityKeys.ItemTier content = SingularityKeys.read(what);
        return amount > 0 && content != null && tile.canExtractFrom(side)
                ? tile.extractBulk(content.item(), content.tier(), amount, mode.isSimulate()) : 0;
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        if (tile.canExtractFrom(side)) {
            tile.forEachOutput((item, tier, count) -> SingularityKeys.report(out, SingularityKeys.of(item, tier), count));
        }
    }

    @Override
    public Component getDescription() {
        return tile.getDisplayName();
    }

    /** 隣の ME インターフェースなどに直接入れる。 */
    static long insertInto(BlockEntity target, Direction face, ItemStack stack, long count) {
        AEItemKey key = AEItemKey.of(stack);
        // ネットワークにつながる前の ME インターフェースは、中身が null の LazyOptional を返す。map や resolve では例外になる。
        MEStorage storage = target.getCapability(Capabilities.STORAGE, face).orElse(null);
        return key == null || storage == null ? 0 : storage.insert(key, count, Actionable.MODULATE, IActionSource.empty());
    }

    /** ストレージバスは相手が同じ実体かどうかで変化を見分けるので、面ごとに 1 つを使い回す。 */
    static final class Provider implements ICapabilityProvider {

        private final TileSingularityMachine tile;
        private final Map<Direction, LazyOptional<MEStorage>> sides = new EnumMap<>(Direction.class);

        Provider(TileSingularityMachine tile) {
            this.tile = tile;
        }

        @NotNull
        @Override
        public <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
            if (capability != Capabilities.STORAGE || side == null) {
                return LazyOptional.empty();
            }
            LazyOptional<MEStorage> storage = sides.get(side);
            if (storage == null || !storage.isPresent()) {
                MachineStorage created = new MachineStorage(tile, side);
                storage = LazyOptional.of(() -> created);
                sides.put(side, storage);
            }
            return storage.cast();
        }

        void invalidate() {
            sides.values().forEach(LazyOptional::invalidate);
        }
    }
}

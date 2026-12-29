package jp.main.taikun.astralsingularity.integration.ae2;

import appeng.api.stacks.AEKey;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellHandler;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.integration.ae2.client.Ae2Client;
import jp.main.taikun.astralsingularity.registry.ASPItems;
import jp.main.taikun.astralsingularity.tile.TileSingularityMachine;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.math.BigInteger;
import java.util.Map;
import java.util.function.Function;

/** AE2 があるときだけ読み込む。 */
public final class Ae2Compat {

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, AstralSingularity.MOD_ID);

    public static final RegistryObject<SingularityCellItem> SINGULARITY_CELL = ITEMS.register("singularity_cell",
            () -> new SingularityCellItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    private Ae2Compat() {
    }

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            StorageCells.addCellHandler(new CellHandler());
            Upgrades.add(AEItems.INVERTER_CARD, SINGULARITY_CELL.get(), 1);
        }));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTab() == ASPItems.TAB.get()) {
                event.accept(SINGULARITY_CELL);
            }
        });
        // InsaneAE の超次元 ME セルに、圧縮シンギュラリティと元のアイテムが同じ中身だと伝える。古い版は読まずに無視する。
        modBus.addListener((InterModEnqueueEvent event) -> InterModComms.sendTo("insaneae", "cell_key_forms",
                () -> (Function<AEKey, Map<AEKey, BigInteger>>) SingularityKeys::forms));
        modBus.addListener((ModConfigEvent.Reloading event) -> SingularityKeys.clearForms());
        MinecraftForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> SingularityKeys.clearForms());
        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, Ae2Compat::attachStorage);
        TileSingularityMachine.setNetworkOutput(MachineStorage::insertInto);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Ae2Client.init(modBus));
    }

    private static void attachStorage(AttachCapabilitiesEvent<BlockEntity> event) {
        if (event.getObject() instanceof TileSingularityMachine tile) {
            MachineStorage.Provider provider = new MachineStorage.Provider(tile);
            event.addCapability(AstralSingularity.rl("me_storage"), provider);
            event.addListener(provider::invalidate);
        }
    }

    private static final class CellHandler implements ICellHandler {

        @Override
        public boolean isCell(ItemStack stack) {
            return stack.getItem() instanceof SingularityCellItem;
        }

        @Nullable
        @Override
        public StorageCell getCellInventory(ItemStack stack, @Nullable ISaveProvider host) {
            return isCell(stack) ? new SingularityCellInventory(stack, host) : null;
        }
    }
}

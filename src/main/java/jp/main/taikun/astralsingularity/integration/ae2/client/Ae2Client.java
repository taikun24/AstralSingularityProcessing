package jp.main.taikun.astralsingularity.integration.ae2.client;

import appeng.api.client.StorageCellModels;
import appeng.items.storage.BasicStorageCell;
import jp.main.taikun.astralsingularity.integration.ae2.Ae2Compat;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

public final class Ae2Client {

    private Ae2Client() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() ->
                StorageCellModels.registerModel(Ae2Compat.SINGULARITY_CELL.get(), new ResourceLocation("ae2", "block/drive/cells/256k_item_cell"))));
        modBus.addListener((RegisterColorHandlersEvent.Item event) ->
                event.register(BasicStorageCell::getColor, Ae2Compat.SINGULARITY_CELL.get()));
    }
}

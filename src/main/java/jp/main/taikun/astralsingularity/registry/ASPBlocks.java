package jp.main.taikun.astralsingularity.registry;

import jp.main.taikun.astralsingularity.ASPLang;
import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.tile.TileSingularityCompressor;
import jp.main.taikun.astralsingularity.tile.TileSingularityExpander;
import mekanism.common.block.prefab.BlockTile.BlockTileModel;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.item.block.machine.ItemBlockMachine;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.resource.BlockResourceInfo;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraftforge.eventbus.api.IEventBus;

/** 圧縮機と展開機の、ブロック・ブロックエンティティ・画面の入れ物。 */
public final class ASPBlocks {

    private static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(AstralSingularity.MOD_ID);
    private static final TileEntityTypeDeferredRegister TILES = new TileEntityTypeDeferredRegister(AstralSingularity.MOD_ID);
    private static final ContainerTypeDeferredRegister CONTAINERS = new ContainerTypeDeferredRegister(AstralSingularity.MOD_ID);

    private static final ASPMachineType<TileSingularityCompressor> COMPRESSOR_TYPE = ASPMachineType.Builder
            .create(() -> ASPBlocks.COMPRESSOR_TILE, ASPLang.DESCRIPTION_COMPRESSOR)
            .withGui(() -> ASPBlocks.COMPRESSOR_CONTAINER)
            .build();
    private static final ASPMachineType<TileSingularityExpander> EXPANDER_TYPE = ASPMachineType.Builder
            .create(() -> ASPBlocks.EXPANDER_TILE, ASPLang.DESCRIPTION_EXPANDER)
            .withGui(() -> ASPBlocks.EXPANDER_CONTAINER)
            .build();

    public static final BlockRegistryObject<BlockTileModel<TileSingularityCompressor, ASPMachineType<TileSingularityCompressor>>, ItemBlockMachine>
            SINGULARITY_COMPRESSOR = machine("singularity_compressor", COMPRESSOR_TYPE);
    public static final BlockRegistryObject<BlockTileModel<TileSingularityExpander, ASPMachineType<TileSingularityExpander>>, ItemBlockMachine>
            SINGULARITY_EXPANDER = machine("singularity_expander", EXPANDER_TYPE);

    public static final TileEntityTypeRegistryObject<TileSingularityCompressor> COMPRESSOR_TILE = TILES.register(
            SINGULARITY_COMPRESSOR, TileSingularityCompressor::new, TileEntityMekanism::tickServer, TileEntityMekanism::tickClient);
    public static final TileEntityTypeRegistryObject<TileSingularityExpander> EXPANDER_TILE = TILES.register(
            SINGULARITY_EXPANDER, TileSingularityExpander::new, TileEntityMekanism::tickServer, TileEntityMekanism::tickClient);

    public static final ContainerTypeRegistryObject<MekanismTileContainer<TileSingularityCompressor>> COMPRESSOR_CONTAINER =
            CONTAINERS.register(SINGULARITY_COMPRESSOR, TileSingularityCompressor.class);
    public static final ContainerTypeRegistryObject<MekanismTileContainer<TileSingularityExpander>> EXPANDER_CONTAINER =
            CONTAINERS.register(SINGULARITY_EXPANDER, TileSingularityExpander.class);

    private ASPBlocks() {
    }

    private static <TILE extends TileEntityMekanism> BlockRegistryObject<BlockTileModel<TILE, ASPMachineType<TILE>>, ItemBlockMachine> machine(
            String name, ASPMachineType<TILE> type) {
        return BLOCKS.register(name,
                () -> new BlockTileModel<>(type, properties -> properties.mapColor(BlockResourceInfo.STEEL.getMapColor())),
                ItemBlockMachine::new);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        TILES.register(bus);
        CONTAINERS.register(bus);
    }
}

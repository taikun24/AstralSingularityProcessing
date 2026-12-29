package jp.main.taikun.astralsingularity.registry;

import mekanism.api.text.ILangEntry;
import mekanism.common.block.attribute.AttributeStateFacing;
import mekanism.common.block.attribute.Attributes;
import mekanism.common.content.blocktype.BlockTypeTile;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;

import java.util.function.Supplier;

/** Mekanism の Machine は説明文に MekanismLang しか渡せないので、必要な属性だけを自分で付ける。電力は使わない。 */
public class ASPMachineType<TILE extends TileEntityMekanism> extends BlockTypeTile<TILE> {

    public ASPMachineType(Supplier<TileEntityTypeRegistryObject<TILE>> tile, ILangEntry description) {
        super(tile, description);
        add(Attributes.ACTIVE_LIGHT, new AttributeStateFacing(), Attributes.INVENTORY, Attributes.SECURITY, Attributes.REDSTONE);
    }

    public static class Builder<TILE extends TileEntityMekanism>
            extends BlockTileBuilder<ASPMachineType<TILE>, TILE, Builder<TILE>> {

        protected Builder(ASPMachineType<TILE> holder) {
            super(holder);
        }

        public static <TILE extends TileEntityMekanism> Builder<TILE> create(
                Supplier<TileEntityTypeRegistryObject<TILE>> tile, ILangEntry description) {
            return new Builder<>(new ASPMachineType<>(tile, description));
        }
    }
}

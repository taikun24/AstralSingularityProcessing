package jp.main.taikun.astralsingularity.integration.ame;

import astral_mekanism.generalrecipe.GeneralRecipeType;
import astral_mekanism.generalrecipe.lookup.handler.IUnifiedRecipeLookUpHandler;
import mekanism.common.tile.base.TileEntityMekanism;
import net.minecraftforge.fml.ModList;

/**
 * Astral Mekanism &amp; Energistics の精錬機への対応。
 * アストラル粉砕機などは Mekanism のレシピ検索を使うので、ここに書かなくても動く。
 * 精錬機だけは AME 独自の検索 (GeneralRecipeType) を使う。
 */
public final class AmeCompat {

    public static final String MOD_ID = "astral_mekanism";

    private AmeCompat() {
    }

    public static boolean isSupported(TileEntityMekanism tile) {
        return ModList.get().isLoaded(MOD_ID) && Types.isSmelter(tile);
    }

    /** AME の型に触る部分。AME がないときに読み込まれないよう分けてある。 */
    private static final class Types {

        static boolean isSmelter(TileEntityMekanism tile) {
            return tile instanceof IUnifiedRecipeLookUpHandler<?> handler
                    && handler.getRecipeType() == GeneralRecipeType.SMELTING;
        }
    }
}

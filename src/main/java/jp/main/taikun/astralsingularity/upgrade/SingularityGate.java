package jp.main.taikun.astralsingularity.upgrade;

import mekanism.common.tile.base.TileEntityMekanism;

/**
 * Mekanism のスロットに実装させる。スロットは自分の機械を知らないので、
 * アップグレードのない機械が圧縮シンギュラリティを受け取らないよう、機械を覚えさせる。
 */
public interface SingularityGate {

    void astral_singularity$setOwner(TileEntityMekanism tile);
}

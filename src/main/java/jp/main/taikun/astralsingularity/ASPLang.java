package jp.main.taikun.astralsingularity;

import mekanism.api.text.ILangEntry;
import net.minecraft.Util;

public enum ASPLang implements ILangEntry {
    SINGULARITY_NAME("item", "singularity.named"),
    DESCRIPTION_COMPRESSOR("description", "singularity_compressor"),
    DESCRIPTION_EXPANDER("description", "singularity_expander"),
    CELL_AMOUNT("tooltip", "cell.amount"),
    CELL_SHOWN_AUTO("tooltip", "cell.shown.auto"),
    CELL_SHOWN("tooltip", "cell.shown"),
    CELL_SHOWN_NONE("tooltip", "cell.shown.none"),
    EMPTY("gui", "empty"),
    TIER_ITEM("gui", "tier_item"),
    TIER_COUNT("gui", "tier_count"),
    TARGET("gui", "target"),
    DUMP("gui", "dump"),
    DUMPING("gui", "dumping"),
    MINUS("gui", "minus"),
    PLUS("gui", "plus"),
    UPGRADE_PROCESSING("upgrade", "singularity_processing"),
    UPGRADE_PROCESSING_DESCRIPTION("upgrade", "singularity_processing.description");

    private final String key;

    ASPLang(String type, String path) {
        this.key = Util.makeDescriptionId(type, AstralSingularity.rl(path));
    }

    @Override
    public String getTranslationKey() {
        return key;
    }
}

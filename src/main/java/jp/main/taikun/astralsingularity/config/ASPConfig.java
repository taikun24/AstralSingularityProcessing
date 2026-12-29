package jp.main.taikun.astralsingularity.config;

import jp.main.taikun.astralsingularity.api.SingularityApi;
import net.minecraftforge.common.ForgeConfigSpec;

public final class ASPConfig {

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.IntValue MAX_TIER;
    private static final ForgeConfigSpec.DoubleValue ENERGY_MULTIPLIER;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        MAX_TIER = builder
                .comment("Highest tier that can be made. One tier holds 2,147,483,647 of the tier below.")
                .defineInRange("maxCompressionTier", SingularityApi.TIER_LIMIT, 1, SingularityApi.TIER_LIMIT);
        ENERGY_MULTIPLIER = builder
                .comment("Energy to process one singularity, relative to (energy per tick of the machine) x 2,147,483,647.",
                        "The amount does not depend on the tier. 0 makes singularity processing free.")
                .defineInRange("processingEnergyMultiplier", 1.0, 0.0, 1000.0);
        SPEC = builder.build();
    }

    private ASPConfig() {
    }

    public static int maxTier() {
        return MAX_TIER.get();
    }

    public static double energyMultiplier() {
        return ENERGY_MULTIPLIER.get();
    }
}

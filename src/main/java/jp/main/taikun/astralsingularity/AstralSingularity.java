package jp.main.taikun.astralsingularity;

import com.mojang.logging.LogUtils;
import jp.main.taikun.astralsingularity.config.ASPConfig;
import jp.main.taikun.astralsingularity.integration.ae2.Ae2Compat;
import jp.main.taikun.astralsingularity.network.ASPNetwork;
import jp.main.taikun.astralsingularity.registry.ASPBlocks;
import jp.main.taikun.astralsingularity.registry.ASPItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(AstralSingularity.MOD_ID)
public class AstralSingularity {

    public static final String MOD_ID = "astral_singularity";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AstralSingularity() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ASPBlocks.register(modBus);
        ASPItems.ITEMS.register(modBus);
        ASPItems.TABS.register(modBus);
        ASPNetwork.register();
        if (ModList.get().isLoaded("ae2")) {
            Ae2Compat.init(modBus);
        }
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ASPConfig.SPEC);
    }

    public static ResourceLocation rl(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}

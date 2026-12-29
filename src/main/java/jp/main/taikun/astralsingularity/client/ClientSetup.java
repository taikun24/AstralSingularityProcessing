package jp.main.taikun.astralsingularity.client;

import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.registry.ASPBlocks;
import jp.main.taikun.astralsingularity.tile.TileSingularityCompressor;
import jp.main.taikun.astralsingularity.tile.TileSingularityExpander;
import mekanism.client.ClientRegistrationUtil;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;

@Mod.EventBusSubscriber(modid = AstralSingularity.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    /** メニューの登録が済んだあとで画面を結びつける。 */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void registerScreens(RegisterEvent event) {
        event.register(Registries.MENU, helper -> {
            ClientRegistrationUtil.registerScreen(ASPBlocks.COMPRESSOR_CONTAINER,
                    (MenuScreens.ScreenConstructor<MekanismTileContainer<TileSingularityCompressor>, GuiSingularityMachine<TileSingularityCompressor>>) GuiSingularityMachine::new);
            ClientRegistrationUtil.registerScreen(ASPBlocks.EXPANDER_CONTAINER,
                    (MenuScreens.ScreenConstructor<MekanismTileContainer<TileSingularityExpander>, GuiSingularityMachine<TileSingularityExpander>>) GuiSingularityMachine::new);
        });
    }
}

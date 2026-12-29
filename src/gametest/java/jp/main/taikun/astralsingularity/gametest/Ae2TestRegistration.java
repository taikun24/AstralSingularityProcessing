package jp.main.taikun.astralsingularity.gametest;

import jp.main.taikun.astralsingularity.AstralSingularity;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** GameTestHolder を付けると AE2 がないときも読み込まれて落ちるので、あるときだけ登録する。 */
@Mod.EventBusSubscriber(modid = AstralSingularity.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Ae2TestRegistration {

    private Ae2TestRegistration() {
    }

    @SubscribeEvent
    public static void register(RegisterGameTestsEvent event) {
        if (ModList.get().isLoaded("ae2")) {
            event.register(Ae2Tests.class);
        }
        if (ModList.get().isLoaded("insaneae")) {
            event.register(InsaneAeTests.class);
        }
    }
}

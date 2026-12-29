package jp.main.taikun.astralsingularity.registry;

import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.item.SingularityItem;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import mekanism.common.item.ItemUpgrade;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ASPItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AstralSingularity.MOD_ID);

    public static final RegistryObject<SingularityItem> SINGULARITY = ITEMS.register("singularity",
            () -> new SingularityItem(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<ItemUpgrade> PROCESSING_UPGRADE = ITEMS.register("upgrade_singularity_processing",
            () -> new ItemUpgrade(ProcessingUpgrade.get(), new Item.Properties()));

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AstralSingularity.MOD_ID);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + AstralSingularity.MOD_ID))
            .icon(() -> SingularityApi.create(Items.IRON_INGOT, 1, 1))
            .displayItems((parameters, output) -> {
                output.accept(ASPBlocks.SINGULARITY_COMPRESSOR.getItemStack());
                output.accept(ASPBlocks.SINGULARITY_EXPANDER.getItemStack());
                output.accept(PROCESSING_UPGRADE.get());
                // 中身は何でも入るので、代表として鉄の原石だけ並べる。
                for (int tier = 1; tier <= Math.min(3, SingularityApi.maxTier()); tier++) {
                    output.accept(SingularityApi.create(Items.RAW_IRON, tier, 1));
                }
            })
            .build());

    private ASPItems() {
    }
}

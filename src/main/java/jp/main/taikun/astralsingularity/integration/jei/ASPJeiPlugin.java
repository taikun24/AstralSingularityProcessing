package jp.main.taikun.astralsingularity.integration.jei;

import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import jp.main.taikun.astralsingularity.registry.ASPItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

/** 中身と段が違うシンギュラリティを、別のアイテムとして扱わせる。 */
@JeiPlugin
public class ASPJeiPlugin implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return AstralSingularity.rl("jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ASPItems.SINGULARITY.get(), (stack, context) -> {
            SingularityContent content = SingularityApi.read(stack);
            return content == null ? IIngredientSubtypeInterpreter.NONE
                    : ForgeRegistries.ITEMS.getKey(content.item()) + "@" + content.tier();
        });
    }
}

package jp.main.taikun.astralsingularity.item;

import jp.main.taikun.astralsingularity.ASPLang;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import jp.main.taikun.astralsingularity.client.SingularityItemRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** 中身と段数は NBT で区別する。読み書きは {@link SingularityApi} から行う。 */
public class SingularityItem extends Item {

    private static final String[] ROMAN = {"0", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    public SingularityItem(Properties properties) {
        super(properties);
    }

    /** 10 段まではローマ数字、11 段からは普通の数字。 */
    public static String tierName(int tier) {
        return tier < ROMAN.length ? ROMAN[tier] : Integer.toString(tier);
    }

    @Override
    public Component getName(ItemStack stack) {
        SingularityContent content = SingularityApi.read(stack);
        if (content == null) {
            return super.getName(stack);
        }
        return ASPLang.SINGULARITY_NAME.translate(content.innerStack(1).getHoverName(), tierName(content.tier()));
    }

    /** Forge はこのメソッドをクライアントでだけ呼び出す。 */
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return SingularityItemRenderer.instance();
            }
        });
    }
}

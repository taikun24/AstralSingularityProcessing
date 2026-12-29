package jp.main.taikun.astralsingularity.mixin;

import jp.main.taikun.astralsingularity.registry.ASPItems;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import mekanism.api.Upgrade;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 元の switch は知らない種類で例外を投げる。 */
@Mixin(value = UpgradeUtils.class, remap = false)
public abstract class UpgradeUtilsMixin {

    @Inject(method = "getStack(Lmekanism/api/Upgrade;I)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private static void astral_singularity$getStack(Upgrade upgrade, int count, CallbackInfoReturnable<ItemStack> cir) {
        if (upgrade == ProcessingUpgrade.get()) {
            cir.setReturnValue(new ItemStack(ASPItems.PROCESSING_UPGRADE.get(), count));
        }
    }
}

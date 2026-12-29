package jp.main.taikun.astralsingularity.mixin;

import jp.main.taikun.astralsingularity.ASPLang;
import jp.main.taikun.astralsingularity.upgrade.ProcessingUpgrade;
import mekanism.api.Upgrade;
import mekanism.api.text.APILang;
import mekanism.api.text.EnumColor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;
import java.util.Map;

/** AME も同じ enum に種類を足すので、どちらが先に適用されても成り立つように末尾へ 1 つ足すだけにする。 */
@Mixin(value = Upgrade.class, remap = false)
public abstract class UpgradeMixin {

    @Shadow
    @Final
    @Mutable
    private static Upgrade[] $VALUES;

    @Shadow
    @Final
    @Mutable
    private static Upgrade[] UPGRADES;

    @Invoker("<init>")
    private static Upgrade astral_singularity$create(String enumName, int ordinal, String name, APILang langKey,
                                                     APILang descLangKey, int maxStack, EnumColor color) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void astral_singularity$addProcessing(CallbackInfo ci) {
        int ordinal = $VALUES.length;
        // APILang も enum で足せないため null を渡し、文言を返すメソッドの側で差し替える。
        Upgrade upgrade = astral_singularity$create("ASTRAL_SINGULARITY_PROCESSING", ordinal,
                ProcessingUpgrade.RAW_NAME, null, null, 1, EnumColor.PURPLE);
        Upgrade[] values = Arrays.copyOf($VALUES, ordinal + 1);
        values[ordinal] = upgrade;
        $VALUES = values;
        // Mixin は対象クラスの配列の clone() を処理できずに落ちる。
        UPGRADES = Arrays.copyOf(values, values.length);
        ProcessingUpgrade.set(upgrade);
    }

    @Inject(method = "getTranslationKey", at = @At("HEAD"), cancellable = true)
    private void astral_singularity$translationKey(CallbackInfoReturnable<String> cir) {
        if ((Object) this == ProcessingUpgrade.get()) {
            cir.setReturnValue(ASPLang.UPGRADE_PROCESSING.getTranslationKey());
        }
    }

    @Inject(method = "getDescription", at = @At("HEAD"), cancellable = true)
    private void astral_singularity$description(CallbackInfoReturnable<Component> cir) {
        if ((Object) this == ProcessingUpgrade.get()) {
            cir.setReturnValue(ASPLang.UPGRADE_PROCESSING_DESCRIPTION.translate());
        }
    }

    @ModifyVariable(method = "saveMap", at = @At("HEAD"), argsOnly = true)
    private static Map<Upgrade, Integer> astral_singularity$save(Map<Upgrade, Integer> upgrades,
                                                                Map<Upgrade, Integer> original, CompoundTag tag) {
        return ProcessingUpgrade.save(upgrades, tag);
    }

    @Inject(method = "buildMap", at = @At("RETURN"), cancellable = true)
    private static void astral_singularity$load(CompoundTag tag, CallbackInfoReturnable<Map<Upgrade, Integer>> cir) {
        Map<Upgrade, Integer> loaded = cir.getReturnValue();
        Map<Upgrade, Integer> result = ProcessingUpgrade.load(loaded, tag);
        if (result != loaded) {
            cir.setReturnValue(result);
        }
    }
}

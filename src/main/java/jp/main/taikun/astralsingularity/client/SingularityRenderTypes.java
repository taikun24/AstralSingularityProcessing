package jp.main.taikun.astralsingularity.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/** 圧縮シンギュラリティの描画設定。奥行きを書き込まないので、星は中身のアイテムを隠さない。 */
final class SingularityRenderTypes extends RenderStateShard {

    static final RenderType TINT = create("tint", TRANSLUCENT_TRANSPARENCY);
    static final RenderType GLOW = create("glow", LIGHTNING_TRANSPARENCY);

    private SingularityRenderTypes() {
        super("", () -> {
        }, () -> {
        });
    }

    private static RenderType create(String name, TransparencyStateShard transparency) {
        return RenderType.create("astral_singularity_" + name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.TRIANGLES, 1536,
                false, false, RenderType.CompositeState.builder()
                        .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
                        .setTransparencyState(transparency)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }
}

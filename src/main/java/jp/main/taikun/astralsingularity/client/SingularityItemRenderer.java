package jp.main.taikun.astralsingularity.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import jp.main.taikun.astralsingularity.api.SingularityApi;
import jp.main.taikun.astralsingularity.api.SingularityContent;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 中身のアイテムを中央に大きく描き、その後ろに白く輝く薄い星を描く。星の形は {@link StarMesh} で、どの軸で切っても断面が四芒星になる。
 * 視線に対して斜めの面ほど縁の色にし、外側に光のにじみ、頂点から伸びる筋、吸い込まれる光の粒を足す。
 */
public class SingularityItemRenderer extends BlockEntityWithoutLevelRenderer {

    private static final float RADIUS = 0.52F;
    private static final long TURN_MILLIS = 8000;
    /** 中身のアイテムの大きさと、その後ろの星の濃さ。 */
    private static final float CONTENT_SIZE = 0.8F;
    private static final float STAR_STRENGTH = 0.3F;
    private static final int PARTICLES = 16;
    private static final int DISC_SIDES = 12;

    /** 段ごとの色 {縁, にじみ}。4 段目以上は 3 段目と同じ。中心はどの段も白。 */
    private static final int[][] COLORS = {
            {0x5CE6FF, 0x3344FF},
            {0xFF8CF0, 0xC01CE0},
            {0xFFD84A, 0xFF6A10}
    };
    private static final int WHITE = 0xFFFFFF;

    /** アイテム欄は小さく、一度に何十個も並ぶので、分割の粗い方を使う。 */
    private static final StarMesh GUI_MESH = StarMesh.create(8);
    private static final StarMesh MESH = StarMesh.create(14);
    /** にじみは輪郭がぼけているので、粗くても角が見えない。 */
    private static final StarMesh GUI_HALO_MESH = StarMesh.create(6);
    private static final StarMesh HALO_MESH = StarMesh.create(10);

    private static SingularityItemRenderer instance;

    private SingularityItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static SingularityItemRenderer instance() {
        if (instance == null) {
            instance = new SingularityItemRenderer();
        }
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay) {
        SingularityContent content = SingularityApi.read(stack);
        int tier = content == null ? 1 : content.tier();
        int[] colors = COLORS[Math.min(tier, COLORS.length) - 1];
        boolean gui = context == ItemDisplayContext.GUI;
        long millis = Util.getMillis();
        float turn = millis % TURN_MILLIS / (float) TURN_MILLIS;

        pose.pushPose();
        // 呼び出し元が原点をモデルの角へずらしているので、中央へ戻す。
        pose.translate(0.5F, 0.5F, 0.5F);
        if (context == ItemDisplayContext.FIXED) {
            // 光が額縁の板に刺さらない位置まで手前に出す。
            pose.translate(0, 0, 0.35F);
        }
        Matrix4f facing = facingViewer(pose.last().pose());
        // 主役は中身のアイテムなので、星は後ろの薄い光にとどめる。
        float strength = content == null ? 1 : STAR_STRENGTH;

        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(12));
        pose.mulPose(Axis.XP.rotationDegrees(18));
        pose.mulPose(Axis.YP.rotationDegrees(360 * turn));
        Matrix4f outer = new Matrix4f(pose.last().pose());
        Matrix4f second = null;
        float secondRadius = RADIUS * (tier == 2 ? 0.66F : 0.84F);
        if (tier > 1) {
            // 2 段目からは、逆に回る小さい星を斜めに重ねて段の違いを形でも示す。
            pose.mulPose(Axis.YP.rotationDegrees(-720 * turn));
            pose.mulPose(Axis.ZP.rotationDegrees(45));
            second = pose.last().pose();
        }
        float pulse = 0.88F + 0.12F * Mth.sin(turn * Mth.TWO_PI * 3);

        if (context == ItemDisplayContext.FIXED && buffers instanceof MultiBufferSource.BufferSource source) {
            // 額縁の板は通常この後に描かれ、奥行きを持たないにじみを塗りつぶす。
            source.endBatch(Sheets.solidBlockSheet());
        }
        // 光は本体より先に描く。後から描くと、手前側の光が本体の白を染めてしまう。
        // 加算合成だけでは明るい背景で色が出ないので、普通の半透明も重ねる。
        Vector3f view = facing.transformDirection(new Vector3f(0, 0, 1)).normalize();
        StarMesh haloMesh = gui ? GUI_HALO_MESH : HALO_MESH;
        VertexConsumer tint = buffers.getBuffer(SingularityRenderTypes.TINT);
        disc(tint, facing, 0, 0, gui ? 0.6F : 0.85F, colors[1], 0.55F * strength * pulse);
        halo(tint, haloMesh, outer, view, RADIUS * 1.08F, 0.16F, colors[1], 0.5F * strength);
        halo(tint, haloMesh, outer, view, RADIUS * 1.02F, 0.09F, colors[0], strength);
        if (second != null) {
            halo(tint, haloMesh, second, view, secondRadius * 1.02F, 0.09F, colors[0], strength);
        }
        VertexConsumer glow = buffers.getBuffer(SingularityRenderTypes.GLOW);
        disc(glow, facing, 0, 0, gui ? 0.65F : 1.2F, colors[1], 0.6F * strength * pulse);
        rays(glow, facing, outer, colors, gui ? 1.35F : 2.1F, strength * pulse);

        StarMesh mesh = gui ? GUI_MESH : MESH;
        body(buffers, mesh, outer, view, RADIUS, colors[0], strength);
        if (second != null) {
            body(buffers, mesh, second, view, secondRadius, colors[0], strength);
        }

        // 中心の光を本体の外まであふれさせ、輪郭をやわらげる。
        glow = buffers.getBuffer(SingularityRenderTypes.GLOW);
        // 手前へ突き出た先端に隠れないよう、星の半径だけ視点側へ出す。
        disc(glow, new Matrix4f(facing).translate(0, 0, RADIUS), 0, 0, 0.42F, WHITE, 0.9F * strength * pulse);
        particles(glow, facing, colors[0], gui ? 6 : PARTICLES, millis);
        pose.popPose();

        if (content != null) {
            if (context != ItemDisplayContext.FIXED) {
                pose.last().pose().set(facing);
                facing.normalize3x3(pose.last().normal());
            }
            renderContent(content, pose, buffers, overlay);
        }
        pose.popPose();
    }

    /** 中央に大きく、暗い場所でも見える明るさで描く。 */
    private static void renderContent(SingularityContent content, PoseStack pose, MultiBufferSource buffers, int overlay) {
        // 奥行きをつぶし、隣の描画に刺さらないようにする。
        pose.scale(CONTENT_SIZE, CONTENT_SIZE, 0.05F);
        Minecraft mc = Minecraft.getInstance();
        mc.getItemRenderer().renderStatic(content.innerStack(1), ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT, overlay,
                pose, buffers, mc.level, 0);
    }

    /** 位置と大きさだけを残して回転を消し、z 軸を視点へ向ける。描いたものが常に正面を向く。 */
    private static Matrix4f facingViewer(Matrix4f pose) {
        float scale = pose.getScale(new Vector3f()).x;
        Vector3f center = pose.getTranslation(new Vector3f());
        Matrix4f facing = new Matrix4f().translation(center);
        if (RenderSystem.getProjectionMatrix().m33() != 0) {
            // 遠近のない画面 (GUI) では視線はどこでも z 軸に平行で、y 軸は下を向く。
            return facing.scale(scale, -scale, scale);
        }
        // それ以外では視点が原点にある。
        if (center.lengthSquared() > 1.0E-6F) {
            facing.rotate(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), center.negate().normalize()));
        }
        return facing.scale(scale);
    }

    private static void body(MultiBufferSource buffers, StarMesh mesh, Matrix4f matrix, Vector3f view, float radius, int rim, float alpha) {
        VertexConsumer buffer = buffers.getBuffer(SingularityRenderTypes.TINT);
        Vector3f at = new Vector3f();
        for (int i = 0; i < mesh.positions().length; i++) {
            Vector3f position = mesh.positions()[i];
            float white = toward(matrix, mesh.normals()[i], view, at) + 1.2F * (1 - position.length()) - 0.2F;
            matrix.transformPosition(position.mul(radius, at));
            vertex(buffer, at, mix(rim, WHITE, smooth(white / 0.42F)), alpha);
        }
    }

    /** 法線の向きに膨らませた星。輪郭に近いほど薄くするので、境目が見えない。 */
    private static void halo(VertexConsumer buffer, StarMesh mesh, Matrix4f matrix, Vector3f view, float radius, float spread, int color, float alpha) {
        Vector3f at = new Vector3f();
        for (int i = 0; i < mesh.positions().length; i++) {
            Vector3f normal = mesh.normals()[i];
            float toward = toward(matrix, normal, view, at);
            mesh.positions()[i].mul(radius, at).fma(spread, normal);
            matrix.transformPosition(at);
            vertex(buffer, at, color, alpha * toward * toward);
        }
    }

    /** 視線に正対する面で 1、輪郭で 0。 */
    private static float toward(Matrix4f matrix, Vector3f normal, Vector3f view, Vector3f work) {
        return Math.abs(matrix.transformDirection(normal, work).normalize().dot(view));
    }

    private static void rays(VertexConsumer buffer, Matrix4f facing, Matrix4f star, int[] colors, float reach, float pulse) {
        Matrix4f toFacing = facing.invert(new Matrix4f()).mul(star);
        for (int tip = 0; tip < 6; tip++) {
            Vector3f to = toFacing.transformDirection(new Vector3f().setComponent(tip % 3, tip < 3 ? 1 : -1));
            float length = Mth.sqrt(to.x * to.x + to.y * to.y);
            if (length < 0.05F) {
                continue;
            }
            float x = to.x * RADIUS;
            float y = to.y * RADIUS;
            ray(buffer, facing, x, y, reach, 0.11F, colors[1], length * pulse);
            ray(buffer, facing, x, y, reach, 0.03F, WHITE, 0.8F * length * pulse);
        }
    }

    /** 中心から頂点 (x, y) を通って reach 倍の所で消える筋。頂点の位置が一番明るい。 */
    private static void ray(VertexConsumer buffer, Matrix4f facing, float x, float y, float reach, float width, int color, float alpha) {
        float length = Mth.sqrt(x * x + y * y);
        float sideX = -y / length * width;
        float sideY = x / length * width;
        for (int side = -1; side <= 1; side += 2) {
            for (float end : new float[]{0, reach}) {
                point(buffer, facing, x * 0.95F, y * 0.95F, color, alpha);
                point(buffer, facing, x * 0.95F + sideX * side, y * 0.95F + sideY * side, color, 0);
                point(buffer, facing, x * end, y * end, color, 0);
            }
        }
    }

    private static void particles(VertexConsumer buffer, Matrix4f facing, int color, int count, long millis) {
        for (int i = 0; i < count; i++) {
            float seed = Mth.frac(i * 0.618034F);
            long period = 2600 + (long) (seed * 2400);
            float life = Mth.frac(millis % period / (float) period + Mth.frac(i * 0.7548777F));
            float angle = i * 2.399963F + life * 1.4F;
            float distance = Mth.lerp(life * life, 0.75F, 0.18F);
            float alpha = Mth.sin(life * Mth.PI);
            float size = 0.025F + 0.035F * Mth.frac(i * 0.381966F);
            float x = Mth.cos(angle) * distance;
            float y = Mth.sin(angle) * distance;
            disc(buffer, facing, x, y, size * 1.8F, color, alpha * 0.6F);
            disc(buffer, facing, x, y, size * 0.8F, WHITE, alpha);
        }
    }

    /** 中心が明るく、縁で消える円。 */
    private static void disc(VertexConsumer buffer, Matrix4f facing, float x, float y, float radius, int color, float alpha) {
        for (int i = 0; i < DISC_SIDES; i++) {
            float from = Mth.TWO_PI * i / DISC_SIDES;
            float to = Mth.TWO_PI * (i + 1) / DISC_SIDES;
            point(buffer, facing, x, y, color, alpha);
            point(buffer, facing, x + Mth.cos(from) * radius, y + Mth.sin(from) * radius, color, 0);
            point(buffer, facing, x + Mth.cos(to) * radius, y + Mth.sin(to) * radius, color, 0);
        }
    }

    private static void point(VertexConsumer buffer, Matrix4f facing, float x, float y, int color, float alpha) {
        vertex(buffer, facing.transformPosition(new Vector3f(x, y, 0)), color, alpha);
    }

    private static void vertex(VertexConsumer buffer, Vector3f at, int color, float alpha) {
        buffer.vertex(at.x, at.y, at.z)
                .color(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, (int) (255 * Mth.clamp(alpha, 0, 1)))
                .endVertex();
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static int mix(int from, int to, float t) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            result |= (int) Mth.lerp(t, from >> shift & 0xFF, to >> shift & 0xFF) << shift;
        }
        return result;
    }
}

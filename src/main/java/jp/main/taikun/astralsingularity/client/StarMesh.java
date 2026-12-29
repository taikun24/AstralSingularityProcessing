package jp.main.taikun.astralsingularity.client;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** 面が内側へなめらかにへこんだ八面体 |x|^p + |y|^p + |z|^p = 1。3 点ずつで 1 つの三角形になる。 */
record StarMesh(Vector3f[] positions, Vector3f[] normals) {

    /** 小さいほど深くへこむ。1 で平らな八面体になる。 */
    private static final float POWER = 0.66F;
    /** 稜線の丸み。0 だと稜線で法線が切り替わり、縁の色が途切れる。 */
    private static final float SOFTNESS = 0.1F;

    static StarMesh create(int divisions) {
        List<Vector3f> positions = new ArrayList<>();
        for (int octant = 0; octant < 8; octant++) {
            for (int i = 0; i < divisions; i++) {
                for (int j = 0; j < divisions - i; j++) {
                    add(positions, octant, divisions, i, j, i + 1, j, i, j + 1);
                    if (i + j < divisions - 1) {
                        add(positions, octant, divisions, i + 1, j, i + 1, j + 1, i, j + 1);
                    }
                }
            }
        }
        return new StarMesh(positions.toArray(Vector3f[]::new), positions.stream().map(StarMesh::normal).toArray(Vector3f[]::new));
    }

    private static void add(List<Vector3f> out, int octant, int divisions, int... corners) {
        for (int c = 0; c < corners.length; c += 2) {
            float u = corners[c] / (float) divisions;
            float v = corners[c + 1] / (float) divisions;
            out.add(new Vector3f(curve(u, octant & 1), curve(v, octant & 2), curve(Math.max(0, 1 - u - v), octant & 4)));
        }
    }

    private static float curve(float value, int negative) {
        float curved = (float) Math.pow(value, 1 / POWER);
        return negative == 0 ? curved : -curved;
    }

    private static Vector3f normal(Vector3f at) {
        return new Vector3f(slope(at.x), slope(at.y), slope(at.z)).normalize();
    }

    private static float slope(float value) {
        return value * (float) Math.pow(value * value + SOFTNESS * SOFTNESS, (POWER - 2) / 2);
    }
}

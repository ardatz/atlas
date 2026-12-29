package atlas.stage;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.nio.ByteBuffer;

/** Everything a picture of the menu world depends on, in the layout the shaders read. */
final class View {
    final Vector3f eye = new Vector3f();
    final Vector3f right = new Vector3f();
    final Vector3f up = new Vector3f();
    final Vector3f forward = new Vector3f();
    final Matrix4f viewProj = new Matrix4f();
    final Matrix4f sunMat = new Matrix4f();
    final Vector3f sunDir = new Vector3f();
    final Vector4f sunColor = new Vector4f();
    final Vector4f skyTop = new Vector4f();
    final Vector4f skyLow = new Vector4f();
    final Vector4f fog = new Vector4f();
    final Vector4f layer = new Vector4f();
    final Vector4f torch = new Vector4f();
    final Vector4f build = new Vector4f();
    final Vector4f post = new Vector4f();
    final Vector4f sunScreen = new Vector4f();
    float sun;
    float time;
    float near;
    boolean zeroToOne;

    private static void put(ByteBuffer b, float x, float y, float z, float w) {
        b.putFloat(x).putFloat(y).putFloat(z).putFloat(w);
    }

    private static void put(ByteBuffer b, Vector4f v) {
        put(b, v.x, v.y, v.z, v.w);
    }

    void write(ByteBuffer b, int height) {
        b.clear();
        viewProj.get(b);
        b.position(64);
        sunMat.get(b);
        b.position(128);
        put(b, eye.x, eye.y, eye.z, time);
        put(b, right.x, right.y, right.z, zeroToOne ? 1 : 0);
        put(b, up.x, up.y, up.z, 0);
        put(b, forward.x, forward.y, forward.z, near);
        put(b, sunDir.x, sunDir.y, sunDir.z, sun);
        put(b, sunColor);
        put(b, skyTop);
        put(b, skyLow);
        put(b, fog);
        put(b, layer);
        put(b, torch);
        build.w = height;
        put(b, build);
        put(b, post);
        put(b, sunScreen);
        b.flip();
    }
}

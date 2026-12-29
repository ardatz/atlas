package atlas.stage;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * A box of blocks, its light, and the mesh made from it. All of this runs on a background thread; only finished vertex
 * data reaches the render thread.
 */
final class Grid {
    static final int VERTEX_BYTES = 28;

    /** Texture coordinates of one sprite, read from the atlas on the render thread. */
    record Uv(float u0, float v0, float u1, float v1) {
    }

    /** Finished vertices of one column of the grid, with the box they fill. */
    record Part(ByteBuffer solid, ByteBuffer water, float x0, float y0, float z0, float x1, float y1, float z1) {
    }

    final int sx;
    final int sy;
    final int sz;
    private final byte[] cells;
    private byte[] sky;
    private byte[] glow;

    Grid(int sx, int sy, int sz) {
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.cells = new byte[sx * sy * sz];
    }

    private int at(int x, int y, int z) {
        return (y * sz + z) * sx + x;
    }

    boolean inside(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < sx && y < sy && z < sz;
    }

    Vox get(int x, int y, int z) {
        return inside(x, y, z) ? Vox.ALL[cells[at(x, y, z)]] : Vox.AIR;
    }

    void set(int x, int y, int z, Vox v) {
        if (inside(x, y, z)) {
            cells[at(x, y, z)] = (byte) v.ordinal();
        }
    }

    /** Only where nothing stands yet. */
    void put(int x, int y, int z, Vox v) {
        if (get(x, y, z) == Vox.AIR) {
            set(x, y, z, v);
        }
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, Vox v) {
        for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    set(x, y, z, v);
                }
            }
        }
    }

    int top(int x, int z) {
        for (int y = sy - 1; y >= 0; y--) {
            if (get(x, y, z).solid() && get(x, y, z).kind != 2) {
                return y;
            }
        }
        return 0;
    }

    boolean solid(int x, int y, int z) {
        return get(x, y, z).solid();
    }

    // ---- light -------------------------------------------------------------------------------------------------------

    void light() {
        sky = new byte[cells.length];
        glow = new byte[cells.length];
        int[] queue = new int[cells.length];
        int tail = 0;
        for (int z = 0; z < sz; z++) {
            for (int x = 0; x < sx; x++) {
                int level = 15;
                for (int y = sy - 1; y >= 0 && level > 0; y--) {
                    int i = at(x, y, z);
                    Vox v = Vox.ALL[cells[i]];
                    if (v.solid()) {
                        break;
                    }
                    if (v.kind == 3) {
                        level -= 2;
                    }
                    sky[i] = (byte) Math.max(0, level);
                    queue[tail++] = i;
                }
            }
        }
        flood(sky, queue, tail);
        tail = 0;
        for (int i = 0; i < cells.length; i++) {
            int l = Vox.ALL[cells[i]].light;
            if (l > 0) {
                glow[i] = (byte) l;
                queue[tail++] = i;
            }
        }
        flood(glow, queue, tail);
    }

    private void flood(byte[] light, int[] queue, int tail) {
        int head = 0;
        int count = tail;
        int capacity = queue.length;
        int layer = sx * sz;
        while (count > 0) {
            int i = queue[head];
            head = (head + 1) % capacity;
            count--;
            int next = light[i] - 1;
            if (next <= 0) {
                continue;
            }
            int x = i % sx;
            int z = i / sx % sz;
            int y = i / layer;
            for (int f = 0; f < 6; f++) {
                int nx = x + DX[f];
                int ny = y + DY[f];
                int nz = z + DZ[f];
                if (!inside(nx, ny, nz)) {
                    continue;
                }
                int n = at(nx, ny, nz);
                if (light[n] < next && !Vox.ALL[cells[n]].solid()) {
                    light[n] = (byte) next;
                    if (count < capacity) {
                        queue[(head + count) % capacity] = n;
                        count++;
                    }
                }
            }
        }
    }

    // ---- mesh --------------------------------------------------------------------------------------------------------

    // faces: up, down, north (-z), south (+z), west (-x), east (+x)
    private static final int[] DX = {0, 0, 0, 0, -1, 1};
    private static final int[] DY = {1, -1, 0, 0, 0, 0};
    private static final int[] DZ = {0, 0, -1, 1, 0, 0};
    // corners as x, y, z bits, in the order top left, bottom left, bottom right, top right as seen from outside
    private static final int[][] CORNERS = {
            {0b010, 0b110, 0b111, 0b011},
            {0b100, 0b000, 0b001, 0b101},
            {0b011, 0b001, 0b000, 0b010},
            {0b110, 0b100, 0b101, 0b111},
            {0b010, 0b000, 0b100, 0b110},
            {0b111, 0b101, 0b001, 0b011},
    };

    static int bitX(int c) {
        return c & 1;
    }

    static int bitY(int c) {
        return c >> 1 & 1;
    }

    static int bitZ(int c) {
        return c >> 2 & 1;
    }

    private static final class Out {
        ByteBuffer b = ByteBuffer.allocateDirect(1 << 16).order(ByteOrder.nativeOrder());

        void vertex(float x, float y, float z, float u, float v, int tint, int cut, int block, int sky, int ao, int flags) {
            if (b.remaining() < VERTEX_BYTES) {
                ByteBuffer n = ByteBuffer.allocateDirect(b.capacity() * 2).order(ByteOrder.nativeOrder());
                n.put(b.flip());
                b = n;
            }
            b.putFloat(x).putFloat(y).putFloat(z).putFloat(u).putFloat(v);
            b.put((byte) (tint >> 16)).put((byte) (tint >> 8)).put((byte) tint).put((byte) cut);
            b.put((byte) block).put((byte) sky).put((byte) ao).put((byte) flags);
        }

        ByteBuffer done() {
            return b.flip();
        }
    }

    /** Meshes the grid in columns of the given size; positions are relative to (ox, oy, oz). */
    List<Part> mesh(Map<String, Uv> uvs, int column, float ox, float oy, float oz) {
        List<Part> parts = new ArrayList<>();
        for (int cz = 0; cz < sz; cz += column) {
            for (int cx = 0; cx < sx; cx += column) {
                Out solid = new Out();
                Out water = new Out();
                int low = sy;
                int high = 0;
                int x1 = Math.min(sx, cx + column);
                int z1 = Math.min(sz, cz + column);
                for (int y = 0; y < sy; y++) {
                    for (int z = cz; z < z1; z++) {
                        for (int x = cx; x < x1; x++) {
                            Vox v = Vox.ALL[cells[at(x, y, z)]];
                            if (v == Vox.AIR) {
                                continue;
                            }
                            low = Math.min(low, y);
                            high = Math.max(high, y + 1);
                            if (v.plant()) {
                                plant(solid, uvs, v, x, y, z, ox, oy, oz);
                            } else {
                                block(v.kind == 3 ? water : solid, uvs, v, x, y, z, ox, oy, oz);
                            }
                        }
                    }
                }
                if (solid.b.position() > 0 || water.b.position() > 0) {
                    parts.add(new Part(solid.done(), water.done(), cx - ox, low - oy, cz - oz, x1 - ox, high - oy, z1 - oz));
                }
            }
        }
        return parts;
    }

    private void block(Out out, Map<String, Uv> uvs, Vox v, int x, int y, int z, float ox, float oy, float oz) {
        for (int f = 0; f < 6; f++) {
            int nx = x + DX[f];
            int ny = y + DY[f];
            int nz = z + DZ[f];
            Vox n = get(nx, ny, nz);
            if (n.solid() || n == v || v.kind == 3 && f != 0) {
                continue;
            }
            Uv uv = uvs.get(f == 0 ? v.top : f == 1 ? v.bottom : v.side);
            int tint = v == Vox.GRASS && f != 0 ? 0xFFFFFF : v.tint;
            int kind = v.kind == 3 ? 2 : v.kind == 4 ? 3 : v.kind == 2 ? 1 : 0;
            int[] c = CORNERS[f];
            int[] block = new int[4];
            int[] skies = new int[4];
            int[] ao = new int[4];
            for (int i = 0; i < 4; i++) {
                shade(nx, ny, nz, f, c[i], block, skies, ao, i);
            }
            // split along the brighter diagonal, or the shade in a corner runs the wrong way
            int first = ao[0] + ao[2] >= ao[1] + ao[3] ? 0 : 1;
            for (int k = 0; k < 4; k++) {
                int i = (k + first) & 3;
                float px = x + bitX(c[i]) - ox;
                float py = y + bitY(c[i]) - oy - (v.kind == 3 ? 0.14f : 0.0f);
                float pz = z + bitZ(c[i]) - oz;
                float u = i == 0 || i == 1 ? uv.u0 : uv.u1;
                float w = i == 0 || i == 3 ? uv.v0 : uv.v1;
                out.vertex(px, py, pz, u, w, tint, v.kind == 2 ? 0 : 255, block[i], skies[i], ao[i],
                        f | c[i] << 3 | kind << 6);
            }
        }
    }

    private void shade(int x, int y, int z, int f, int corner, int[] block, int[] skies, int[] ao, int i) {
        int a = f < 2 ? 0 : 1;
        // the two directions along the face
        int ux = 0;
        int uy = 0;
        int uz = 0;
        int wx = 0;
        int wy = 0;
        int wz = 0;
        int cx = bitX(corner) * 2 - 1;
        int cy = bitY(corner) * 2 - 1;
        int cz = bitZ(corner) * 2 - 1;
        if (a == 0) {
            ux = cx;
            wz = cz;
        } else if (f < 4) {
            ux = cx;
            wy = cy;
        } else {
            uz = cz;
            wy = cy;
        }
        boolean s1 = solid(x + ux, y + uy, z + uz);
        boolean s2 = solid(x + wx, y + wy, z + wz);
        boolean s3 = solid(x + ux + wx, y + uy + wy, z + uz + wz);
        int open = s1 && s2 ? 0 : 3 - (s1 ? 1 : 0) - (s2 ? 1 : 0) - (s3 ? 1 : 0);
        ao[i] = 105 + open * 50;
        int bl = 0;
        int sk = 0;
        int count = 0;
        for (int k = 0; k < 4; k++) {
            int px = x + (k & 1) * ux + (k >> 1) * wx;
            int py = y + (k & 1) * uy + (k >> 1) * wy;
            int pz = z + (k & 1) * uz + (k >> 1) * wz;
            if (!inside(px, py, pz)) {
                sk += 15;
                count++;
            } else if (!solid(px, py, pz) && !(k == 3 && s1 && s2)) {
                int n = at(px, py, pz);
                bl += glow[n];
                sk += sky[n];
                count++;
            }
        }
        if (count > 0) {
            bl = bl * 17 / count;
            sk = sk * 17 / count;
        }
        block[i] = Math.min(255, Math.max(bl, get(x - DX[f], y - DY[f], z - DZ[f]).light * 17));
        skies[i] = Math.min(255, sk);
    }

    private void plant(Out out, Map<String, Uv> uvs, Vox v, int x, int y, int z, float ox, float oy, float oz) {
        Uv uv = uvs.get(v.top);
        int n = at(x, y, z);
        int bl = Math.max(glow[n], v.light) * 17;
        int sk = sky[n] * 17;
        int kind = v.kind == 5 ? 3 : 1;
        float jx = v == Vox.TORCH || v == Vox.FIRE ? 0 : (((x * 73 + z * 31) & 7) - 3.5f) * 0.05f;
        float jz = v == Vox.TORCH || v == Vox.FIRE ? 0 : (((x * 17 + z * 89) & 7) - 3.5f) * 0.05f;
        for (int k = 0; k < 4; k++) {
            boolean flip = (k & 1) == 1;
            boolean cross = (k & 2) == 2;
            for (int j = 0; j < 4; j++) {
                int i = flip ? 3 - j : j;
                int right = i >= 2 ? 1 : 0;
                int up = i == 0 || i == 3 ? 1 : 0;
                int bx = right;
                int bz = cross ? 1 - right : right;
                int corner = bx | up << 1 | bz << 2;
                out.vertex(x + 0.08f + bx * 0.84f + jx - ox, y + up - oy, z + 0.08f + bz * 0.84f + jz - oz,
                        right == 0 ? uv.u0 : uv.u1, up == 1 ? uv.v0 : uv.v1, v.tint, 255, bl, sk, up == 1 ? 255 : 170,
                        corner << 3 | kind << 6);
            }
        }
    }

    /** First solid block along a ray: distance and position, or null. */
    float[] ray(float ox, float oy, float oz, float dx, float dy, float dz, float max) {
        int x = (int) Math.floor(ox);
        int y = (int) Math.floor(oy);
        int z = (int) Math.floor(oz);
        int stepX = dx > 0 ? 1 : -1;
        int stepY = dy > 0 ? 1 : -1;
        int stepZ = dz > 0 ? 1 : -1;
        float tx = dx == 0 ? Float.MAX_VALUE : ((dx > 0 ? x + 1 : x) - ox) / dx;
        float ty = dy == 0 ? Float.MAX_VALUE : ((dy > 0 ? y + 1 : y) - oy) / dy;
        float tz = dz == 0 ? Float.MAX_VALUE : ((dz > 0 ? z + 1 : z) - oz) / dz;
        float ax = dx == 0 ? Float.MAX_VALUE : Math.abs(1 / dx);
        float ay = dy == 0 ? Float.MAX_VALUE : Math.abs(1 / dy);
        float az = dz == 0 ? Float.MAX_VALUE : Math.abs(1 / dz);
        float t = 0;
        while (t < max) {
            Vox v = get(x, y, z);
            if (t > 0.5f && (v.solid() || v.kind == 3)) {
                return new float[]{t, ox + dx * t, oy + dy * t, oz + dz * t};
            }
            if (tx < ty && tx < tz) {
                t = tx;
                tx += ax;
                x += stepX;
            } else if (ty < tz) {
                t = ty;
                ty += ay;
                y += stepY;
            } else {
                t = tz;
                tz += az;
                z += stepZ;
            }
        }
        return null;
    }

    Grid fill(Vox v) {
        Arrays.fill(cells, (byte) v.ordinal());
        return this;
    }
}

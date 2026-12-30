package atlas.stage;

/** Builds the menu world: a lake valley, the portal terrace on its dark side, and the forge under the mountain. */
final class Land {
    static final int X = 176;
    static final int Y = 88;
    static final int Z = 160;
    static final int WATER = 22;

    private final Grid g = new Grid(X, Y, Z);

    private static float hash(int x, int z, int s) {
        int n = x * 374761393 + z * 668265263 + s * 1274126177;
        n = (n ^ n >>> 13) * 1274126177;
        return ((n ^ n >>> 16) & 0xFFFFFF) / 16777215.0f;
    }

    static float noise(float x, float z, int s) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        float fx = x - ix;
        float fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        float a = hash(ix, iz, s) + (hash(ix + 1, iz, s) - hash(ix, iz, s)) * fx;
        float b = hash(ix, iz + 1, s) + (hash(ix + 1, iz + 1, s) - hash(ix, iz + 1, s)) * fx;
        return a + (b - a) * fz;
    }

    private static float fbm(float x, float z, int s) {
        return noise(x, z, s) * 0.55f + noise(x * 2.1f, z * 2.1f, s + 1) * 0.28f + noise(x * 4.3f, z * 4.3f, s + 2) * 0.17f;
    }

    private static float smooth(float a, float b, float v) {
        float t = Math.clamp((v - a) / (b - a), 0.0f, 1.0f);
        return t * t * (3 - 2 * t);
    }

    private static float height(int x, int z) {
        // the lake lies in the middle, the land rises towards every edge and most to the north
        float dx = (x - 84) / 50.0f;
        float dz = (z - 100) / 26.0f;
        float lake = (float) Math.sqrt(dx * dx + dz * dz) + (fbm(x * 0.05f, z * 0.05f, 11) - 0.5f) * 0.7f;
        float h = WATER - 6 + smooth(0.55f, 1.25f, lake) * 11;
        float north = smooth(80, 20, z);
        float ridge = 1.0f - Math.abs(fbm(x * 0.035f, z * 0.035f, 5) - 0.5f) * 3.2f;
        h += north * (14 + 34 * Math.max(0, ridge) * (0.6f + 0.6f * fbm(x * 0.02f, z * 0.02f, 21)));
        h += smooth(34, 2, x) * 26 * (0.6f + fbm(x * 0.06f, z * 0.06f, 7) * 0.7f);
        h += smooth(146, 172, x) * 24 * (0.5f + fbm(x * 0.06f, z * 0.06f, 9) * 0.8f);
        h += (fbm(x * 0.09f, z * 0.09f, 3) - 0.5f) * 5 * smooth(0.8f, 1.4f, lake);
        // the ledge the camera of the title stands on
        float ledge = 1.0f - smooth(8, 17, (float) Math.hypot((x - 88) * 0.55f, z - 138));
        h += (30 - h) * ledge;
        return h;
    }

    Grid build() {
        int[][] top = new int[X][Z];
        for (int x = 0; x < X; x++) {
            for (int z = 0; z < Z; z++) {
                int h = Math.clamp((int) height(x, z), 6, Y - 14);
                top[x][z] = h;
            }
        }
        for (int x = 0; x < X; x++) {
            for (int z = 0; z < Z; z++) {
                int h = top[x][z];
                int slope = 0;
                if (x > 0 && z > 0 && x < X - 1 && z < Z - 1) {
                    slope = Math.max(Math.max(Math.abs(top[x - 1][z] - h), Math.abs(top[x + 1][z] - h)),
                            Math.max(Math.abs(top[x][z - 1] - h), Math.abs(top[x][z + 1] - h)));
                }
                boolean rock = slope >= 3 || h > 48 + noise(x * 0.1f, z * 0.1f, 30) * 8;
                for (int y = 0; y <= h; y++) {
                    Vox v = y < h - 3 ? y < 16 ? Vox.DEEP : Vox.STONE : rock ? stone(x, y, z) : y == h ? Vox.GRASS : Vox.DIRT;
                    g.set(x, y, z, v);
                }
                if (h <= WATER + 1 && !rock) {
                    Vox shore = noise(x * 0.12f, z * 0.12f, 40) > 0.45f ? Vox.SAND : Vox.GRAVEL;
                    g.set(x, h, z, shore);
                    g.set(x, h - 1, z, shore);
                }
                if (rock && slope < 5 && h > 56) {
                    g.set(x, h, z, Vox.SNOW);
                }
                for (int y = h + 1; y <= WATER; y++) {
                    g.set(x, y, z, Vox.WATER);
                }
            }
        }
        ridge();
        waterfall();
        forge();
        terrace();
        cabin(118, 116);
        dock();
        camp();
        growth();
        return g;
    }

    private static Vox stone(int x, int y, int z) {
        float n = noise(x * 0.18f, (z + y * 1.7f) * 0.18f, 50);
        return n > 0.66f ? Vox.ANDESITE : n < 0.22f ? Vox.TUFF : Vox.STONE;
    }

    /** The shelf of rock the name stands on. */
    private void ridge() {
        for (int x = 74; x <= 126; x++) {
            for (int z = 66; z <= 78; z++) {
                float edge = Math.min(Math.min(x - 74, 126 - x), Math.min(z - 66, 78 - z)) + noise(x * 0.3f, z * 0.3f, 60) * 3;
                int h = 33 - (edge < 2 ? 5 : edge < 3.5f ? 1 : 0);
                for (int y = 10; y < h; y++) {
                    if (!g.solid(x, y, z)) {
                        g.set(x, y, z, stone(x, y, z));
                    }
                }
                for (int y = h; y < Y; y++) {
                    g.set(x, y, z, Vox.AIR);
                }
                g.set(x, h - 1, z, Vox.GRASS);
                g.set(x, h - 2, z, Vox.DIRT);
            }
        }
    }

    private void waterfall() {
        for (int x = 64; x <= 67; x++) {
            int top = g.top(x, 72);
            for (int z = 60; z <= 90; z++) {
                int h = g.top(x, z);
                if (z < 74) {
                    g.set(x, h, z, Vox.WATER);
                    top = h;
                } else if (h < top) {
                    g.set(x, top, z, Vox.WATER);
                    for (int y = h; y < top; y++) {
                        g.set(x, y, z, Vox.WATER);
                    }
                    break;
                }
            }
        }
    }

    /** The forge: a hall under the western mountain, lit by lava, where the settings are kept. */
    private void forge() {
        int cx = 40;
        int cz = 34;
        for (int x = 14; x <= 66; x++) {
            for (int z = 12; z <= 62; z++) {
                float d = (float) Math.hypot((x - cx) / 24.0f, (z - cz - 3) / 24.0f) + (noise(x * 0.16f, z * 0.16f, 70) - 0.5f) * 0.22f;
                if (d > 1.0f) {
                    continue;
                }
                int roof = 7 + (int) (17 * Math.sqrt(1 - d * d) + noise(x * 0.3f, z * 0.3f, 71) * 3);
                for (int y = 4; y <= roof; y++) {
                    g.set(x, y, z, Vox.AIR);
                }
                boolean lava = d > 0.72f && noise(x * 0.12f, z * 0.12f, 72) > 0.42f;
                g.set(x, 2, z, Vox.DEEP);
                g.set(x, 3, z, lava ? Vox.LAVA : d > 0.66f ? noise(x * 0.5f, z * 0.5f, 73) > 0.6f ? Vox.MAGMA : Vox.TUFF
                        : (x + z) % 7 == 0 || (x - z) % 7 == 0 ? Vox.DEEP_POLISH : Vox.DEEP_TILE);
                if (d > 0.8f && !lava && hash(x, z, 74) > 0.93f) {
                    int h = 1 + (int) (hash(x, z, 75) * 5);
                    for (int y = 4; y < 4 + h; y++) {
                        g.set(x, y, z, Vox.BASALT);
                    }
                    g.set(x, 4 + h, z, Vox.CLUSTER);
                } else if (d < 0.85f && hash(x, z, 76) > 0.965f) {
                    int h = 1 + (int) (hash(x, z, 77) * 4);
                    for (int y = roof; y > roof - h; y--) {
                        g.set(x, y, z, Vox.BASALT);
                    }
                }
            }
        }
        // two falls of lava, and lamps on pillars
        for (int[] p : new int[][]{{24, 18}, {57, 20}}) {
            for (int y = 3; y < 26; y++) {
                g.set(p[0], y, p[1], Vox.LAVA);
                g.set(p[0] + 1, y, p[1], Vox.LAVA);
            }
        }
        for (int[] p : new int[][]{{24, 40}, {56, 40}, {30, 20}, {50, 20}}) {
            for (int y = 4; y < 11; y++) {
                g.set(p[0], y, p[1], y == 4 || y == 10 ? Vox.DEEP_POLISH : Vox.DEEP_BRICK);
            }
            g.set(p[0], 11, p[1], Vox.SHROOM);
        }
    }

    /** The dark eastern shore: warped ground and a broken stair of blackstone in front of the portals. */
    private void terrace() {
        int cx = 140;
        int cz = 40;
        for (int x = 108; x < X - 2; x++) {
            for (int z = 8; z <= 76; z++) {
                float d = (float) Math.hypot((x - cx) / 28.0f, (z - cz) / 30.0f) + (noise(x * 0.14f, z * 0.14f, 80) - 0.5f) * 0.3f;
                if (d > 1.0f) {
                    continue;
                }
                int floor = z < 30 ? 33 : z < 34 ? 33 - (z - 29) / 2 : 31;
                int h = (int) (floor + smooth(0.72f, 1.0f, d) * 12 * (z > 50 ? 0.0f : 1.0f));
                for (int y = h + 1; y < Y; y++) {
                    g.set(x, y, z, Vox.AIR);
                }
                for (int y = h; y > h - 5; y--) {
                    g.set(x, y, z, y == h ? Vox.WARPED : Vox.BLACK);
                }
                for (int y = h - 5; y > 4 && !g.solid(x, y, z); y--) {
                    g.set(x, y, z, Vox.BLACK);
                }
                if (d < 0.7f && (z < 36 || Math.abs(x - cx) < 5)) {
                    float n = hash(x, z, 81);
                    g.set(x, h, z, n > 0.97f ? Vox.GILDED : n > 0.9f ? Vox.CRYING : Vox.BLACK_BRICK);
                } else if (hash(x, z, 82) > 0.86f) {
                    g.set(x, h + 1, z, Vox.ROOTS);
                }
                if (d > 0.62f && d < 0.95f && hash(x, z, 83) > 0.988f) {
                    fungus(x, h + 1, z);
                }
            }
        }
    }

    private void fungus(int x, int y, int z) {
        int h = 6 + (int) (hash(x, z, 84) * 7);
        for (int i = 0; i < h; i++) {
            g.set(x, y + i, z, Vox.WARPED_STEM);
        }
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                int r = Math.max(Math.abs(a), Math.abs(b));
                if (Math.abs(a) + Math.abs(b) < 6) {
                    int cy = y + h - (r == 3 ? 1 : 0);
                    g.put(x + a, cy, z + b, hash(x + a, z + b, 85) > 0.93f ? Vox.SHROOM : Vox.WARPED_CAP);
                    if (r < 2) {
                        g.put(x + a, cy + 1, z + b, Vox.WARPED_CAP);
                    }
                    if (r == 3 && hash(x + a, z + b, 86) > 0.5f) {
                        g.put(x + a, cy - 1, z + b, Vox.WARPED_CAP);
                    }
                }
            }
        }
    }

    private void cabin(int x, int z) {
        int y = 0;
        for (int a = 0; a < 9; a++) {
            for (int b = 0; b < 8; b++) {
                y = Math.max(y, g.top(x + a, z + b));
            }
        }
        y = Math.max(y, WATER + 2);
        for (int a = -1; a <= 9; a++) {
            for (int b = -1; b <= 8; b++) {
                for (int k = y + 1; k < y + 14; k++) {
                    g.set(x + a, k, z + b, Vox.AIR);
                }
                for (int k = y; k > 6 && (k == y || !g.solid(x + a, k, z + b)); k--) {
                    g.set(x + a, k, z + b, Vox.COBBLE);
                }
            }
        }
        for (int a = 0; a <= 8; a++) {
            for (int b = 0; b <= 7; b++) {
                boolean wall = a == 0 || b == 0 || a == 8 || b == 7;
                boolean post = (a == 0 || a == 8) && (b == 0 || b == 7);
                for (int k = 1; k <= 4; k++) {
                    if (post) {
                        g.set(x + a, y + k, z + b, Vox.SPRUCE_LOG);
                    } else if (wall) {
                        boolean window = k == 2 || k == 3;
                        boolean opening = window && (a == 2 || a == 3 || a == 5 || a == 6 || b == 3 || b == 4);
                        g.set(x + a, y + k, z + b, opening ? Vox.GLASS : k == 1 ? Vox.COBBLE : Vox.PLANKS);
                    }
                }
            }
        }
        g.set(x + 4, y + 3, z + 4, Vox.GLOW);
        for (int i = 0; i <= 5; i++) {
            for (int a = -1; a <= 9; a++) {
                g.set(x + a, y + 4 + i, z - 1 + i, Vox.DARK_PLANKS);
                g.set(x + a, y + 4 + i, z + 8 - i, Vox.DARK_PLANKS);
                if (a == 0 || a == 8) {
                    for (int b = i; b <= 7 - i; b++) {
                        g.put(x + a, y + 4 + i, z + b, Vox.PLANKS);
                    }
                }
            }
        }
        for (int k = 5; k < 12; k++) {
            g.set(x + 7, y + k, z + 2, Vox.COBBLE);
        }
    }

    private void dock() {
        for (int x = 104; x <= 118; x++) {
            for (int z = 119; z <= 121; z++) {
                if (!g.solid(x, WATER + 1, z)) {
                    g.set(x, WATER + 1, z, Vox.SPRUCE_PLANKS);
                }
            }
            if (x % 4 == 0) {
                for (int y = WATER + 1; y > 10 && !g.get(x, y, 122).solid(); y--) {
                    g.set(x, y, 122, Vox.SPRUCE_LOG);
                }
                g.set(x, WATER + 2, 122, Vox.SPRUCE_LOG);
                if (x % 8 == 0) {
                    g.set(x, WATER + 3, 122, Vox.LANTERN);
                }
            }
        }
    }

    /** The fire on the ledge in front of the title. */
    private void camp() {
        int x = 95;
        int z = 131;
        int y = g.top(x, z);
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                if (Math.hypot(a, b) < 3.3) {
                    int h = g.top(x + a, z + b);
                    if (Math.abs(h - y) < 2 && hash(a, b, 90) > 0.35f) {
                        g.set(x + a, h, z + b, hash(a, b, 91) > 0.6f ? Vox.COBBLE : Vox.PATH);
                    }
                }
            }
        }
        g.set(x, y, z, Vox.CAMPFIRE);
        g.set(x, y + 1, z, Vox.FIRE);
        for (int[] p : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
            g.set(x + p[0], g.top(x + p[0], z + p[1]), z + p[1], Vox.COBBLE);
        }
        for (int a = 0; a < 3; a++) {
            g.set(x + 3, g.top(x + 3, z + 1) + (a == 0 ? 1 : 0), z - 1 + a, Vox.SPRUCE_LOG);
        }
    }

    private void growth() {
        for (int x = 4; x < X - 4; x++) {
            for (int z = 4; z < Z - 4; z++) {
                int h = g.top(x, z);
                if (g.get(x, h, z) != Vox.GRASS || g.get(x, h + 1, z) != Vox.AIR) {
                    continue;
                }
                boolean name = x > 72 && x < 128 && z > 62 && z < 82;
                boolean ledge = Math.hypot((x - 90) * 0.6, z - 138) < 13 || x > 82 && x < 116 && z > 122;
                float forest = noise(x * 0.05f, z * 0.05f, 100);
                float r = hash(x, z, 101);
                if (!name && !ledge && r > 0.985f - forest * 0.035f) {
                    tree(x, h + 1, z, h > 36 ? 1 : noise(x * 0.04f, z * 0.04f, 102) > 0.62f ? 2 : hash(x, z, 103) > 0.9f ? 3 : 0);
                } else if (r > 0.55f && r < 0.86f) {
                    float f = noise(x * 0.16f, z * 0.16f, 104);
                    g.set(x, h + 1, z, r > 0.80f && f > 0.55f ? f > 0.8f ? Vox.CORN : f > 0.68f ? Vox.TULIP : Vox.DAISY
                            : r > 0.83f ? Vox.FERN : Vox.TALL);
                }
            }
        }
        for (int x = 40; x < 130; x++) {
            for (int z = 80; z < 134; z++) {
                int h = g.top(x, z);
                if (h == WATER && hash(x, z, 105) > 0.7f && g.get(x, h + 1, z) == Vox.AIR && noise(x * 0.1f, z * 0.1f, 106) > 0.5f) {
                    int n = 1 + (int) (hash(x, z, 107) * 3);
                    for (int i = 1; i <= n; i++) {
                        g.set(x, h + i, z, Vox.REED);
                    }
                }
            }
        }
    }

    private void tree(int x, int y, int z, int type) {
        if (type == 1) {
            int h = 8 + (int) (hash(x, z, 110) * 6);
            for (int i = 0; i < h; i++) {
                g.set(x, y + i, z, Vox.SPRUCE_LOG);
            }
            for (int i = 2; i <= h + 1; i++) {
                float r = i > h ? 0.4f : (h + 1 - i) * 0.42f * ((i & 1) == 0 ? 1.0f : 0.62f) + 0.4f;
                r = Math.min(r, 3.2f);
                disc(x, y + i, z, r, Vox.SPRUCE_LEAF);
            }
            return;
        }
        Vox log = type == 2 ? Vox.BIRCH_LOG : Vox.OAK_LOG;
        Vox leaf = type == 2 ? Vox.BIRCH_LEAF : type == 3 ? Vox.CHERRY_LEAF : Vox.OAK_LEAF;
        int h = 4 + (int) (hash(x, z, 111) * 3);
        for (int i = 0; i < h; i++) {
            g.set(x, y + i, z, log);
        }
        disc(x, y + h - 2, z, 2.4f, leaf);
        disc(x, y + h - 1, z, 2.7f, leaf);
        disc(x, y + h, z, 1.9f, leaf);
        disc(x, y + h + 1, z, 1.1f, leaf);
    }

    private void disc(int x, int y, int z, float r, Vox v) {
        int n = (int) Math.ceil(r);
        for (int a = -n; a <= n; a++) {
            for (int b = -n; b <= n; b++) {
                if (a * a + b * b <= r * r + hash(x + a, z + b, y) * 1.5f - 0.5f) {
                    g.put(x + a, y, z + b, v);
                }
            }
        }
    }

    // ---- things that move by themselves ------------------------------------------------------------------------------

    private static final String[][] LETTERS = {
            {".####.", "######", "##..##", "##..##", "######", "######", "##..##", "##..##", "##..##"},
            {"######", "######", "..##..", "..##..", "..##..", "..##..", "..##..", "..##..", "..##.."},
            {"##....", "##....", "##....", "##....", "##....", "##....", "##....", "######", "######"},
            {".####.", "######", "##..##", "##..##", "######", "######", "##..##", "##..##", "##..##"},
            {".#####", "######", "##....", "#####.", "######", "....##", "....##", "######", "#####."},
    };

    /** One letter of the name: weathered stone, copper seams, moss on top. */
    static Grid letter(int n) {
        String[] rows = LETTERS[n];
        Grid g = new Grid(8, 13, 6);
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < 6; c++) {
                if (rows[r].charAt(c) != '#') {
                    continue;
                }
                int y = rows.length - r;
                for (int z = 1; z <= 3; z++) {
                    float k = hash(c + n * 9, r * 7 + z, 200);
                    Vox v = z == 3 ? k > 0.93f ? Vox.CALCITE : Vox.QUARTZ : k > 0.5f ? Vox.CALCITE : Vox.QUARTZ;
                    if (z == 1) {
                        v = Vox.COPPER;
                    }
                    g.set(c + 1, y, z, v);
                }
            }
        }
        for (int c = 0; c < 6; c++) {
            for (int z = 1; z <= 3; z++) {
                int t = g.top(c + 1, z);
                if (t > 0 && hash(c + n * 13, z, 201) > 0.45f) {
                    g.set(c + 1, t, z, Vox.MOSS);
                    if (hash(c + n, z, 202) > 0.7f) {
                        g.set(c + 1, t + 1, z, Vox.TALL);
                    }
                }
            }
        }
        return g;
    }

    /** A floating island whose shape, biome and buildings all come from the world's own name. */
    static Grid island(long seed, boolean hardcore) {
        int s = (int) (seed ^ seed >>> 32);
        Grid g = new Grid(19, 24, 19);
        int biome = hardcore ? 5 : Math.floorMod(s, 5);
        float r = 6.6f + hash(s, 1, 1) * 1.4f;
        int[][] tops = new int[19][19];
        for (int x = 1; x < 18; x++) {
            for (int z = 1; z < 18; z++) {
                float d = (float) Math.hypot(x - 9, z - 9) / r + (noise(x * 0.35f + s % 97, z * 0.35f, 2) - 0.5f) * 0.5f;
                if (d > 1) {
                    continue;
                }
                int top = 11 + (int) (noise(x * 0.22f + s % 31, z * 0.22f, 3) * 3.4f * (1 - d * 0.6f));
                int low = 11 - (int) ((1 - d * d) * (6 + 3 * noise(x * 0.5f, z * 0.5f + s % 13, 4)));
                tops[x][z] = top;
                for (int y = low; y <= top; y++) {
                    Vox v = y == top ? ground(biome) : y > top - 3 ? under(biome) : hash(x * 7 + y, z * 5 + s, 5) > 0.95f
                            ? Vox.AMETHYST : Vox.STONE;
                    g.set(x, y, z, v);
                }
                if (hash(x + s, z, 6) > 0.9f && low < 9) {
                    g.set(x, low - 1, z, Vox.STONE);
                }
            }
        }
        for (int i = 0; i < 26; i++) {
            int x = 3 + (int) (hash(s, i, 7) * 13);
            int z = 3 + (int) (hash(s, i, 8) * 13);
            int t = tops[x][z];
            if (t == 0 || g.get(x, t + 1, z) != Vox.AIR) {
                continue;
            }
            if (i < 4 && biome != 2 && biome != 5) {
                Vox leaf = biome == 1 ? Vox.CHERRY_LEAF : biome == 3 ? Vox.SPRUCE_LEAF : biome == 4 ? Vox.BIRCH_LEAF : Vox.OAK_LEAF;
                int h = 3 + (int) (hash(s, i, 9) * 2);
                for (int k = 1; k <= h; k++) {
                    g.set(x, t + k, z, biome == 3 ? Vox.SPRUCE_LOG : biome == 4 ? Vox.BIRCH_LOG : Vox.OAK_LOG);
                }
                for (int a = -2; a <= 2; a++) {
                    for (int b = -2; b <= 2; b++) {
                        if (Math.abs(a) + Math.abs(b) < 4) {
                            g.put(x + a, t + h, z + b, leaf);
                            if (Math.abs(a) + Math.abs(b) < 2) {
                                g.put(x + a, t + h + 1, z + b, leaf);
                            }
                        }
                    }
                }
            } else if (i > 6) {
                g.set(x, t + 1, z, biome == 2 ? i % 5 == 0 ? Vox.LANTERN : Vox.AIR : biome == 5 ? i % 4 == 0 ? Vox.SHROOM : Vox.ROOTS
                        : i % 4 == 0 ? Vox.POPPY : i % 3 == 0 ? Vox.DAISY : Vox.TALL);
            }
        }
        if (tops[9][9] > 0) {
            int y = tops[9][9];
            for (int k = 1; k < 4; k++) {
                g.set(9, y + k, 9, k == 3 ? hardcore ? Vox.MAGMA : Vox.SEA : hardcore ? Vox.BLACK_BRICK : Vox.MOSSY);
            }
        }
        return g;
    }

    private static Vox ground(int biome) {
        return switch (biome) {
            case 2 -> Vox.SAND;
            case 3 -> Vox.SNOW;
            case 5 -> Vox.WARPED;
            default -> Vox.GRASS;
        };
    }

    private static Vox under(int biome) {
        return biome == 2 ? Vox.SAND : biome == 5 ? Vox.BLACK : Vox.DIRT;
    }

    /** A portal frame, the middle left open for the surface that is drawn separately. */
    static Grid portal() {
        Grid g = new Grid(8, 9, 5);
        for (int x = 1; x <= 6; x++) {
            for (int y = 1; y <= 7; y++) {
                boolean frame = x == 1 || x == 6 || y == 1 || y == 7;
                if (frame) {
                    g.set(x, y, 2, hash(x, y, 300) > 0.72f ? Vox.CRYING : Vox.OBSIDIAN);
                }
            }
        }
        g.box(0, 0, 1, 7, 0, 4, Vox.BLACK_BRICK);
        g.set(0, 1, 3, Vox.GILDED);
        g.set(7, 1, 3, Vox.GILDED);
        return g;
    }

    /** Ten steps, each one block high and two deep. */
    static Grid stairs() {
        Grid g = new Grid(14, 13, 23);
        for (int z = 1; z <= 20; z++) {
            int h = 10 - (z - 1) / 2;
            for (int x = 1; x <= 12; x++) {
                for (int y = 1; y <= h; y++) {
                    float n = hash(x * 3 + y, z, 310);
                    boolean edge = x == 1 || x == 12;
                    g.set(x, y, z, edge ? Vox.BLACK : n > 0.965f ? Vox.GILDED : n > 0.90f ? Vox.CRYING : Vox.BLACK_BRICK);
                }
            }
        }
        return g;
    }

    static Grid portalSurface() {
        Grid g = new Grid(6, 7, 3);
        g.box(1, 1, 1, 4, 5, 1, Vox.PORTAL);
        return g;
    }

    /** A cloud of white blocks. */
    static Grid cloud(int n) {
        Grid g = new Grid(26, 5, 16);
        for (int x = 1; x < 25; x++) {
            for (int z = 1; z < 15; z++) {
                float d = (float) Math.hypot((x - 13) / 12.0f, (z - 8) / 7.0f) + (noise(x * 0.3f + n * 9, z * 0.3f, 400) - 0.5f) * 0.9f;
                if (d < 0.85f) {
                    g.set(x, 1, z, Vox.WHITE);
                    if (d < 0.5f) {
                        g.set(x, 2, z, Vox.WHITE);
                    }
                }
            }
        }
        return g;
    }

    static Grid single(Vox v) {
        Grid g = new Grid(3, 3, 3);
        g.set(1, 1, 1, v);
        return g;
    }
}

package atlas.stage;

/** Where the camera can stand in the menu world, and the light there. Everything between two places is interpolated. */
public enum Place {
    /** The ledge by the fire, facing the name. */
    HOME(p(88, 33.6f, 146.5f, 94.5f, 38.8f, 72), 44, 70, 0.35f, 0),
    /** Above the clouds, among the islands. */
    WORLDS(p(88, 172, 118, 88, 168.5f, 80), 46, 22, 1.2f, 1),
    /** The blackstone terrace. */
    SERVERS(p(140, 38.5f, 64, 140, 36.5f, 24), 50, 30, 0.5f, 2),
    /** The hall under the mountain. */
    FORGE(p(40, 13.5f, 57, 40, 7.0f, 30), 48, 22, 0.8f, 3),
    /** Close to the lava, for long lists of settings. */
    ANVIL(p(33, 8.0f, 45, 53, 7.6f, 24), 42, 16, 3.0f, 3),
    /** The cabin and the dock from the water: languages and packs. */
    DOCK(p(92, 25.2f, 107, 119, 27.5f, 121), 44, 26, 1.4f, 0),
    /** High over the valley: making a world. */
    SUMMIT(p(150, 74, 128, 86, 22, 62), 48, 80, 0.4f, 4),
    /** Between the pillars on the way through a portal. */
    PASSAGE(p(140, 35.6f, 33.5f, 140, 35.4f, 20), 62, 12, 0.6f, 2),
    /** Inside a portal. Nothing of the land is there. */
    HOLE(p(0, 0, 0, 0, 0, -10), 64, 5, 0.12f, 5);

    final float[] pose;
    final float fov;
    final float focus;
    final float blur;
    final int light;

    Place(float[] pose, float fov, float focus, float blur, int light) {
        this.pose = pose;
        this.fov = fov;
        this.focus = focus;
        this.blur = blur;
        this.light = light;
    }

    private static float[] p(float... v) {
        return v;
    }

    /**
     * Light as it is at a place: sun direction (3), sun strength, sun colour (3), sky top (3), sky low (3), fog (3),
     * fog density, mist height, mist thickness, mist density, exposure, rays.
     */
    static final int LIGHT = 23;

    static float[] light(int kind, float hour) {
        return switch (kind) {
            case 1 -> l(0.32f, 0.30f, -0.90f, 1, 4.4f, 2.05f, 0.85f, 0.022f, 0.085f, 0.34f, 0.50f, 0.17f, 0.13f, 0.22f, 0.11f, 0.19f,
                    0.0030f, 148, 12, 1.7f, 0.92f, 0.45f, 0);
            case 2 -> l(-0.45f, 0.50f, 0.42f, 0.8f, 0.50f, 0.85f, 1.35f, 0.020f, 0.055f, 0.10f, 0.03f, 0.16f, 0.17f, 0.022f, 0.10f, 0.11f,
                    0.017f, 34, 5, 0.7f, 1.25f, 0, 0);
            case 3 -> l(0.30f, 0.80f, 0.30f, 0, 1.0f, 0.5f, 0.2f, 0.05f, 0.05f, 0.08f, 0.07f, 0.05f, 0.05f, 0.075f, 0.026f, 0.012f,
                    0.016f, 5, 2, 0.4f, 1.35f, 0, 0);
            case 4 -> clear(valley(hour));
            case 5 -> l(0.35f, 0.62f, -0.70f, 1, 3.4f, 2.2f, 4.6f, 0.62f, 0.42f, 1.05f, 0.34f, 0.16f, 0.72f, 0, 0, 0,
                    0, -1000, 1, 0, 1.05f, 0, 0);
            default -> valley(hour);
        };
    }

    private static final float[] DAWN = l(-0.80f, 0.33f, -0.10f, 1, 3.5f, 2.05f, 1.15f, 0.075f, 0.19f, 0.44f, 0.80f, 0.48f, 0.34f, 0.66f, 0.46f, 0.38f,
            0.0044f, 24, 6, 0.6f, 0.88f, 0.5f, 0);
    private static final float[] DAY = l(-0.55f, 0.62f, 0.48f, 1, 3.2f, 2.8f, 2.2f, 0.085f, 0.24f, 0.62f, 0.44f, 0.62f, 0.80f, 0.48f, 0.62f, 0.76f,
            0.0038f, 24, 5, 0.5f, 0.88f, 0, 0);
    private static final float[] DUSK = l(-0.72f, 0.34f, 0.42f, 1, 4.0f, 1.95f, 0.85f, 0.040f, 0.125f, 0.34f, 0.86f, 0.44f, 0.22f, 0.50f, 0.32f, 0.26f,
            0.0040f, 24, 6, 0.55f, 0.86f, 0, 0);
    private static final float[] NIGHT = l(-0.50f, 0.52f, 0.46f, 0.9f, 0.42f, 0.62f, 1.05f, 0.012f, 0.030f, 0.085f, 0.045f, 0.095f, 0.17f, 0.035f, 0.070f, 0.125f,
            0.0066f, 26, 8, 1.2f, 1.55f, 0, 0);

    /** The valley keeps the time of day the player has. */
    private static float[] valley(float h) {
        if (h < 5 || h >= 21.5f) {
            return NIGHT;
        }
        if (h < 7) {
            return blend(NIGHT, DAWN, (h - 5) / 2);
        }
        if (h < 9) {
            return DAWN;
        }
        if (h < 10.5f) {
            return blend(DAWN, DAY, (h - 9) / 1.5f);
        }
        if (h < 15.5f) {
            return DAY;
        }
        if (h < 17) {
            return blend(DAY, DUSK, (h - 15.5f) / 1.5f);
        }
        return h < 19.5f ? DUSK : blend(DUSK, NIGHT, (h - 19.5f) / 2);
    }

    /** From high above, mist on the lake would only be a white hole in the picture. */
    private static float[] clear(float[] from) {
        float[] r = from.clone();
        r[16] *= 0.75f;
        r[19] *= 0.12f;
        return r;
    }

    static float[] blend(float[] a, float[] b, float t) {
        float[] r = new float[a.length];
        for (int i = 0; i < r.length; i++) {
            r[i] = a[i] + (b[i] - a[i]) * t;
        }
        return r;
    }

    private static float[] l(float... v) {
        return v;
    }
}

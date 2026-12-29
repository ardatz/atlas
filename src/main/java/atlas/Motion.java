package atlas;

/** One clock for every animation, and what the motion setting does to it. */
public final class Motion {
    private static long last;
    private static float dt = 0.016f;
    private static double time;
    private static long frame;

    private Motion() {
    }

    /** Start of a frame's drawing. */
    public static void frame() {
        long now = System.nanoTime();
        if (last != 0L) {
            dt = Math.min(0.05f, (now - last) / 1.0e9f);
        }
        last = now;
        time += dt;
        frame++;
        Mesh.recycle();
    }

    public static float dt() {
        return dt;
    }

    public static long frameId() {
        return frame;
    }

    /** Seconds; wraps after an hour so that sines stay exact. */
    public static float time() {
        return (float) (time % 3600.0);
    }

    public static boolean reduced() {
        return Atlas.Set.MOTION.get() == 0;
    }

    /** Size of idle movement: 0 when reduced. */
    public static float idle() {
        return switch (Atlas.Set.MOTION.get()) {
            case 0 -> 0.0f;
            case 1 -> 0.4f;
            default -> 1.0f;
        };
    }

    public static float ease(float from, float to, float speed) {
        return from + (to - from) * (1.0f - (float) Math.exp(-speed * dt));
    }

    public static float clamp01(float v) {
        return v < 0.0f ? 0.0f : Math.min(v, 1.0f);
    }

    public static float smooth(float t) {
        t = clamp01(t);
        return t * t * (3.0f - 2.0f * t);
    }

    public static float outCubic(float t) {
        float i = 1.0f - clamp01(t);
        return 1.0f - i * i * i;
    }

    /** Goes past the end and settles, like something with weight being put down. */
    public static float outBack(float t) {
        t = clamp01(t);
        if (Atlas.Set.MOTION.get() < 2) {
            return outCubic(t);
        }
        float u = t - 1.0f;
        return 1.0f + 2.2f * u * u * u + 1.2f * u * u;
    }

    public static float hash(int n) {
        n = (n << 13) ^ n;
        return ((n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff) / 2147483647.0f;
    }

    /** A value on a spring: interruptible at any moment, since only the target is ever set. */
    public static final class Spring {
        public float value;
        public float speed;
        private final float stiffness;
        private final float damping;

        public Spring(float value, float stiffness, float damping) {
            this.value = value;
            this.stiffness = stiffness;
            this.damping = damping;
        }

        public Spring(float value) {
            this(value, 320.0f, 22.0f);
        }

        public float to(float target) {
            int mode = Atlas.Set.MOTION.get();
            if (mode == 0) {
                value = ease(value, target, 40.0f);
                speed = 0.0f;
                return value;
            }
            float damp = mode == 1 ? 2.0f * (float) Math.sqrt(stiffness) : damping;
            float step = dt / 4.0f;
            for (int i = 0; i < 4; i++) {
                speed += ((target - value) * stiffness - speed * damp) * step;
                value += speed * step;
            }
            return value;
        }

        public void kick(float v) {
            if (!reduced()) {
                speed += v;
            }
        }

        public void snap(float v) {
            value = v;
            speed = 0.0f;
        }
    }
}

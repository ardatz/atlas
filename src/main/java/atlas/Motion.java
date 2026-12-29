package atlas;

/** One clock for every animation, and what the motion setting does to it. */
public final class Motion {
    private static long last;
    private static float dt = 0.016f;
    private static double time;
    private static double wave;
    private static final float[] PACE = {0, 0.5f, 0.8f, 1};
    private static final float[] IDLE = {0, 0, 0.45f, 1};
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
        dt *= Curtain.flow() * Intro.flow();
        time += dt;
        wave += dt * PACE[level()];
        frame++;
        Mesh.recycle();
    }

    public static float dt() {
        return dt;
    }

    public static long frameId() {
        return frame;
    }

    /** Seconds since the game started. Never runs backwards: moments are remembered by it and compared with it hours later. */
    public static float time() {
        return (float) time;
    }

    /** The clock of everything that moves by itself; wraps after an hour so that sines stay exact. Stands still when animations are off. */
    public static float wave() {
        return (float) (wave % 3600.0);
    }

    /** 0 off, 1 reduced, 2 medium, 3 full. */
    public static int level() {
        return Atlas.Set.MOTION.get();
    }

    /** Nothing moves at all: whatever changes is simply different in the next frame. */
    public static boolean none() {
        return level() == 0;
    }

    /** Nothing travels or enters; at most colours and lights change over a moment. */
    public static boolean reduced() {
        return level() <= 1;
    }

    /** Size of idle movement: 0 when reduced. */
    public static float idle() {
        return IDLE[level()];
    }

    /** Time for things that turn: none when animations are off. */
    public static float spin() {
        return none() ? 0 : dt;
    }

    public static float ease(float from, float to, float speed) {
        return none() ? to : from + (to - from) * (1.0f - (float) Math.exp(-speed * dt));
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
        if (level() < 3) {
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
            int mode = level();
            if (mode <= 1) {
                value = ease(value, target, 40.0f);
                speed = 0.0f;
                return value;
            }
            float damp = mode == 2 ? 2.0f * (float) Math.sqrt(stiffness) : damping;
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

package atlas;

/** What one control feels: the pointer over it, a finger on it, and how much of it has been built. */
public final class Feel {
    /** Every widget carries one. */
    public interface Has {
        Feel atlas$feel();
    }

    public final Motion.Spring hover = new Motion.Spring(0, 320, 24);
    public final Motion.Spring press = new Motion.Spring(0, 900, 30);
    /** A value of the control's own: a slider's position, a switch. */
    public final Motion.Spring value = new Motion.Spring(0, 420, 28);
    public boolean valued;
    private float born = -1;
    private long seen = -10;
    private boolean over;
    private float build;

    /** Once per frame before drawing. */
    public void step(float x, float y, boolean hovered, boolean active) {
        long frame = Motion.frameId();
        if (seen == frame) {
            return;
        }
        if (frame - seen > 12) {
            born = Motion.time() + Math.min(0.32f, (x * 0.0003f + y * 0.0011f));
            hover.snap(0);
            press.snap(0);
            valued = false;
            over = hovered;
        }
        seen = frame;
        if (hovered && !over && active) {
            Sfx.hover();
            hover.kick(3.0f);
        }
        over = hovered;
        hover.to(hovered && active ? 1 : 0);
        press.to(0);
        build = Motion.reduced() ? 1.0f : Motion.clamp01((Motion.time() - born) / 0.34f);
    }

    public void pressed() {
        press.snap(1.0f);
    }

    public float build() {
        return build;
    }

    /** For text and icons: they come once the block they stand on is there. */
    public float content() {
        return Motion.smooth(Motion.clamp01((build - 0.55f) / 0.45f));
    }

    public boolean over() {
        return over;
    }
}

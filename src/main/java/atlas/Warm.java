package atlas;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Reads the code of the first world ahead of time. A class is read from disk, changed by mods and checked by Java the
 * first time it is needed; for a world and the mods around it that is several thousand classes at once, on the thread
 * that draws. While the title screen is up, one thread of the lowest priority does that reading.
 * <p>
 * It only loads: nothing of the game is run, no class is initialised except search libraries that touch nothing else.
 * Whatever is missing or fails here is left to the moment it is really needed.
 */
public final class Warm {
    private static boolean started;

    private Warm() {
    }

    public static void start() {
        if (started || Atlas.off()) {
            return;
        }
        started = true;
        Thread t = new Thread(Warm::run, "Atlas-warm");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private static void run() {
        ClassLoader loader = Warm.class.getClassLoader();
        try (InputStream in = Warm.class.getResourceAsStream("/assets/atlas/warm.txt")) {
            if (in == null) {
                return;
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String name; (name = r.readLine()) != null; ) {
                load(name, false, loader);
            }
        } catch (Exception e) {
            return;
        }
        load("mezz.jei.modshade.org.apache.lucene.codecs.Codec", true, loader);
        load("mezz.jei.modshade.org.apache.lucene.codecs.PostingsFormat", true, loader);
        load("mezz.jei.modshade.org.apache.lucene.codecs.DocValuesFormat", true, loader);
        try {
            AtlasNames.extra("");
        } catch (RuntimeException e) {
            // the other language's names are read again when they are searched for
        }
    }

    private static void load(String name, boolean run, ClassLoader loader) {
        try {
            Class.forName(name, run, loader);
        } catch (Throwable absent) {
            // a mod that is not installed, or another version of it
        }
    }
}

package atlas.stage;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Blocks on the graphics card. Built on a background thread and uploaded a piece per frame, never all at once. */
final class Model {
    record Piece(GpuBuffer solid, int solidIndices, GpuBuffer water, int waterIndices, Grid.Part part) {
    }

    private static final int UPLOAD_BYTES_PER_FRAME = 1_500_000;

    final List<Piece> pieces = new ArrayList<>();
    Grid grid;
    private CompletableFuture<List<Grid.Part>> pending;
    private final ArrayDeque<Grid.Part> waiting = new ArrayDeque<>();
    private boolean ready;
    private boolean closed;

    Model(Supplier<Grid> source, Map<String, Grid.Uv> uvs, int column, float ox, float oy, float oz, boolean keep) {
        pending = CompletableFuture.supplyAsync(() -> {
            Grid g = source.get();
            g.light();
            if (keep) {
                grid = g;
            }
            return g.mesh(uvs, column, ox, oy, oz);
        }, Stage.WORKER);
    }

    private Model() {
        ready = true;
    }

    /** One small piece, uploaded at once. */
    static Model of(java.nio.ByteBuffer vertices) {
        Model m = new Model();
        int n = vertices.remaining();
        m.pieces.add(new Piece(RenderSystem.getDevice().createBuffer(() -> "Atlas player", GpuBuffer.USAGE_VERTEX, vertices),
                n / Grid.VERTEX_BYTES / 4 * 6, null, 0, new Grid.Part(null, null, 0, 0, 0, 0, 0, 0)));
        return m;
    }

    /** Moves finished work to the card; returns the bytes still allowed this frame. */
    int upload(int budget) {
        if (closed || ready) {
            return budget;
        }
        if (pending != null) {
            if (!pending.isDone()) {
                return budget;
            }
            try {
                waiting.addAll(pending.join());
            } catch (RuntimeException e) {
                System.err.println("[atlas] a part of the menu world was not built: " + e);
            }
            pending = null;
        }
        while (!waiting.isEmpty() && budget > 0) {
            Grid.Part p = waiting.poll();
            int solid = p.solid().remaining();
            int water = p.water().remaining();
            budget -= solid + water;
            GpuBuffer a = solid == 0 ? null : RenderSystem.getDevice().createBuffer(() -> "Atlas blocks", GpuBuffer.USAGE_VERTEX, p.solid());
            GpuBuffer b = water == 0 ? null : RenderSystem.getDevice().createBuffer(() -> "Atlas water", GpuBuffer.USAGE_VERTEX, p.water());
            pieces.add(new Piece(a, solid / Grid.VERTEX_BYTES / 4 * 6, b, water / Grid.VERTEX_BYTES / 4 * 6,
                    new Grid.Part(null, null, p.x0(), p.y0(), p.z0(), p.x1(), p.y1(), p.z1())));
        }
        ready = waiting.isEmpty();
        return budget;
    }

    static int budget() {
        return UPLOAD_BYTES_PER_FRAME;
    }

    boolean ready() {
        return ready;
    }

    void close() {
        closed = true;
        for (Piece p : pieces) {
            if (p.solid != null) {
                p.solid.close();
            }
            if (p.water != null) {
                p.water.close();
            }
        }
        pieces.clear();
        waiting.clear();
    }
}

package atlas;

import atlas.stage.Place;
import atlas.stage.Sets;
import atlas.stage.Stage;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.LanServer;
import net.minecraft.client.server.LanServerDetection;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.FormattedCharSequence;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Every server is a portal on the dark terrace; it opens once the server answers. */
public final class Servers extends Reel<Servers.Gate> {
    static final class Gate {
        ServerData data;
        boolean lan;
        /** 0 asking, 1 answered, 2 silent. */
        volatile int state;
        long asked = System.currentTimeMillis();
        byte[] iconBytes;
        FaviconTexture icon;
        float open;
        float hover;
        Component motd;
        List<FormattedCharSequence> lines = List.of();
    }

    private final ServerStatusPinger pinger = new ServerStatusPinger();
    private final AtomicInteger round = new AtomicInteger();
    private ServerList servers;
    private LanServerDetection.LanServerList lan;
    private LanServerDetection.LanServerDetector detector;
    private ServerData editing;

    public Servers(Screen parent) {
        super(Component.translatable("multiplayer.title"), parent);
    }

    @Override
    protected Place place() {
        return Place.SERVERS;
    }

    @Override
    protected void init() {
        super.init();
        if (servers == null) {
            servers = new ServerList(minecraft);
            servers.load();
            fill();
        }
        if (detector == null) {
            lan = new LanServerDetection.LanServerList();
            try {
                detector = new LanServerDetection.LanServerDetector(lan);
                detector.start();
            } catch (Exception e) {
                detector = null;
            }
        }
        plates(new Object[]{Mats.EMERALD, Mats.EMERALD, I18n.get("gui.back"), (Runnable) this::onClose},
                new Object[]{Mats.LODESTONE, Mats.LODESTONE, AtlasLang.t("Yeni geçit"), (Runnable) this::add},
                new Object[]{Mats.END_TOP, Mats.END, I18n.get("selectServer.select"), (Runnable) () -> open(selected())},
                new Object[]{Mats.TARGET, Mats.TARGET, AtlasLang.t("Doğrudan"), (Runnable) this::direct},
                new Object[]{Mats.CRAFT_TOP, Mats.CRAFT, I18n.get("selectServer.edit"), (Runnable) this::edit},
                new Object[]{Mats.TNT_TOP, Mats.TNT, I18n.get("selectServer.delete"), (Runnable) this::delete},
                new Object[]{Mats.SEA, Mats.SEA, AtlasLang.t("Yenile"), (Runnable) this::reload});
        refresh();
    }

    private void fill() {
        for (Gate s : all) {
            close(s);
        }
        all.clear();
        for (int i = 0; i < servers.size(); i++) {
            Gate s = new Gate();
            s.data = servers.get(i);
            s.data.ping = -1;
            s.data.players = null;
            all.add(s);
        }
        filter();
        ask();
    }

    private void ask() {
        int now = round.incrementAndGet();
        List<Gate> list = List.copyOf(all);
        boolean fast = minecraft.options.useNativeTransport();
        Thread t = new Thread(() -> {
            for (Gate s : list) {
                if (round.get() != now) {
                    return;
                }
                try {
                    pinger.pingServer(s.data, () -> ServerList.saveSingleServer(s.data), () -> s.state = 1, EventLoopGroupHolder.remote(fast));
                } catch (Exception e) {
                    s.state = 2;
                }
            }
        }, "Atlas server list");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void tick() {
        pinger.tick();
        for (Gate s : all) {
            if (s.state == 0 && s.data.ping >= 0) {
                s.state = 1;
            } else if (s.state == 0 && System.currentTimeMillis() - s.asked > 12000) {
                s.state = 2;
            }
        }
        List<LanServer> found = lan == null ? null : lan.takeDirtyServers();
        if (found != null) {
            all.removeIf(s -> s.lan);
            for (LanServer l : found) {
                Gate s = new Gate();
                s.lan = true;
                s.state = 1;
                s.data = new ServerData(l.getMotd(), l.getAddress(), ServerData.Type.LAN);
                s.data.motd = Component.translatable("lanServer.title");
                all.add(s);
            }
            filter();
        }
    }

    private void close(Gate s) {
        if (s.icon != null) {
            s.icon.close();
            s.icon = null;
            s.iconBytes = null;
        }
    }

    @Override
    public void removed() {
        round.incrementAndGet();
        pinger.removeAll();
        if (detector != null) {
            detector.interrupt();
            detector = null;
        }
        for (Gate s : all) {
            close(s);
        }
    }

    @Override
    protected void refresh() {
        if (actions.size() < 7) {
            return;
        }
        Gate s = selected();
        actions.get(2).active = s != null;
        actions.get(4).active = s != null && !s.lan;
        actions.get(5).active = s != null && !s.lan;
    }

    @Override
    protected String name(Gate s) {
        return s.data.name == null || s.data.name.isBlank() ? s.data.ip : s.data.name;
    }

    @Override
    protected String empty() {
        return search.getValue().isBlank() ? AtlasLang.t("Henüz bir geçit yok") : AtlasLang.t("Böyle bir sunucu yok");
    }

    @Override
    protected float radius() {
        return 4.6f;
    }

    @Override
    protected void centre(float o, float[] out) {
        float d = Math.abs(o);
        out[0] = 140 + o * 10.5f * (1 - Math.min(0.3f, d * 0.03f));
        out[1] = 39.6f;
        out[2] = 31 - Math.min(9, d * d * 1.1f + d * 1.2f);
    }

    private final float[] at = new float[3];

    @Override
    protected void world(net.minecraft.client.gui.GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.world(g, mouseX, mouseY);
        if (shown.isEmpty()) { // an unlit frame waits for its first server
            centre(0, at);
            Sets.portal(at[0], 34.0f, at[2], 0.12f * (float) Math.sin(Motion.wave() * 0.3f) * Motion.idle(), 1.34f, 0.08f, 0.3f, 1.0f, 0.8f, 1.0f, Motion.outCubic(in(0.1f, 0.8f)));
        }
    }

    @Override
    protected void place(Gate s, float o, float hover, float in) {
        s.hover = Motion.ease(s.hover, hover, 9);
        s.open = Motion.ease(s.open, s.state == 1 ? 1 : 0, 4);
        centre(o, at);
        float front = Motion.clamp01(1 - Math.abs(o));
        float good = s.data.ping < 0 ? 0.5f : Motion.clamp01(1 - (s.data.ping - 40) / 300.0f);
        Sets.portal(at[0], 34.0f, at[2], -o * 0.24f, 1.22f + front * 0.12f, Motion.outCubic(s.open) * in, s.hover + front * 0.35f,
                1.3f - good * 0.7f, 0.7f + good * 0.4f, 1.0f, in);
        if (s.state == 0) { // sparks run around the frame while the server is being asked
            for (int i = 0; i < 3; i++) {
                float a = Motion.wave() * 2.4f + i * 2.094f;
                Sets.block("SEA", at[0] + (float) Math.cos(a) * 3.3f, at[1] + (float) Math.sin(a) * 4.0f, at[2] + 0.8f, 0.4f, a, a, 1.4f);
            }
        }
    }

    @Override
    protected void details(GuiGraphicsExtractor g, Gate s, float cx, float y, float in) {
        String line = s.state == 2 ? AtlasLang.t("Yanıt yok") : s.state == 0 ? AtlasLang.t("Çağrılıyor...") : s.data.players != null
                ? s.data.players.online() + " / " + s.data.players.max() + "   •   " + s.data.ping + " ms" : s.data.ping >= 0 ? s.data.ping + " ms" : s.data.ip;
        int color = s.state == 2 ? 0xFFFF8A70 : s.state == 0 ? Paints.SOFT : 0xFF9DF5B0;
        Type.draw(g, line, cx, y, 1.0f, Slab.alpha(color, in), 0.5f);
        if (s.data.motd != null && s.data.motd != s.motd) {
            s.motd = s.data.motd;
            s.lines = font.split(s.motd, 340);
        }
        for (int i = 0; i < Math.min(2, s.lines.size()); i++) {
            FormattedCharSequence t = s.lines.get(i);
            if (in > 0.1f) {
                g.text(font, t, (int) (cx - font.width(t) * 0.5f), (int) y + 12 + i * 9, Slab.alpha(0xFFD0D3DE, in), true);
            }
        }
        byte[] bytes = s.data.getIconBytes();
        if (bytes != null && !Arrays.equals(bytes, s.iconBytes)) {
            s.iconBytes = bytes;
            try {
                if (s.icon == null) {
                    s.icon = FaviconTexture.forServer(Minecraft.getInstance().getTextureManager(), s.data.ip);
                }
                s.icon.upload(NativeImage.read(bytes));
            } catch (Exception e) {
                close(s);
                s.iconBytes = bytes;
            }
        }
        if (s.icon != null) {
            float half = Type.heavyWidth(Type.fitHeavy(name(s), width * 0.7f, 2.1f), 2.1f) * 0.5f;
            int x = (int) (cx - half - 46);
            int top = (int) (y - 27);
            Slab.draw(g, Mats.OBSIDIAN, x - 2, top - 2, 40, 40, 14, 1.0f, in, in);
            if (in > 0.9f) {
                g.blit(RenderPipelines.GUI_TEXTURED, s.icon.textureLocation(), x, top, 0, 0, 36, 36, 36, 36);
            }
        }
    }

    // ---- what can be done with a server --------------------------------------------------------------------------------

    @Override
    protected void open(Gate s) {
        if (s != null) {
            join(s.data);
        }
    }

    private void join(ServerData data) {
        Sfx.portal();
        Voyage.toServer(data.name == null || data.name.isBlank() ? data.ip : data.name);
        ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(data.ip), data, false, null);
    }

    private void reload() {
        servers = new ServerList(minecraft);
        servers.load();
        fill();
    }

    private void add() {
        editing = new ServerData(I18n.get("selectServer.defaultName"), "", ServerData.Type.OTHER);
        minecraft.gui.setScreen(new ManageServerScreen(this, Component.translatable("manageServer.add.title"), yes -> {
            if (yes) {
                ServerData hidden = servers.unhide(editing.ip);
                if (hidden != null) {
                    hidden.copyNameIconFrom(editing);
                } else {
                    servers.add(editing, false);
                }
                servers.save();
                fill();
            }
            minecraft.gui.setScreen(this);
        }, editing));
    }

    private void edit() {
        ServerData old = selected().data;
        editing = new ServerData(old.name, old.ip, ServerData.Type.OTHER);
        editing.copyFrom(old);
        minecraft.gui.setScreen(new ManageServerScreen(this, Component.translatable("manageServer.edit.title"), yes -> {
            if (yes) {
                old.name = editing.name;
                old.ip = editing.ip;
                old.setResourcePackStatus(editing.getResourcePackStatus());
                servers.save();
                fill();
            }
            minecraft.gui.setScreen(this);
        }, editing));
    }

    private void direct() {
        editing = new ServerData(I18n.get("selectServer.defaultName"), "", ServerData.Type.OTHER);
        minecraft.gui.setScreen(new DirectJoinServerScreen(this, yes -> {
            if (yes) {
                ServerData known = servers.get(editing.ip);
                if (known == null) {
                    servers.add(editing, true);
                    servers.save();
                }
                join(known == null ? editing : known);
            } else {
                minecraft.gui.setScreen(this);
            }
        }, editing));
    }

    private void delete() {
        ServerData s = selected().data;
        minecraft.gui.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                servers.remove(s);
                servers.save();
                fill();
            }
            minecraft.gui.setScreen(this);
        }, Component.translatable("selectServer.deleteQuestion"), Component.translatable("selectServer.deleteWarning", s.name),
                Component.translatable("selectServer.deleteButton"), CommonComponents.GUI_CANCEL));
    }
}

package atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Lists beside the game: the server's board and the roster of players. */
public final class Side {
    private static final Map<String, float[]> ROW = new HashMap<>();
    private static Object board;
    private static float boardAt;

    /** The game's own list, asked to show itself. */
    public interface Roster {
        void atlas$show(GuiGraphicsExtractor g, boolean down, Scoreboard sb, Objective o);
    }

    private Side() {
    }

    public static void board(GuiGraphicsExtractor g, Objective o) {
        Font font = Minecraft.getInstance().font;
        if (board != o) {
            board = o;
            boardAt = Motion.time();
            ROW.clear();
        }
        Scoreboard sb = o.getScoreboard();
        NumberFormat format = o.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
        List<PlayerScoreEntry> list = sb.listPlayerScores(o).stream().filter(s -> !s.isHidden())
                .sorted(Comparator.comparing(PlayerScoreEntry::value).reversed().thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER)).limit(15).toList();
        int n = list.size();
        Component[] names = new Component[n];
        Component[] scores = new Component[n];
        int w = font.width(o.getDisplayName());
        for (int i = 0; i < n; i++) {
            PlayerScoreEntry e = list.get(i);
            names[i] = PlayerTeam.formatNameForTeam(sb.getPlayersTeam(e.owner()), e.ownerName());
            scores[i] = e.formatValue(format);
            int s = font.width(scores[i]);
            w = Math.max(w, font.width(names[i]) + (s > 0 ? s + 10 : 0));
        }
        float in = Motion.reduced() ? 1 : Motion.outBack((Motion.time() - boardAt) / 0.45f);
        float x = g.guiWidth() - w - 12 + (1 - in) * (w + 30);
        float h = n * 10 + 18;
        float y = Math.max(40, g.guiHeight() * 0.5f - h * 0.5f);
        Layout.push(g, Layout.Part.SIDEBAR, g.guiWidth() - w - 18, y, w + 14, h);
        Slab.draw(g, Mats.PANEL, x - 6, y, w + 14, 14, 14, 0.7f, 1, 0.95f);
        Mesh m = Mesh.ink();
        m.gradient(x - 6, y + 14, x + w + 8, y + h, 0xA00A0C12, 0x600A0C12);
        m.draw(g);
        g.text(font, o.getDisplayName(), (int) (x + (w - font.width(o.getDisplayName())) * 0.5f), (int) y + 3, -1, true);
        for (int i = 0; i < n; i++) {
            PlayerScoreEntry e = list.get(i);
            float[] r = ROW.computeIfAbsent(e.owner(), k -> new float[]{0, e.value(), 0});
            r[0] = r[0] == 0 ? i * 10 : Motion.ease(r[0], i * 10, 12);
            if (r[1] != e.value()) {
                r[1] = e.value();
                r[2] = 1;
            }
            r[2] = Motion.ease(r[2], 0, 4);
            float ry = y + 16 + r[0];
            if (r[2] > 0.02f) {
                Mesh f = Mesh.ink();
                f.across(x - 6, ry - 1, x + w + 8, ry + 9, 0, Slab.alpha(Paints.WARM, r[2] * 0.6f));
                f.draw(g);
            }
            g.pose().pushMatrix();
            g.pose().translate(x, ry);
            g.text(font, names[i], 0, 0, -1, true);
            g.text(font, scores[i], w - font.width(scores[i]), 0, -1, true);
            g.pose().popMatrix();
        }
        g.pose().popMatrix();
    }

    static Objective made;

    /** A made up board, for the screen that moves it. */
    static void sample(GuiGraphicsExtractor g) {
        if (made == null) {
            Scoreboard sb = new Scoreboard();
            made = sb.addObjective("atlas", net.minecraft.world.scores.criteria.ObjectiveCriteria.DUMMY, Component.literal(AtlasLang.t("Yan tablo")),
                    net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType.INTEGER, false, null);
            String[] who = {"Steve", "Alex", "Efe", "Noor"};
            for (int i = 0; i < who.length; i++) {
                sb.getOrCreatePlayerScore(net.minecraft.world.scores.ScoreHolder.forNameOnly(who[i]), made).set(24 - i * 5);
            }
        }
        board(g, made);
    }

    // ---- roster ------------------------------------------------------------------------------------------------------

    private static final Motion.Spring OPEN = new Motion.Spring(0, 260, 23);

    /** A wall of name plates that slides in from above and leaves the same way. */
    public static void roster(GuiGraphicsExtractor g, boolean visible, List<PlayerInfo> players, Function<PlayerInfo, Component> name,
                              Component header, Component footer, Scoreboard sb, Objective o) {
        float t = OPEN.to(visible ? 1 : 0);
        if (t < 0.01f) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        int n = Math.min(80, players.size());
        int cols = 1 + (n - 1) / 14;
        int rows = (n + cols - 1) / cols;
        int nameW = 60;
        for (int i = 0; i < n; i++) {
            nameW = Math.max(nameW, font.width(name.apply(players.get(i))));
        }
        int extra = o == null ? 0 : 26;
        float cw = Math.min(nameW + 44 + extra, (g.guiWidth() - 30f) / cols);
        float w = cols * (cw + 4) - 4;
        List<FormattedCharSequence> head = header == null ? List.of() : font.split(header, (int) Math.max(w, 200));
        List<FormattedCharSequence> foot = footer == null ? List.of() : font.split(footer, (int) Math.max(w, 200));
        float cx = g.guiWidth() * 0.5f;
        float total = head.size() * 9 + rows * 15 + foot.size() * 9 + 18;
        float y = 34 - (1 - t) * (total + 40);
        float a = Motion.clamp01(t);
        Mesh back = Mesh.ink();
        float bw = Math.max(w, 160) * 0.5f + 14;
        back.gradient(cx - bw, y - 8, cx + bw, y + total, Slab.alpha(0xD0080A10, a), Slab.alpha(0x90080A10, a));
        back.rect(cx - bw * a, y - 8, cx + bw * a, y - 6.6f, Paints.WARM);
        back.draw(g);
        for (FormattedCharSequence s : head) {
            g.text(font, s, (int) (cx - font.width(s) * 0.5f), (int) y, -1, true);
            y += 9;
        }
        y += 4;
        for (int i = 0; i < n; i++) {
            PlayerInfo p = players.get(i);
            int c = i / rows;
            int r = i % rows;
            float late = Motion.clamp01(t * 1.6f - (r + c) * 0.04f);
            float x = cx - w * 0.5f + c * (cw + 4) + (1 - Motion.outCubic(late)) * (c % 2 == 0 ? -30 : 30);
            float ry = y + r * 15;
            int ping = p.getLatency();
            int tone = ping < 0 ? 0xFF808592 : ping < 100 ? 0xFF7CF08A : ping < 250 ? 0xFFFFD24A : 0xFFFF6A5A;
            Mesh m = Mesh.ink();
            m.rect(x, ry, x + cw, ry + 13, Slab.alpha(p.getProfile().id().equals(mc.player.getUUID()) ? 0xC03A3020 : 0xB01A1D27, late));
            m.rect(x, ry + 12, x + cw * late, ry + 13, Slab.alpha(tone, late * 0.8f));
            for (int k = 0; k < 4; k++) {
                boolean on = ping >= 0 && ping < 400 - k * 90;
                m.rect(x + cw - 14 + k * 3, ry + 9 - k * 2, x + cw - 12 + k * 3, ry + 10.5f, Slab.alpha(on ? tone : 0xFF3A3E4A, late));
            }
            m.draw(g);
            if (late > 0.4f) {
                PlayerFaceExtractor.extractRenderState(g, p.getSkin(), (int) x + 2, (int) ry + 2, 9);
                boolean ghost = p.getGameMode() == GameType.SPECTATOR;
                Component full = name.apply(p);
                int room = (int) (cw - 32 - extra);
                FormattedCharSequence s = font.width(full) <= room ? full.getVisualOrderText()
                        : net.minecraft.locale.Language.getInstance().getVisualOrder(font.substrByWidth(full, room));
                g.text(font, s, (int) x + 14, (int) ry + 3, Slab.alpha(ghost ? 0xFF9095A2 : -1, late), true);
                if (o != null && !ghost) {
                    var score = sb.getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.fromGameProfile(p.getProfile()), o);
                    if (score != null) {
                        Type.draw(g, String.valueOf(score.value()), x + cw - 18, ry + 3, 1, Slab.alpha(Paints.WARM, late), 1);
                    }
                }
            }
        }
        y += rows * 15 + 4;
        for (FormattedCharSequence s : foot) {
            g.text(font, s, (int) (cx - font.width(s) * 0.5f), (int) y, -1, true);
            y += 9;
        }
    }
}

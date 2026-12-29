package atlas;

import atlas.stage.Place;
import atlas.stage.Prop;
import atlas.stage.Sets;
import atlas.stage.Stage;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.NoticeWithLinkScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.world.level.validation.ContentValidationException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Every world is an island over the clouds. */
public final class Worlds extends Reel<Worlds.Isle> {
    static final class Isle {
        LevelSummary summary;
        String name;
        String facts;
        String warning;
        FaviconTexture icon;
        CompletableFuture<NativeImage> picture;
        boolean pictured;
        float build;
        float hover;
    }

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy  HH:mm");
    /** Offset from the middle and size. */
    private static final float[][] FAR = {{-34, 9, -46, 0.62f}, {30, 12, -58, 0.7f}, {-15, 17, -80, 0.6f}, {52, -3, -52, 0.8f}, {-58, -5, -62, 0.9f}};
    private CompletableFuture<List<LevelSummary>> pending;
    private String error;
    private boolean leaving;

    public Worlds(Screen parent) {
        super(Component.translatable("selectWorld.title"), parent);
        load();
    }

    @Override
    protected Place place() {
        return Place.WORLDS;
    }

    private void load() {
        try {
            LevelStorageSource source = net.minecraft.client.Minecraft.getInstance().getLevelSource();
            pending = CompletableFuture.supplyAsync(source::findLevelCandidates).thenCompose(source::loadLevelSummaries);
        } catch (LevelStorageException e) {
            error = AtlasLang.t("Dünya klasörü okunamadı");
        }
    }

    @Override
    public void tick() {
        if (pending == null || !pending.isDone()) {
            return;
        }
        try {
            for (LevelSummary s : pending.join()) {
                all.add(isle(s));
            }
        } catch (RuntimeException e) {
            error = AtlasLang.t("Dünya klasörü okunamadı");
        }
        pending = null;
        filter();
    }

    private Isle isle(LevelSummary s) {
        Isle w = new Isle();
        w.summary = s;
        w.name = s.getLevelName() == null || s.getLevelName().isBlank() ? s.getLevelId() : s.getLevelName();
        String mode = s.isHardcore() ? I18n.get("gameMode.hardcore") : I18n.get("gameMode." + s.getGameMode().getName());
        String when = s.getLastPlayed() <= 0 ? "" : DATE.format(Instant.ofEpochMilli(s.getLastPlayed()).atZone(ZoneId.systemDefault()));
        w.facts = mode + "   •   " + when + "   •   " + s.getWorldVersionName().getString()
                + (s.hasCommands() ? "   •   " + AtlasLang.t("Hileler") : "");
        w.warning = s.isLocked() ? AtlasLang.t("Kilitli") : s.requiresManualConversion() ? AtlasLang.t("Dönüştürme Gerekli")
                : !s.isCompatible() ? AtlasLang.t("Uyumsuz Sürüm") : s.isExperimental() ? AtlasLang.t("Deneysel") : "";
        Path icon = s.getIcon();
        if (icon != null) {
            w.picture = CompletableFuture.supplyAsync(() -> {
                try {
                    if (!Files.isRegularFile(icon, LinkOption.NOFOLLOW_LINKS)) {
                        return null;
                    }
                    try (InputStream in = Files.newInputStream(icon)) {
                        return NativeImage.read(in);
                    }
                } catch (IOException e) {
                    return null;
                }
            });
        }
        return w;
    }

    @Override
    protected void init() {
        super.init();
        plates(new Object[]{Mats.EMERALD, Mats.EMERALD, I18n.get("gui.back"), (Runnable) this::onClose},
                new Object[]{Mats.GRASS_TOP, Mats.GRASS, AtlasLang.t("Yeni dünya"), (Runnable) this::create},
                new Object[]{Mats.GOLD, Mats.GOLD, AtlasLang.t("Oyna"), (Runnable) () -> open(selected())},
                new Object[]{Mats.CRAFT_TOP, Mats.CRAFT, I18n.get("selectWorld.edit"), (Runnable) this::edit},
                new Object[]{Mats.LOOM, Mats.LOOM, AtlasLang.t("Kopyala"), (Runnable) this::recreate},
                new Object[]{Mats.TNT_TOP, Mats.TNT, I18n.get("selectWorld.delete"), (Runnable) this::delete});
        refresh();
    }

    @Override
    protected void refresh() {
        if (actions.size() < 6) {
            return;
        }
        LevelSummary s = selected() == null ? null : selected().summary;
        actions.get(2).active = s != null && s.primaryActionActive();
        actions.get(3).active = s != null && s.canEdit();
        actions.get(4).active = s != null && s.canRecreate();
        actions.get(5).active = s != null && s.canDelete();
    }

    @Override
    protected String name(Isle w) {
        return w.name;
    }

    @Override
    protected String empty() {
        return error != null ? error : pending != null ? AtlasLang.t("Adalar yükseliyor...")
                : search.getValue().isBlank() ? AtlasLang.t("Henüz bir dünyan yok") : AtlasLang.t("Böyle bir dünya yok");
    }

    @Override
    protected float radius() {
        return 7.5f;
    }

    @Override
    protected void centre(float o, float[] out) {
        float d = Math.abs(o);
        out[0] = 88 + o * 17.5f * (1 - Math.min(0.35f, d * 0.05f));
        out[1] = 172.0f - Math.min(6, d * 1.8f);
        out[2] = 88 - Math.min(34, d * 11);
    }

    private final float[] at = new float[3];

    @Override
    protected void place(Isle w, float o, float hover, float in) {
        Prop p = Sets.island(w.summary.getLevelId(), w.summary.isHardcore());
        if (p == null || !p.ready()) {
            return;
        }
        w.hover = Motion.ease(w.hover, hover, 9);
        w.build = Motion.none() ? 1 : Math.min(in, w.build + Motion.dt() * 1.4f);
        centre(o, at);
        float front = Motion.clamp01(1 - Math.abs(o));
        float t = Motion.wave();
        p.build = w.build;
        p.matrix.translation(at[0], at[1] + ((float) Math.sin(t * 0.8f + w.name.hashCode()) * 0.35f + front * 0.5f) * Motion.idle() + w.hover * 0.8f, at[2])
                .rotateY(t * 0.10f * Motion.idle() + w.name.hashCode() % 7 + front * 0.5f).scale(0.92f + front * 0.16f + w.hover * 0.05f);
        p.tint.set(1, 1, 1, w.hover * 0.10f);
        Stage.add(p);
    }

    @Override
    protected void world(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Sets.clouds(88, 172, 80);
        // other islands far away, so that the sky is a place and not a backdrop
        for (int i = 0; i < FAR.length; i++) {
            float[] f = FAR[i];
            Prop p = Sets.island("far" + i, false);
            if (p != null && p.ready()) {
                float t = Motion.wave();
                p.build = Motion.outCubic(in(0.2f + i * 0.12f, 1.1f));
                p.matrix.translation(88 + f[0], 172 + f[1] + (float) Math.sin(t * 0.5f + i * 2) * 0.6f * Motion.idle(), 88 + f[2])
                        .rotateY(i * 1.3f + t * 0.03f * Motion.idle()).scale(f[3]);
                p.tint.set(1, 1, 1, 0);
                Stage.add(p);
            }
        }
        super.world(g, mouseX, mouseY);
    }

    @Override
    protected void details(GuiGraphicsExtractor g, Isle w, float cx, float y, float in) {
        Type.draw(g, w.facts, cx, y, 1.0f, Slab.alpha(Paints.SOFT, in), 0.5f);
        if (!w.warning.isEmpty()) {
            Type.draw(g, w.warning, cx, y + 12, 1.0f, Slab.alpha(0xFFFF8A70, in), 0.5f);
        }
        if (w.picture != null && !w.pictured && w.picture.isDone()) {
            w.pictured = true;
            NativeImage image = w.picture.join();
            if (image != null) {
                try {
                    w.icon = FaviconTexture.forWorld(minecraft.getTextureManager(), w.summary.getLevelId());
                    w.icon.upload(image);
                } catch (RuntimeException e) {
                    w.icon = null;
                }
            }
        }
        if (w.icon != null) {
            float half = Math.max(Type.heavyWidth(Type.fitHeavy(w.name, width * 0.7f, 2.1f), 2.1f), Type.width(w.facts, 1)) * 0.5f;
            int x = (int) (cx - half - 46);
            int top = (int) (y - 27);
            Slab.draw(g, Mats.OAK, x - 2, top - 2, 40, 40, 14, 0.8f, in, in);
            if (in > 0.9f) {
                g.blit(RenderPipelines.GUI_TEXTURED, w.icon.textureLocation(), x, top, 0, 0, 36, 36, 36, 36);
            }
        }
    }

    @Override
    public void removed() {
        for (Isle w : all) {
            if (w.icon != null) {
                w.icon.close();
                w.icon = null;
                w.pictured = true;
            }
        }
    }

    // ---- what can be done with a world ---------------------------------------------------------------------------------

    private Screen again() {
        return new Worlds(parent);
    }

    @Override
    protected void open(Isle w) {
        if (w == null || leaving) {
            return;
        }
        if (!w.summary.primaryActionActive()) {
            Sfx.crack();
            Stage.shove(0, 6, 0);
            return;
        }
        Sfx.fly();
        Voyage.toWorld(w.summary.getLevelId(), w.name, w.summary.isHardcore());
        minecraft.createWorldOpenFlows().openWorld(w.summary.getLevelId(), () -> minecraft.gui.setScreen(again()));
    }

    private void create() {
        Sfx.fly();
        CreateWorldScreen.openFresh(minecraft, () -> minecraft.gui.setScreen(again()));
    }

    private void edit() {
        String id = selected().summary.getLevelId();
        LevelStorageSource.LevelStorageAccess access;
        try {
            access = minecraft.getLevelSource().validateAndCreateAccess(id);
        } catch (ContentValidationException e) {
            minecraft.gui.setScreen(NoticeWithLinkScreen.createWorldSymlinkWarningScreen(() -> minecraft.gui.setScreen(again())));
            return;
        } catch (IOException e) {
            SystemToast.onWorldAccessFailure(minecraft, id);
            minecraft.gui.setScreen(again());
            return;
        }
        try {
            minecraft.gui.setScreen(EditWorldScreen.create(minecraft, access, saved -> {
                access.safeClose();
                minecraft.gui.setScreen(again());
            }));
        } catch (IOException e) {
            access.safeClose();
            SystemToast.onWorldAccessFailure(minecraft, id);
            minecraft.gui.setScreen(again());
        }
    }

    private void recreate() {
        try (LevelStorageSource.LevelStorageAccess access = minecraft.getLevelSource().validateAndCreateAccess(selected().summary.getLevelId())) {
            Pair<LevelSettings, WorldCreationContext> old = minecraft.createWorldOpenFlows().recreateWorldData(access);
            WorldCreationContext context = old.getSecond();
            Path packs = CreateWorldScreen.createTempDataPackDirFromExistingWorld(access.getLevelPath(LevelResource.DATAPACK_DIR), minecraft);
            context.validate();
            Runnable go = () -> minecraft.gui.setScreen(CreateWorldScreen.createFromExisting(minecraft,
                    () -> minecraft.gui.setScreen(again()), old.getFirst(), context, packs));
            if (context.options().isOldCustomizedWorld()) {
                minecraft.gui.setScreen(new ConfirmScreen(yes -> {
                    if (yes) {
                        go.run();
                    } else {
                        minecraft.gui.setScreen(again());
                    }
                }, Component.translatable("selectWorld.recreate.customized.title"), Component.translatable("selectWorld.recreate.customized.text"),
                        CommonComponents.GUI_PROCEED, CommonComponents.GUI_CANCEL));
            } else {
                go.run();
            }
        } catch (ContentValidationException e) {
            minecraft.gui.setScreen(NoticeWithLinkScreen.createWorldSymlinkWarningScreen(() -> minecraft.gui.setScreen(again())));
        } catch (Exception e) {
            minecraft.gui.setScreen(new AlertScreen(() -> minecraft.gui.setScreen(again()),
                    Component.translatable("selectWorld.recreate.error.title"), Component.translatable("selectWorld.recreate.error.text")));
        }
    }

    private void delete() {
        LevelSummary s = selected().summary;
        minecraft.gui.setScreen(new ConfirmScreen(yes -> {
            if (yes) {
                minecraft.gui.setScreen(new ProgressScreen(true));
                try (LevelStorageSource.LevelStorageAccess access = minecraft.getLevelSource().createAccess(s.getLevelId())) {
                    access.deleteLevel();
                } catch (IOException e) {
                    SystemToast.onWorldDeleteFailure(minecraft, s.getLevelId());
                }
            }
            minecraft.gui.setScreen(again());
        }, Component.translatable("selectWorld.deleteQuestion"), Component.translatable("selectWorld.deleteWarning", s.getLevelName()),
                Component.translatable("selectWorld.deleteButton"), CommonComponents.GUI_CANCEL));
    }
}

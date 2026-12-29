package atlas;

import atlas.stage.Place;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Places you have marked: name the spot you stand on, follow one of them on the horizon, or forget it. */
public final class Places extends Room {
    private EditBox name;
    private int first;

    public Places(Screen parent) {
        super(Component.literal(AtlasLang.t("Kayıtlı yerler")), parent);
    }

    @Override
    protected Place place() {
        return Place.ANVIL;
    }

    private int rows() {
        return Math.max(1, (height - 150) / 28);
    }

    @Override
    protected void init() {
        int w = Math.min(320, width - 30);
        int x = (width - w) / 2;
        String typed = name == null ? "" : name.getValue();
        name = new EditBox(font, x, 48, w - 92, 22, Component.literal(AtlasLang.t("Yerin adı")));
        name.setHint(Component.literal(AtlasLang.t("Yerin adı")));
        name.setMaxLength(32);
        name.setValue(typed);
        addRenderableWidget(name);
        addRenderableWidget(new Choice(x + w - 86, 48, 86, 22, Choice.Look.PLATE, Mats.GRASS, Mats.GRASS, AtlasLang.t("Buraya koy"), "", () -> {
            AtlasCompass.savePlace(name.getValue());
            name.setValue("");
            rebuildWidgets();
        }));
        List<String> all = AtlasCompass.places();
        first = Math.clamp(first, 0, Math.max(0, all.size() - rows()));
        for (int i = 0; i < rows() && first + i < all.size(); i++) {
            String p = all.get(first + i);
            int y = 82 + i * 28;
            boolean chosen = p.equals(AtlasCompass.selectedPlace());
            int far = AtlasCompass.placeDistance(p);
            String label = p + (far >= 0 ? "   " + far + " m" : "");
            addRenderableWidget(new Choice(x, y, w - 30, 24, Choice.Look.PLATE, chosen ? Mats.EMERALD : Mats.LODESTONE, chosen ? Mats.EMERALD : Mats.LODESTONE, label, "", () -> {
                AtlasCompass.selectPlace(chosen ? null : p);
                rebuildWidgets();
            }));
            addRenderableWidget(new Choice(x + w - 26, y, 26, 24, Choice.Look.CUBE, Mats.TNT, Mats.TNT, I18n.get("selectServer.delete"), "", () -> {
                AtlasCompass.deletePlace(p);
                rebuildWidgets();
            }));
        }
        addRenderableWidget(new Choice(width / 2 - 90, height - 34, 180, 24, Choice.Look.PLATE, Mats.PLANKS, Mats.PLANKS,
                CommonComponents.GUI_DONE.getString(), "", this::onClose));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int to = Math.clamp(first - (int) Math.signum(sy), 0, Math.max(0, AtlasCompass.places().size() - rows()));
        if (to != first) {
            first = to;
            Sfx.notch(0.5f);
            rebuildWidgets();
        }
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        float in = Motion.outCubic(in(0.05f, 0.4f));
        Type.heavy(g, title.getString(), width * 0.5f, 16 - (1 - in) * 20, 2.0f, Slab.alpha(Paints.TEXT, in), 0.5f);
        if (AtlasCompass.places().isEmpty()) {
            Type.draw(g, AtlasLang.t("Henüz işaretli bir yer yok"), width * 0.5f, 100, 1, Slab.alpha(Paints.SOFT, in), 0.5f);
        }
        super.extractRenderState(g, mouseX, mouseY, a);
    }
}

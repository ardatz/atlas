package atlas;

import atlas.stage.Place;
import atlas.stage.Stage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Atlas's own switches: three columns of plates with a lamp each. */
public final class AtlasSettings extends Room {
    private static final Object[][] COLUMNS = {
            {"Arayüz", Atlas.Set.MOTION, "Animasyonlar", Atlas.Set.SOUND, "Dokunma sesleri", Atlas.Set.QUALITY, "Menü dünyası",
                    Atlas.Set.CAMERA, "Menüde kamera", Atlas.Set.MOUSE, "Fare kısayolları", Atlas.Set.FLIGHT, "F5 kamera uçuşu",
                    Atlas.Set.HANDS, "Gerçekçi eller", Atlas.Set.LEAN, "Bakış ağırlığı"},
            {"Oyun ekranı", Atlas.Set.HOTBAR, "Eşya çubuğu", Atlas.Set.VITALS, "Can ve açlık", Atlas.Set.NUMBERS, "Sayılar",
                    Atlas.Set.SATURATION, "Doygunluk", Atlas.Set.EFFECTS, "Etkiler", Atlas.Set.CROSSHAIR, "Nişangâh",
                    Atlas.Set.DURABILITY, "Dayanıklılık", Atlas.Set.INFO, "Konum ve saat"},
            {"Çevre", Atlas.Set.ICONS, "Tek tek kalp ve but", Atlas.Set.HORIZON, "Ufuk pusulası", Atlas.Set.CHAT, "Sohbet", Atlas.Set.TABLIST, "Oyuncu listesi",
                    Atlas.Set.BOSS, "Boss çubuğu", Atlas.Set.SIDEBAR, "Yan tablo", Atlas.Set.SHOULDER, "F5 kamerası", Atlas.Set.VANILLA, "Orijinal Minecraft"}};

    public AtlasSettings(Screen parent) {
        super(Component.literal("Atlas"), parent);
    }

    @Override
    protected Place place() {
        return Place.ANVIL;
    }

    private int columnWidth() {
        return Math.min(190, (width - 56) / 3);
    }

    @Override
    protected void init() {
        int w = columnWidth();
        int x = (width - w * 3 - 20) / 2;
        for (Object[] column : COLUMNS) {
            int y = 68;
            for (int i = 1; i < column.length; i += 2) {
                addRenderableWidget(new Switch(x, y, w, 24, (Atlas.Set) column[i], AtlasLang.t((String) column[i + 1])));
                y += 28;
            }
            x += w + 10;
        }
        Choice layout = new Choice(width / 2 - 164, height - 34, 160, 24, Choice.Look.PLATE, Mats.CARTOGRAPHY_TOP, Mats.CARTOGRAPHY_TOP,
                AtlasLang.t("Ekran düzeni"), "", () -> minecraft.gui.setScreen(new HudEditor(this)));
        layout.textScale = 1.1f;
        layout.setTooltip(Tooltip.create(Component.literal(AtlasLang.t("Ekrandaki göstergeleri sürükleyip istediğin yere koy."))));
        addRenderableWidget(layout);
        Choice done = new Choice(width / 2 + 4, height - 34, 160, 24, Choice.Look.PLATE, Mats.EMERALD, Mats.EMERALD,
                CommonComponents.GUI_DONE.getString(), "", this::onClose);
        done.textScale = 1.1f;
        addRenderableWidget(done);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        Stage.veil(0.06f, 0.15f);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        float in = Motion.outCubic(in(0.05f, 0.45f));
        Type.heavy(g, "ATLAS", 18 - (1 - in) * 30, 13, 2.4f, Slab.alpha(Paints.TEXT, in));
        Type.draw(g, Mods.version(), 22 + Type.heavyWidth("ATLAS", 2.4f), 24, 1.0f, Slab.alpha(Paints.SOFT, in));
        int w = columnWidth();
        int x = (width - w * 3 - 20) / 2;
        for (int c = 0; c < 3; c++) {
            Type.heavy(g, AtlasLang.t((String) COLUMNS[c][0]), x + 2 + c * (w + 10), 52, 1.2f, Slab.alpha(Paints.WARM, in(0.1f + c * 0.08f, 0.3f)));
        }
        super.extractRenderState(g, mouseX, mouseY, a);
    }

    private static final class Switch extends AbstractButton {
        private final Atlas.Set set;
        private final String name;

        Switch(int x, int y, int w, int h, Atlas.Set set, String name) {
            super(x, y, w, h, Component.literal(name));
            this.set = set;
            this.name = name;
            setTooltip(Tooltip.create(Component.literal(AtlasLang.t(about(set)))));
        }

        private static String about(Atlas.Set set) {
            return switch (set) {
                case MOTION -> "Menüler dahil bütün animasyonların miktarı. Kapalı seçilirse hiçbir şey kıpırdamaz.";
                case SOUND -> "Atlas düğmelerine ve anahtarlarına dokununca çıkan sesler.";
                case QUALITY -> "Menülerin arkasındaki dünyanın görüntü kalitesi. Menüde kasma olursa düşür.";
                case CAMERA -> "Oyunu duraklatınca ya da envanteri açınca kamera hareket eder.";
                case MOUSE -> "Sandık ve envanterde sürükleyerek ve tekerlekle hızlıca eşya taşı.";
                case FLIGHT -> "F5'e basınca kamera bir anda geçmek yerine yeni yerine uçar.";
                case HANDS -> "Elindeki eşyayı ve kalkanı gerçekten tutan bir kol gösterir.";
                case LEAN -> "Yana yürürken görüntü hafif eğilir, yere inince hafif çöker.";
                case HOTBAR -> "Eşya çubuğunun Atlas görünümü. Kapalıyken oyunun kendi çubuğu gelir.";
                case VITALS -> "Can, açlık, zırh ve havanın Atlas görünümü. Kapalıyken oyununki gelir.";
                case NUMBERS -> "Can ve açlık çubuklarının üstünde değeri sayıyla yazar.";
                case SATURATION -> "Gizli tokluğu açlık göstergesinin çevresinde altın renkle gösterir.";
                case EFFECTS -> "İksir etkilerinin Atlas görünümü. Kapalıyken oyununki gelir.";
                case CROSSHAIR -> "Atlas nişangâhı. Kapalıyken oyununki gelir.";
                case DURABILITY -> "Eşyaların kalan dayanıklılığını sayıyla gösterir.";
                case INFO -> "Sol üstte saati ve bulunduğun konumu gösterir.";
                case ICONS -> "Çubuk yerine kalpleri ve butları tek tek gösterir.";
                case HORIZON -> "Üstte yönleri ve kayıtlı yerlerini gösteren pusula şeridi.";
                case CHAT -> "Sohbetin Atlas görünümü. Kapalıyken oyununki gelir.";
                case TABLIST -> "Tab ile açılan oyuncu listesinin Atlas görünümü.";
                case BOSS -> "Boss can çubuğunun Atlas görünümü.";
                case SIDEBAR -> "Sağdaki puan tablosunun Atlas görünümü.";
                case SHOULDER -> "Arkadan bakışta (F5) kameranın yeri: sağ omuz, sol omuz ya da oyundaki gibi tam arkada. Nişangâh gerçekten vuracağın yeri gösterir.";
                case VANILLA -> "Atlas'ı tamamen kenara çeker, bütün arayüz oyunun kendisine döner.";
            };
        }

        private String value() {
            return switch (set) {
                case MOTION -> AtlasLang.t(set.get() == 0 ? "Kapalı" : set.get() == 1 ? "Azaltılmış" : set.get() == 2 ? "Orta" : "Tam");
                case QUALITY -> AtlasLang.t(set.get() == 0 ? "Otomatik" : set.get() == 1 ? "Düşük" : set.get() == 2 ? "Orta" : "Yüksek");
                case SHOULDER -> AtlasLang.t(set.get() == 0 ? "Normal" : set.get() == 1 ? "Sağ omuz" : "Sol omuz");
                default -> "";
            };
        }

        @Override
        public Component getMessage() {
            String v = value();
            return Component.literal(name + ": " + (v.isEmpty() ? I18n.get(set.on() ? "options.on" : "options.off") : v));
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
            Feel f = Paints.feel(this);
            float lit = Motion.clamp01(f.value.value);
            Paints.button(g, f, getX(), getY(), width, height, true, 1);
            Paints.lamp(g, f, getX() + 15, getY() + height * 0.5f, 11, set.on() || set == Atlas.Set.QUALITY, f.content());
            String v = value();
            float right = v.isEmpty() ? 6 : Type.width(v, 1) + 12;
            Type.draw(g, Type.fit(name, width - 32 - right, 1), getX() + 30, getY() + height * 0.5f - 4, 1.0f,
                    Slab.alpha(Slab.mix(0xFFA5A8B4, Paints.TEXT, lit), f.content()));
            if (!v.isEmpty()) {
                Type.draw(g, v, getX() + width - 7, getY() + height * 0.5f - 4, 1.0f, Slab.alpha(Paints.WARM, f.content()), 1.0f);
            }
            handleCursor(g);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            set.next();
            if (set.on()) {
                Sfx.on();
            } else {
                Sfx.off();
            }
            if (set == Atlas.Set.VANILLA) {
                Vanilla.changed();
            }
        }

        @Override
        public void playDownSound(net.minecraft.client.sounds.SoundManager manager) {
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}

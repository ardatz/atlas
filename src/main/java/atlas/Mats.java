package atlas;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

/** The block textures the interface is built from; they come from the game and follow the resource pack. */
public enum Mats {
    PANEL("polished_deepslate", 0xFF8C93A6),
    TILES("deepslate_tiles", 0xFF9AA0B0),
    BRICKS("deepslate_bricks", 0xFFA2A8BA),
    DARK("polished_blackstone", 0xFF9A95A8),
    BASALT("smooth_basalt", 0xFFB9BCCB),
    STONE("smooth_stone", 0xFFFFFFFF),
    QUARTZ("quartz_block_bottom", 0xFFFFFFFF),
    OAK("stripped_oak_log", 0xFFFFFFFF),
    SPRUCE("spruce_planks", 0xFFFFFFFF),
    PLANKS("oak_planks", 0xFFFFFFFF),
    COPPER("copper_block", 0xFFFFFFFF),
    COPPER1("exposed_copper", 0xFFFFFFFF),
    COPPER2("weathered_copper", 0xFFFFFFFF),
    OXIDE("oxidized_copper", 0xFFFFFFFF),
    GOLD("gold_block", 0xFFFFFFFF),
    EMERALD("emerald_block", 0xFFFFFFFF),
    DIAMOND("diamond_block", 0xFFFFFFFF),
    LAPIS("lapis_block", 0xFFFFFFFF),
    REDSTONE("redstone_block", 0xFFFFFFFF),
    AMETHYST("amethyst_block", 0xFFFFFFFF),
    IRON("iron_block", 0xFFFFFFFF),
    NETHERITE("netherite_block", 0xFFFFFFFF),
    OBSIDIAN("obsidian", 0xFFFFFFFF),
    PORTAL("nether_portal", 0xFFFFFFFF),
    LAVA("lava_still", 0xFFFFFFFF),
    WATER("water_still", 0xFF3F9BFF),
    ICE("packed_ice", 0xFFFFFFFF),
    BLUE_ICE("blue_ice", 0xFFFFFFFF),
    SEA("sea_lantern", 0xFFFFFFFF),
    LAMP("redstone_lamp_on", 0xFFFFFFFF),
    LAMP_OFF("redstone_lamp", 0xFFFFFFFF),
    GLOW("glowstone", 0xFFFFFFFF),
    FROG("ochre_froglight_side", 0xFFFFFFFF),
    SHROOM("shroomlight", 0xFFFFFFFF),
    MAGMA("magma", 0xFFFFFFFF),
    HAY("hay_block_side", 0xFFFFFFFF),
    HONEY("honeycomb_block", 0xFFFFFFFF),
    NOTE("note_block", 0xFFFFFFFF),
    JUKEBOX("jukebox_side", 0xFFFFFFFF),
    JUKEBOX_TOP("jukebox_top", 0xFFFFFFFF),
    BOOKS("bookshelf", 0xFFFFFFFF),
    CRAFT_TOP("crafting_table_top", 0xFFFFFFFF),
    CRAFT("crafting_table_front", 0xFFFFFFFF),
    FURNACE("furnace_front_on", 0xFFFFFFFF),
    LOOM("loom_front", 0xFFFFFFFF),
    CARTOGRAPHY("cartography_table_side3", 0xFFFFFFFF),
    CARTOGRAPHY_TOP("cartography_table_top", 0xFFFFFFFF),
    OBSERVER("observer_front", 0xFFFFFFFF),
    PISTON("piston_side", 0xFFFFFFFF),
    PISTON_TOP("piston_top", 0xFFFFFFFF),
    TNT("tnt_side", 0xFFFFFFFF),
    TNT_TOP("tnt_top", 0xFFFFFFFF),
    COMMAND("command_block_front", 0xFFFFFFFF),
    BEE("beehive_front_honey", 0xFFFFFFFF),
    LODESTONE("lodestone_top", 0xFFFFFFFF),
    TARGET("target_top", 0xFFFFFFFF),
    MOSS("moss_block", 0xFFFFFFFF),
    GRASS_TOP("grass_block_top", 0xFF86C765),
    GRASS("grass_block_side", 0xFFFFFFFF),
    END_TOP("end_portal_frame_top", 0xFFFFFFFF),
    END("end_portal_frame_side", 0xFFFFFFFF),
    /** Not a block: drawn as two player heads. */
    HEADS("terracotta", 0xFFFFFFFF),
    BARREL_TOP("barrel_top", 0xFFFFFFFF),
    BARREL("barrel_side", 0xFFFFFFFF),
    PURPUR("purpur_block", 0xFFFFFFFF),
    /** Not a block texture: drawn as planks with an iron latch. */
    CHEST("oak_planks", 0xFFD9A25C),
    /** The same planks with the red of the redstone in them. */
    TRAPPED("oak_planks", 0xFFE58A62),
    SHULKER("shulker_box", 0xFFFFFFFF),
    SHULKER_WHITE("white_shulker_box", 0xFFFFFFFF),
    SHULKER_ORANGE("orange_shulker_box", 0xFFFFFFFF),
    SHULKER_MAGENTA("magenta_shulker_box", 0xFFFFFFFF),
    SHULKER_LIGHT_BLUE("light_blue_shulker_box", 0xFFFFFFFF),
    SHULKER_YELLOW("yellow_shulker_box", 0xFFFFFFFF),
    SHULKER_LIME("lime_shulker_box", 0xFFFFFFFF),
    SHULKER_PINK("pink_shulker_box", 0xFFFFFFFF),
    SHULKER_GRAY("gray_shulker_box", 0xFFFFFFFF),
    SHULKER_LIGHT_GRAY("light_gray_shulker_box", 0xFFFFFFFF),
    SHULKER_CYAN("cyan_shulker_box", 0xFFFFFFFF),
    SHULKER_PURPLE("purple_shulker_box", 0xFFFFFFFF),
    SHULKER_BLUE("blue_shulker_box", 0xFFFFFFFF),
    SHULKER_BROWN("brown_shulker_box", 0xFFFFFFFF),
    SHULKER_GREEN("green_shulker_box", 0xFFFFFFFF),
    SHULKER_RED("red_shulker_box", 0xFFFFFFFF),
    SHULKER_BLACK("black_shulker_box", 0xFFFFFFFF),
    CRAFT_SIDE("crafting_table_side", 0xFFFFFFFF),
    LOOM_TOP("loom_top", 0xFFFFFFFF),
    LOOM_SIDE("loom_side", 0xFFFFFFFF),
    CARTOGRAPHY_SIDE("cartography_table_side1", 0xFFFFFFFF),
    OBSERVER_TOP("observer_top", 0xFFFFFFFF),
    OBSERVER_SIDE("observer_side", 0xFFFFFFFF),
    COMMAND_SIDE("command_block_side", 0xFFFFFFFF),
    LODESTONE_SIDE("lodestone_side", 0xFFFFFFFF),
    TARGET_SIDE("target_side", 0xFFFFFFFF),
    HAY_TOP("hay_block_top", 0xFFFFFFFF),
    FROG_TOP("ochre_froglight_top", 0xFFFFFFFF),
    FURNACE_TOP("furnace_top", 0xFFFFFFFF),
    FURNACE_SIDE("furnace_side", 0xFFFFFFFF),
    BEE_TOP("beehive_end", 0xFFFFFFFF),
    BEE_SIDE("beehive_side", 0xFFFFFFFF),
    OAK_TOP("stripped_oak_log_top", 0xFFFFFFFF),
    DIRT("dirt", 0xFFFFFFFF),
    SCULK("sculk", 0xFFFFFFFF),
    WOOL("white_wool", 0xFFFFFFFF),
    CONCRETE("white_concrete", 0xFFFFFFFF),
    CRACK0("destroy_stage_2", 0xFFFFFFFF),
    CRACK1("destroy_stage_5", 0xFFFFFFFF),
    CRACK2("destroy_stage_8", 0xFFFFFFFF);

    public final Identifier id;
    public final int tint;
    private TextureAtlasSprite sprite;

    private static TextureAtlas atlas;
    private static Object seen;

    Mats(String path, int tint) {
        this.id = Identifier.withDefaultNamespace("block/" + path);
        this.tint = tint;
    }

    /** What the block has on its lid where one name was given for the whole of it. */
    public Mats lid() {
        return switch (this) {
            case LODESTONE_SIDE -> LODESTONE;
            case TARGET_SIDE -> TARGET;
            case LOOM -> LOOM_TOP;
            case OBSERVER -> OBSERVER_TOP;
            case COMMAND -> COMMAND_SIDE;
            case BOOKS -> PLANKS;
            case HAY -> HAY_TOP;
            case FROG -> FROG_TOP;
            case FURNACE -> FURNACE_TOP;
            case BEE -> BEE_TOP;
            case OAK -> OAK_TOP;
            case JUKEBOX -> JUKEBOX_TOP;
            case CRAFT -> CRAFT_TOP;
            case CARTOGRAPHY -> CARTOGRAPHY_TOP;
            case GRASS -> GRASS_TOP;
            default -> this;
        };
    }

    /** What the block has on its sides where one name was given for the whole of it. */
    public Mats body() {
        return this == LODESTONE ? LODESTONE_SIDE : this == TARGET ? TARGET_SIDE : this;
    }

    /** The other three sides of a block that has a face. */
    public Mats flank() {
        return switch (this) {
            case LOOM -> LOOM_SIDE;
            case OBSERVER -> OBSERVER_SIDE;
            case COMMAND -> COMMAND_SIDE;
            case FURNACE -> FURNACE_SIDE;
            case BEE -> BEE_SIDE;
            case CRAFT -> CRAFT_SIDE;
            case CARTOGRAPHY -> CARTOGRAPHY_SIDE;
            default -> this;
        };
    }

    /** The block atlas, or null before the game has loaded its textures. */
    public static TextureAtlas atlas() {
        long frame = Motion.frameId();
        if (frame != checked) {
            checked = frame;
            check();
        }
        return atlas;
    }

    private static long checked = -1;

    private static void check() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        AbstractTexture t = mc.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
        if (t instanceof TextureAtlas a && ready(mc)) {
            Object view = a.getTextureView();
            if (view != seen) {
                seen = view;
                for (Mats m : values()) {
                    m.sprite = a.getSprite(m.id);
                }
            }
            atlas = a;
        } else {
            atlas = null;
        }
    }

    private static boolean ready(Minecraft mc) {
        try {
            AbstractTexture t = mc.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
            return t instanceof TextureAtlas a && a.getTextureView() != null && a.getSprite(Identifier.withDefaultNamespace("block/stone")) != a.missingSprite();
        } catch (IllegalStateException notLoaded) {
            return false;
        }
    }

    public TextureAtlasSprite sprite() {
        return atlas() == null ? null : sprite;
    }
}

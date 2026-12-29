package atlas.stage;

/** The blocks the menu world is made of: their textures, colour and how they behave in light. */
enum Vox {
    AIR(null, null, null, 0xFFFFFF, 0, 0),
    GRASS("grass_block_top", "grass_block_side", "dirt", 0x7FBF52, 0, 0),
    DIRT("dirt", null, null, 0xFFFFFF, 0, 0),
    PATH("dirt_path_top", "dirt_path_side", "dirt", 0xFFFFFF, 0, 0),
    STONE("stone", null, null, 0xFFFFFF, 0, 0),
    COBBLE("cobblestone", null, null, 0xFFFFFF, 0, 0),
    MOSSY("mossy_cobblestone", null, null, 0xFFFFFF, 0, 0),
    ANDESITE("andesite", null, null, 0xFFFFFF, 0, 0),
    SNOW("snow", null, null, 0xFFFFFF, 0, 0),
    SAND("sand", null, null, 0xFFFFFF, 0, 0),
    GRAVEL("gravel", null, null, 0xFFFFFF, 0, 0),
    OAK_LOG("oak_log_top", "oak_log", "oak_log_top", 0xFFFFFF, 0, 0),
    SPRUCE_LOG("spruce_log_top", "spruce_log", "spruce_log_top", 0xFFFFFF, 0, 0),
    BIRCH_LOG("birch_log_top", "birch_log", "birch_log_top", 0xFFFFFF, 0, 0),
    OAK_LEAF("oak_leaves", null, null, 0x6DB03A, 0, 2),
    SPRUCE_LEAF("spruce_leaves", null, null, 0x5E8F5E, 0, 2),
    BIRCH_LEAF("birch_leaves", null, null, 0xB9C44A, 0, 2),
    CHERRY_LEAF("cherry_leaves", null, null, 0xFFFFFF, 0, 2),
    AZALEA("flowering_azalea_leaves", null, null, 0xFFFFFF, 0, 2),
    PLANKS("oak_planks", null, null, 0xFFFFFF, 0, 0),
    SPRUCE_PLANKS("spruce_planks", null, null, 0xFFFFFF, 0, 0),
    DARK_PLANKS("dark_oak_planks", null, null, 0xFFFFFF, 0, 0),
    GLASS("yellow_stained_glass", null, null, 0xFFE9B0, 13, 4),
    LANTERN("ochre_froglight_top", "ochre_froglight_side", null, 0xFFFFFF, 15, 4),
    GLOW("glowstone", null, null, 0xFFFFFF, 15, 4),
    SHROOM("shroomlight", null, null, 0xFFFFFF, 15, 4),
    LAMP("redstone_lamp_on", null, null, 0xFFFFFF, 14, 4),
    SEA("sea_lantern", null, null, 0xFFFFFF, 15, 4),
    LAVA("lava_still", null, null, 0xFFFFFF, 15, 4),
    MAGMA("magma", null, null, 0xFFFFFF, 7, 4),
    CAMPFIRE("campfire_log_lit", null, null, 0xFFFFFF, 15, 4),
    WATER("water_still", null, null, 0x3F8FD8, 0, 3),
    QUARTZ("quartz_block_top", "quartz_block_side", "quartz_block_bottom", 0xFFFFFF, 0, 0),
    CALCITE("calcite", null, null, 0xFFFFFF, 0, 0),
    MOSS("moss_block", null, null, 0xFFFFFF, 0, 0),
    COPPER("cut_copper", null, null, 0xFFFFFF, 0, 0),
    OXIDE("oxidized_cut_copper", null, null, 0xFFFFFF, 0, 0),
    GOLD("gold_block", null, null, 0xFFFFFF, 0, 0),
    DEEP("deepslate_top", "deepslate", "deepslate_top", 0xFFFFFF, 0, 0),
    DEEP_TILE("deepslate_tiles", null, null, 0xFFFFFF, 0, 0),
    DEEP_BRICK("deepslate_bricks", null, null, 0xFFFFFF, 0, 0),
    DEEP_POLISH("polished_deepslate", null, null, 0xFFFFFF, 0, 0),
    TUFF("tuff", null, null, 0xFFFFFF, 0, 0),
    BLACK("blackstone_top", "blackstone", "blackstone_top", 0xFFFFFF, 0, 0),
    BLACK_BRICK("polished_blackstone_bricks", null, null, 0xFFFFFF, 0, 0),
    GILDED("gilded_blackstone", null, null, 0xFFFFFF, 0, 0),
    BASALT("basalt_top", "basalt_side", "basalt_top", 0xFFFFFF, 0, 0),
    OBSIDIAN("obsidian", null, null, 0xFFFFFF, 0, 0),
    CRYING("crying_obsidian", null, null, 0xFFFFFF, 9, 0),
    WARPED("warped_nylium", "warped_nylium_side", "netherrack", 0xFFFFFF, 0, 0),
    WARPED_STEM("warped_stem_top", "warped_stem", "warped_stem_top", 0xFFFFFF, 0, 0),
    WARPED_CAP("warped_wart_block", null, null, 0xFFFFFF, 0, 0),
    PORTAL("nether_portal", null, null, 0xFFFFFF, 11, 4),
    AMETHYST("amethyst_block", null, null, 0xFFFFFF, 3, 0),
    IRON("iron_block", null, null, 0xFFFFFF, 0, 0),
    WHITE("white_concrete", null, null, 0xFFFFFF, 0, 0),
    PISTON("piston_top", "piston_side", "piston_bottom", 0xFFFFFF, 0, 0),
    SMOOTH("smooth_stone", null, null, 0xFFFFFF, 0, 0),
    OBSERVER("observer_top", "observer_front", null, 0xFFFFFF, 0, 0),
    JUKEBOX("jukebox_top", "jukebox_side", null, 0xFFFFFF, 0, 0),
    CRAFTING("crafting_table_top", "crafting_table_front", "oak_planks", 0xFFFFFF, 0, 0),
    LOOM("loom_top", "loom_front", "loom_bottom", 0xFFFFFF, 0, 0),
    BOOKS("oak_planks", "bookshelf", "oak_planks", 0xFFFFFF, 0, 0),
    CARTOGRAPHY("cartography_table_top", "cartography_table_side3", null, 0xFFFFFF, 0, 0),
    TARGET("target_top", "target_side", null, 0xFFFFFF, 0, 0),
    LODESTONE("lodestone_top", "lodestone_side", null, 0xFFFFFF, 0, 0),
    EMERALD("emerald_block", null, null, 0xFFFFFF, 0, 0),
    COMMAND("command_block_side", "command_block_front", null, 0xFFFFFF, 0, 0),
    TALL("short_grass", null, null, 0x7FBF52, 0, 1),
    FERN("fern", null, null, 0x6FAF52, 0, 1),
    POPPY("poppy", null, null, 0xFFFFFF, 0, 1),
    DAISY("oxeye_daisy", null, null, 0xFFFFFF, 0, 1),
    CORN("cornflower", null, null, 0xFFFFFF, 0, 1),
    TULIP("orange_tulip", null, null, 0xFFFFFF, 0, 1),
    REED("sugar_cane", null, null, 0x9FCF6A, 0, 1),
    ROOTS("warped_roots", null, null, 0xFFFFFF, 0, 1),
    CLUSTER("amethyst_cluster", null, null, 0xFFFFFF, 6, 1),
    FIRE("campfire_fire", null, null, 0xFFFFFF, 0, 5),
    TORCH("torch", null, null, 0xFFFFFF, 14, 5);

    static final Vox[] ALL = values();
    final String top;
    final String side;
    final String bottom;
    final int tint;
    final int light;
    /** 0 solid, 1 plant, 2 leaves, 3 water, 4 glowing, 5 glowing plant. */
    final int kind;

    Vox(String top, String side, String bottom, int tint, int light, int kind) {
        this.top = top;
        this.side = side == null ? top : side;
        this.bottom = bottom == null ? this.side : bottom;
        this.tint = tint;
        this.light = light;
        this.kind = kind;
    }

    boolean solid() {
        return this != AIR && (kind == 0 || kind == 2 || kind == 4);
    }

    boolean plant() {
        return kind == 1 || kind == 5;
    }
}

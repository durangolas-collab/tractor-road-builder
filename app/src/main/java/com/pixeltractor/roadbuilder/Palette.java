package com.pixeltractor.roadbuilder;

/** Fixed pixel-art palette. Everything in the game uses these colours only. */
public final class Palette {
    public static final int SKY_0 = 0xFF7ec0e8;
    public static final int SKY_1 = 0xFF8fd0ef;
    public static final int SKY_2 = 0xFFa3dcf4;
    public static final int SKY_3 = 0xFFb9e7f8;
    public static final int SUN = 0xFFfff3b0;
    public static final int SUN_GLOW = 0xFFffe27a;

    public static final int CLOUD = 0xFFf4fbff;
    public static final int CLOUD_SHADE = 0xFFc9e3f2;
    public static final int HILL_FAR = 0xFF6ba896;
    public static final int HILL_FAR_DARK = 0xFF528d7f;
    public static final int HILL_NEAR = 0xFF4e8d6a;
    public static final int HILL_NEAR_DARK = 0xFF3d7458;

    public static final int DIRT = 0xFF8c5a35;
    public static final int DIRT_DARK = 0xFF6b4227;
    public static final int DIRT_LIGHT = 0xFFa86c40;
    public static final int DIRT_SPECK = 0xFFc08a54;
    public static final int GRASS = 0xFF5fae52;
    public static final int GRASS_DARK = 0xFF3f7d3c;
    public static final int GRASS_LIGHT = 0xFF87cc6b;

    public static final int ROCK = 0xFF8d96a1;
    public static final int ROCK_DARK = 0xFF606a78;
    public static final int ROCK_LIGHT = 0xFFb6bfc8;
    public static final int ROCK_CRACK = 0xFF4b5461;

    public static final int MUD = 0xFF6b4a32;
    public static final int MUD_DARK = 0xFF4d3424;

    public static final int PIPE = 0xFF3f8c95;
    public static final int PIPE_DARK = 0xFF245c68;
    public static final int PIPE_LIGHT = 0xFF79c3c3;
    public static final int PIPE_RIVET = 0xFFd8e8df;

    public static final int ROAD = 0xFF5d6470;
    public static final int ROAD_DARK = 0xFF3d444e;
    public static final int ROAD_LIGHT = 0xFF828b96;
    public static final int ROAD_LINE = 0xFFe8d98a;

    public static final int WATER = 0xFF2f7fc4;
    public static final int WATER_DARK = 0xFF1f5896;
    public static final int WATER_LIGHT = 0xFF55b3e0;
    public static final int FOAM = 0xFFd5f2ff;

    public static final int WHITE = 0xFFFFFFFF;
    public static final int BLACK = 0xFF000000;
    public static final int TEXT = 0xFFf7f0d8;
    public static final int TEXT_SHADOW = 0xFF26303a;
    public static final int PANEL = 0xFF202a35;
    public static final int PANEL_LIGHT = 0xFF334554;
    public static final int ACCENT = 0xFFf2c14e;
    public static final int ACCENT_DARK = 0xFFa97b28;
    public static final int GOOD = 0xFF6fdc7c;
    public static final int BAD = 0xFFe8695c;

    /** Particle colours, indexed by particle type. */
    public static final int[] PARTICLE = {
            DIRT,           // 0 dirt
            ROCK_LIGHT,     // 1 rock
            WATER_LIGHT,    // 2 water
            DIRT_SPECK,     // 3 dust
            CLOUD_SHADE,    // 4 smoke
            SUN_GLOW,       // 5 spark
            PIPE_LIGHT,     // 6 debris
            FOAM            // 7 splash
    };

    public static int alpha(int color, int a) {
        return (color & 0x00ffffff) | ((a & 0xff) << 24);
    }

    private Palette() {
    }
}

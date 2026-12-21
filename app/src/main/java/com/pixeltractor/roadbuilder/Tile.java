package com.pixeltractor.roadbuilder;

/** Terrain tile identifiers. */
public final class Tile {
    public static final int AIR = 0;
    public static final int DIRT = 1;
    public static final int GRASS = 2;
    public static final int ROCK = 3;
    public static final int WATER = 4;   // decorative water seat, actual water lives in the fluid grid
    public static final int PIPE = 5;
    public static final int ROAD = 6;
    public static final int MUD = 7;
    public static final int BEDROCK = 8;
    public static final int RAMP_UP = 9;    // rises towards the right
    public static final int RAMP_DOWN = 10; // descends towards the right

    private Tile() {
    }

    public static boolean isSolid(int tile) {
        return tile == DIRT || tile == GRASS || tile == ROCK || tile == PIPE
                || tile == ROAD || tile == MUD || tile == BEDROCK
                || tile == RAMP_UP || tile == RAMP_DOWN;
    }

    public static boolean isDiggable(int tile) {
        return tile == DIRT || tile == GRASS || tile == ROCK || tile == ROAD
                || tile == MUD || tile == PIPE || tile == RAMP_UP || tile == RAMP_DOWN;
    }

    public static boolean isRamp(int tile) {
        return tile == RAMP_UP || tile == RAMP_DOWN;
    }

    public static boolean isSoil(int tile) {
        return tile == DIRT || tile == GRASS || tile == MUD;
    }

    /** Number of drill hits needed to remove a tile. */
    public static int hardness(int tile) {
        switch (tile) {
            case DIRT:
            case GRASS:
            case MUD:
                return 2;
            case ROAD:
            case RAMP_UP:
            case RAMP_DOWN:
                return 3;
            case PIPE:
                return 4;
            case ROCK:
                return 7;
            default:
                return Integer.MAX_VALUE;
        }
    }
}

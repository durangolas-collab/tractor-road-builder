package com.pixeltractor.roadbuilder;

import java.util.Random;

/**
 * Tile world with destructible terrain, sloped platforms and a cellular fluid
 * simulation. Water lives in the fluid grid; solid tiles block it completely.
 */
public final class World {
    public static final int MAX_WATER = 1000;

    public final LevelConfig config;
    public final int w;
    public final int h;
    public final int[] tiles;
    public final int[] water;
    public final float[] hp;
    public final int[] surface;

    private final Random random;
    private int tick;

    public World(LevelConfig config) {
        this.config = config;
        this.w = config.width;
        this.h = GameConstants.WORLD_H;
        this.tiles = new int[w * h];
        this.water = new int[w * h];
        this.hp = new float[w * h];
        this.surface = new int[w];
        this.random = new Random(config.seed);
        generate();
    }

    private boolean inRiver(int x) {
        for (int[] r : config.rivers) {
            if (x >= r[0] && x <= r[1]) {
                return true;
            }
        }
        return false;
    }

    private void generate() {
        for (int x = 0; x < w; x++) {
            int top;
            if (x < 14 || x > w - 14) {
                top = 23;
            } else {
                top = 23
                        + (int) (Math.sin(x * 0.11 + config.seed) * 1.8f)
                        + (int) (Math.sin(x * 0.037 + 1.3f + config.seed * 0.01) * 2.2f)
                        + random.nextInt(2);
            }
            if (inRiver(x)) {
                int bed = 31;
                for (int y = top; y < h; y++) {
                    int t = y >= bed ? Tile.ROCK : Tile.AIR;
                    tiles[y * w + x] = t;
                    hp[y * w + x] = Tile.hardness(t);
                }
                for (int y = 25; y < bed; y++) {
                    water[y * w + x] = MAX_WATER;
                }
                surface[x] = bed;
            } else {
                for (int y = top; y < h; y++) {
                    int t = Tile.DIRT;
                    if (y == top) {
                        t = Tile.GRASS;
                    } else if (y >= h - 2) {
                        t = Tile.BEDROCK;
                    } else if (y > top + 6 && random.nextFloat() < config.rockChance) {
                        t = Tile.ROCK;
                    }
                    tiles[y * w + x] = t;
                    hp[y * w + x] = Tile.hardness(t);
                }
                if (x > 16 && x < w - 16 && random.nextFloat() < config.rockChance * 0.6f) {
                    tiles[top * w + x] = Tile.ROCK;
                    hp[top * w + x] = Tile.hardness(Tile.ROCK);
                }
                surface[x] = top;
            }
        }

        for (int x = 4; x <= 14; x++) {
            int i = surface[x] * w + x;
            tiles[i] = Tile.ROAD;
            hp[i] = Tile.hardness(Tile.ROAD);
        }
        for (int x = w - 13; x <= w - 5; x++) {
            int i = surface[x] * w + x;
            tiles[i] = Tile.ROAD;
            hp[i] = Tile.hardness(Tile.ROAD);
        }
        for (int x = 76; x < 88 && x < w - 16; x++) {
            int sy = surface[x];
            if (sy > 0 && sy < h) {
                int i = sy * w + x;
                tiles[i] = Tile.MUD;
                hp[i] = Tile.hardness(Tile.MUD);
            }
        }
    }

    public int get(int x, int y) {
        if (x < 0 || x >= w || y < 0 || y >= h) {
            return Tile.BEDROCK;
        }
        return tiles[y * w + x];
    }

    public int waterAt(int x, int y) {
        if (x < 0 || x >= w || y < 0 || y >= h) {
            return 0;
        }
        return water[y * w + x];
    }

    public float damageRatio(int x, int y) {
        if (x < 0 || x >= w || y < 0 || y >= h) {
            return 0f;
        }
        int i = y * w + x;
        int max = Tile.hardness(tiles[i]);
        if (max == Integer.MAX_VALUE || hp[i] <= 0) {
            return 0f;
        }
        return 1f - hp[i] / max;
    }

    /** Top surface pixel Y of a sloped tile at the given world X. */
    public float rampSurfaceY(int tx, int ty, float px) {
        float local = px - tx * GameConstants.TILE;
        if (local < 0) {
            local = 0;
        }
        if (local > GameConstants.TILE) {
            local = GameConstants.TILE;
        }
        int t = get(tx, ty);
        if (t == Tile.RAMP_UP) {
            return ty * GameConstants.TILE + GameConstants.TILE - local;
        }
        if (t == Tile.RAMP_DOWN) {
            return ty * GameConstants.TILE + local;
        }
        return ty * GameConstants.TILE;
    }

    public boolean isSolidPixel(float px, float py) {
        int tx = (int) Math.floor(px / GameConstants.TILE);
        int ty = (int) Math.floor(py / GameConstants.TILE);
        if (tx < 0 || tx >= w || ty >= h) {
            return true;
        }
        if (ty < 0) {
            return false;
        }
        int t = tiles[ty * w + tx];
        if (Tile.isRamp(t)) {
            return py >= rampSurfaceY(tx, ty, px);
        }
        return Tile.isSolid(t);
    }

    public boolean isWaterPixel(float px, float py) {
        int tx = (int) Math.floor(px / GameConstants.TILE);
        int ty = (int) Math.floor(py / GameConstants.TILE);
        if (tx < 0 || tx >= w || ty < 0 || ty >= h) {
            return false;
        }
        int i = ty * w + tx;
        return tiles[i] == Tile.AIR && water[i] > 120;
    }

    public int groundY(int tx) {
        if (tx < 0) {
            tx = 0;
        }
        if (tx >= w) {
            tx = w - 1;
        }
        return surface[tx] * GameConstants.TILE;
    }

    /** Consecutive solid tiles below a given tile coordinate. */
    public int supportBelow(int tx, int ty) {
        int count = 0;
        for (int y = ty; y < h && count < 8; y++) {
            if (!Tile.isSolid(get(tx, y))) {
                break;
            }
            count++;
        }
        return count;
    }

    public int dig(int tx, int ty, float power) {
        if (tx < 0 || tx >= w || ty < 0 || ty >= h) {
            return -1;
        }
        int i = ty * w + tx;
        int tile = tiles[i];
        if (tile == Tile.AIR) {
            if (water[i] > 0) {
                int removed = (int) Math.min(water[i], power * 400f);
                if (removed < 1 && water[i] > 0) {
                    removed = 1;
                }
                water[i] -= removed;
                return Tile.WATER;
            }
            return -1;
        }
        if (tile == Tile.BEDROCK) {
            return -1;
        }
        hp[i] -= power;
        if (hp[i] > 0) {
            return tile;
        }
        tiles[i] = Tile.AIR;
        hp[i] = 0;
        if (ty <= surface[tx]) {
            rebuildSurface(tx);
        }
        return tile;
    }

    /** Places a horizontal pipe or one of the two sloped platforms. */
    public boolean placePlatform(int tx, int ty, int type) {
        if (type != Tile.PIPE && type != Tile.RAMP_UP && type != Tile.RAMP_DOWN) {
            return false;
        }
        if (tx < 0 || tx >= w || ty < 0 || ty >= h) {
            return false;
        }
        int i = ty * w + tx;
        if (tiles[i] != Tile.AIR) {
            return false;
        }
        tiles[i] = type;
        hp[i] = Tile.hardness(type);
        water[i] = 0;
        if (ty <= surface[tx]) {
            rebuildSurface(tx);
        }
        return true;
    }

    public boolean placePipe(int tx, int ty) {
        return placePlatform(tx, ty, Tile.PIPE);
    }

    private void rebuildSurface(int x) {
        int y = 0;
        while (y < h && !Tile.isSolid(tiles[y * w + x])) {
            y++;
        }
        surface[x] = y;
    }

    /** Advances the water grid one step. Called at a fixed 20 Hz from the game loop. */
    public void stepWater() {
        tick++;
        boolean leftFirst = (tick & 1) == 0;
        for (int y = h - 2; y >= 0; y--) {
            for (int k = 0; k < w - 2; k++) {
                int x = leftFirst ? k + 1 : w - 2 - k;
                int i = y * w + x;
                if (tiles[i] != Tile.AIR || water[i] <= 0) {
                    continue;
                }
                int mass = water[i];

                int below = i + w;
                if (tiles[below] == Tile.AIR && water[below] < MAX_WATER) {
                    int flow = Math.min(Math.min(mass, MAX_WATER - water[below]), 160);
                    water[i] -= flow;
                    water[below] += flow;
                    mass -= flow;
                }

                if (mass > 3) {
                    int first = leftFirst ? -1 : 1;
                    for (int pass = 0; pass < 2; pass++) {
                        int dir = pass == 0 ? first : -first;
                        int ni = i + dir;
                        if (tiles[ni] == Tile.AIR && water[ni] < mass - 1) {
                            int flow = (mass - water[ni]) / 3;
                            if (flow < 1) {
                                flow = 1;
                            }
                            flow = Math.min(flow, mass);
                            water[i] -= flow;
                            water[ni] += flow;
                            mass -= flow;
                        }
                    }
                }
            }
        }
    }
}

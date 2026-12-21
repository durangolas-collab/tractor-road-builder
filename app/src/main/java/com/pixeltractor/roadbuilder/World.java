package com.pixeltractor.roadbuilder;

import java.util.Random;

/**
 * Tile world with destructible terrain and a simple cellular fluid simulation.
 * Water lives in the fluid grid; solid tiles block it completely.
 */
public final class World {
    public static final int MAX_WATER = 1000;

    public final int w;
    public final int h;
    public final int[] tiles;
    public final int[] water;
    public final float[] hp;
    public final int[] surface;

    private final Random random = new Random(20261221L);
    private int tick;

    public World(int width, int height) {
        this.w = width;
        this.h = height;
        this.tiles = new int[w * h];
        this.water = new int[w * h];
        this.hp = new float[w * h];
        this.surface = new int[w];
        generate();
    }

    private boolean inRiver(int x) {
        return (x >= 56 && x <= 67) || (x >= 130 && x <= 141);
    }

    private void generate() {
        for (int x = 0; x < w; x++) {
            int top;
            if (x < 14 || x > w - 14) {
                top = 23;
            } else {
                top = 23
                        + (int) (Math.sin(x * 0.11) * 1.8f)
                        + (int) (Math.sin(x * 0.037 + 1.3) * 2.2f)
                        + random.nextInt(2);
            }
            if (inRiver(x)) {
                // Carve a river channel. Rock bottom, water up to the water line.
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
                    } else if (y > top + 6 && random.nextFloat() < 0.25f) {
                        t = Tile.ROCK;
                    }
                    tiles[y * w + x] = t;
                    hp[y * w + x] = Tile.hardness(t);
                }
                // Occasional boulders right on the surface: obstacles to dig through.
                if (x > 16 && x < w - 16 && random.nextFloat() < 0.06f) {
                    tiles[top * w + x] = Tile.ROCK;
                    hp[top * w + x] = Tile.hardness(Tile.ROCK);
                }
                surface[x] = top;
            }
        }

        // Starting workshop and delivery depot.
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
        // A few muddy patches, slower to cross but easy to dig.
        for (int x = 76; x < 88; x++) {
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

    public boolean isSolidPixel(float px, float py) {
        int tx = (int) Math.floor(px / GameConstants.TILE);
        int ty = (int) Math.floor(py / GameConstants.TILE);
        if (tx < 0 || tx >= w || ty >= h) {
            return true;
        }
        if (ty < 0) {
            return false;
        }
        return Tile.isSolid(tiles[ty * w + tx]);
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

    /**
     * Applies one drill step to a tile.
     * @return the removed tile type, the same tile while being damaged, or -1
     */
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

    public boolean placePipe(int tx, int ty) {
        if (tx < 0 || tx >= w || ty < 0 || ty >= h) {
            return false;
        }
        int i = ty * w + tx;
        if (tiles[i] != Tile.AIR) {
            return false;
        }
        tiles[i] = Tile.PIPE;
        hp[i] = Tile.hardness(Tile.PIPE);
        water[i] = 0;
        if (ty <= surface[tx]) {
            rebuildSurface(tx);
        }
        return true;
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

                // Fall down first.
                int below = i + w;
                if (tiles[below] == Tile.AIR && water[below] < MAX_WATER) {
                    int flow = Math.min(Math.min(mass, MAX_WATER - water[below]), 160);
                    water[i] -= flow;
                    water[below] += flow;
                    mass -= flow;
                }

                // Then spread sideways, alternating direction to avoid drift.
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

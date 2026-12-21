package com.pixeltractor.roadbuilder;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.Random;

/**
 * Pooled particle system. Particles have gravity, drag, bounce, terrain
 * collision, rotation, fading and optional settling back into the world
 * (dirt clods form small heaps, water droplets refill the fluid grid).
 */
public final class ParticleSystem {
    public static final int MAX = 1600;

    public static final int DIRT = 0;
    public static final int ROCK = 1;
    public static final int WATER = 2;
    public static final int DUST = 3;
    public static final int SMOKE = 4;
    public static final int SPARK = 5;
    public static final int DEBRIS = 6;
    public static final int SPLASH = 7;

    private static final class P {
        float x, y, vx, vy;
        float gravity, drag, life, maxLife;
        float size, rot, vrot, bounce, friction;
        int type;
        boolean collide;
        boolean front;
        int settleTile;
        boolean addWater;
    }

    private final P[] pool = new P[MAX];
    private final int[] active = new int[MAX];
    private final int[] free = new int[MAX];
    private int activeCount;
    private int freeCount;
    private final Random rng = new Random(774411L);

    public ParticleSystem() {
        for (int i = 0; i < MAX; i++) {
            pool[i] = new P();
            free[i] = i;
        }
        freeCount = MAX;
    }

    public int count() {
        return activeCount;
    }

    private P spawn() {
        int idx;
        if (freeCount > 0) {
            idx = free[--freeCount];
        } else if (activeCount < MAX) {
            idx = activeCount;
        } else {
            idx = active[rng.nextInt(activeCount)];
        }
        if (freeCount <= 0 && activeCount >= MAX) {
            // Reusing a live particle: no slot bookkeeping change needed.
            return pool[idx];
        }
        active[activeCount++] = idx;
        P p = pool[idx];
        p.rot = 0;
        p.vrot = 0;
        p.settleTile = 0;
        p.addWater = false;
        p.collide = true;
        p.front = true;
        p.bounce = 0.25f;
        p.friction = 0.72f;
        p.drag = 0.999f;
        p.gravity = 420f;
        return p;
    }

    private float range(float a, float b) {
        return a + rng.nextFloat() * (b - a);
    }

    /** Digging burst: kind decides the debris palette and behaviour. */
    public void emitDig(float x, float y, int dir, int kind, int amount) {
        int type = DIRT;
        if (kind == Tile.ROCK || kind == Tile.BEDROCK) {
            type = ROCK;
        } else if (kind == Tile.WATER) {
            type = WATER;
        } else if (kind == Tile.PIPE || kind == Tile.ROAD) {
            type = DEBRIS;
        }
        for (int i = 0; i < amount; i++) {
            P p = spawn();
            p.type = type;
            p.x = x + range(-3, 3);
            p.y = y + range(-3, 3);
            p.vx = dir * range(18, 85) + range(-22, 22);
            p.vy = range(-125, -25);
            p.gravity = type == WATER ? 520f : 480f;
            p.drag = 0.985f;
            p.bounce = type == ROCK ? 0.42f : 0.18f;
            p.size = type == ROCK ? range(1, 2.5f) : range(1.5f, 3.5f);
            p.maxLife = p.life = range(0.45f, 1.15f);
            p.collide = true;
            p.front = true;
            p.settleTile = type == DIRT && rng.nextFloat() < 0.22f ? Tile.DIRT : 0;
            p.addWater = type == WATER;
        }
    }

    public void emitRockBreak(float x, float y, int amount) {
        for (int i = 0; i < amount; i++) {
            P p = spawn();
            p.type = rng.nextFloat() < 0.25f ? SPARK : ROCK;
            p.x = x + range(-5, 5);
            p.y = y + range(-5, 5);
            p.vx = range(-80, 80);
            p.vy = range(-170, -30);
            p.gravity = p.type == SPARK ? 260f : 520f;
            p.size = p.type == SPARK ? 2f : range(1, 3);
            p.maxLife = p.life = range(0.3f, 0.8f);
            p.bounce = 0.4f;
            p.front = true;
        }
    }

    public void emitSplash(float x, float y, int power) {
        for (int i = 0; i < power; i++) {
            P p = spawn();
            p.type = WATER;
            p.x = x + range(-6, 6);
            p.y = y + range(-3, 1);
            p.vx = range(-70, 70);
            p.vy = range(-150, -45);
            p.gravity = 480f;
            p.size = range(1.5f, 3f);
            p.maxLife = p.life = range(0.4f, 1f);
            p.addWater = true;
            p.front = true;
        }
        P ring = spawn();
        ring.type = SPLASH;
        ring.x = x;
        ring.y = y;
        ring.vx = 0;
        ring.vy = 0;
        ring.gravity = 0;
        ring.drag = 1;
        ring.collide = false;
        ring.size = 3;
        ring.vrot = 28f;
        ring.maxLife = ring.life = 0.45f;
        ring.front = true;
    }

    public void emitExhaust(float x, float y, int dir) {
        P p = spawn();
        p.type = SMOKE;
        p.x = x;
        p.y = y;
        p.vx = -dir * range(4, 18) + range(-6, 6);
        p.vy = range(-30, -12);
        p.gravity = -14f;
        p.drag = 0.94f;
        p.collide = false;
        p.size = range(2, 3.5f);
        p.vrot = 8f;
        p.maxLife = p.life = range(0.7f, 1.4f);
        p.front = false;
    }

    public void emitDust(float x, float y, int dir, int amount) {
        for (int i = 0; i < amount; i++) {
            P p = spawn();
            p.type = DUST;
            p.x = x + range(-2, 2);
            p.y = y;
            p.vx = -dir * range(6, 36);
            p.vy = range(-34, -8);
            p.gravity = 60f;
            p.drag = 0.95f;
            p.collide = false;
            p.size = range(1, 2.5f);
            p.maxLife = p.life = range(0.25f, 0.6f);
            p.front = false;
        }
    }

    public void emitPipeImpact(float x, float y) {
        for (int i = 0; i < 12; i++) {
            P p = spawn();
            p.type = rng.nextFloat() < 0.4f ? SPARK : DEBRIS;
            p.x = x + range(-6, 6);
            p.y = y + range(-4, 4);
            p.vx = range(-60, 60);
            p.vy = range(-110, -20);
            p.gravity = 460f;
            p.size = range(1, 3);
            p.maxLife = p.life = range(0.3f, 0.7f);
            p.front = true;
        }
    }

    public void emitCrash(float x, float y) {
        for (int i = 0; i < 26; i++) {
            P p = spawn();
            p.type = rng.nextFloat() < 0.3f ? SPARK : DEBRIS;
            p.x = x + range(-8, 8);
            p.y = y + range(-8, 4);
            p.vx = range(-140, 140);
            p.vy = range(-190, -40);
            p.gravity = 520f;
            p.size = range(1, 3.5f);
            p.maxLife = p.life = range(0.4f, 1.1f);
            p.front = true;
        }
        for (int i = 0; i < 6; i++) {
            emitExhaust(x + range(-6, 6), y - range(0, 8), 1);
        }
    }

    public void emitSuccess(float x, float y) {
        for (int i = 0; i < 30; i++) {
            P p = spawn();
            p.type = rng.nextFloat() < 0.5f ? SPARK : DUST;
            p.x = x + range(-14, 14);
            p.y = y + range(-10, 6);
            p.vx = range(-55, 55);
            p.vy = range(-160, -60);
            p.gravity = 250f;
            p.size = range(1, 3);
            p.maxLife = p.life = range(0.6f, 1.3f);
            p.collide = false;
            p.front = true;
        }
    }

    private void remove(int index) {
        int idx = active[index];
        active[index] = active[activeCount - 1];
        activeCount--;
        free[freeCount++] = idx;
    }

    public void update(float dt, World world) {
        for (int a = 0; a < activeCount; ) {
            P p = pool[active[a]];
            p.life -= dt;
            if (p.life <= 0 || p.y > (world.h + 4) * GameConstants.TILE) {
                remove(a);
                continue;
            }
            p.rot += p.vrot * dt;
            float dragScale = (float) Math.pow(p.drag, dt * 60f);
            p.vx *= dragScale;
            if (p.type == SMOKE) {
                p.size += dt * 3.5f;
            }
            if (p.type == SPLASH) {
                p.size += dt * 42f;
            }

            float dx = p.vx * dt;
            float dy = p.vy * dt;
            int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / 4f));
            float sub = dt / steps;
            for (int s = 0; s < steps; s++) {
                p.vy += p.gravity * sub;
                float nx = p.x + p.vx * sub;
                float ny = p.y + p.vy * sub;
                if (p.collide) {
                    float edge = Math.max(1f, p.size * 0.5f);
                    if (p.vx != 0 && world.isSolidPixel(nx + Math.signum(p.vx) * edge, p.y)) {
                        p.vx = -p.vx * p.bounce;
                    } else {
                        p.x = nx;
                    }
                    if (p.vy != 0 && world.isSolidPixel(p.x, ny + Math.signum(p.vy) * edge)) {
                        if (p.vy > 0) {
                            settle(p, world);
                        }
                        p.vy = -p.vy * p.bounce;
                        p.vx *= p.friction;
                        if (Math.abs(p.vy) < 14f) {
                            p.vy = 0;
                        }
                    } else {
                        p.y = ny;
                    }
                } else {
                    p.x = nx;
                    p.y = ny;
                }
            }
            a++;
        }
    }

    private void settle(P p, World world) {
        int tx = (int) Math.floor(p.x / GameConstants.TILE);
        int ty = (int) Math.floor(p.y / GameConstants.TILE);
        if (p.addWater && tx >= 0 && tx < world.w && ty >= 0 && ty < world.h) {
            int i = ty * world.w + tx;
            if (world.tiles[i] == Tile.AIR) {
                world.water[i] = Math.min(World.MAX_WATER, world.water[i] + 180);
            }
            p.addWater = false;
        }
        if (p.settleTile != 0 && tx >= 0 && tx < world.w && ty >= 0 && ty < world.h
                && rng.nextFloat() < 0.25f) {
            int i = ty * world.w + tx;
            if (world.tiles[i] == Tile.AIR && world.water[i] < 80 && ty > world.surface[tx]) {
                world.tiles[i] = p.settleTile;
                p.settleTile = 0;
            }
        }
    }

    public void draw(Canvas canvas, Paint paint, Camera camera, boolean front) {
        float margin = 24f;
        for (int a = 0; a < activeCount; a++) {
            P p = pool[active[a]];
            if (p.front != front) {
                continue;
            }
            float sx = p.x - camera.x;
            float sy = p.y - camera.y;
            if (sx < -margin || sx > GameConstants.VIEW_W + margin
                    || sy < -margin || sy > GameConstants.VIEW_H + margin) {
                continue;
            }
            float lifeRatio = p.life / p.maxLife;
            int alpha;
            if (p.type == SMOKE) {
                alpha = (int) (150 * Math.min(1f, lifeRatio * 2f) * Math.min(1f, (1f - lifeRatio) * 5f));
            } else {
                alpha = (int) (255 * Math.min(1f, lifeRatio * 3f));
            }
            if (alpha < 8) {
                continue;
            }
            paint.setAlpha(alpha);
            paint.setColor(Palette.PARTICLE[p.type]);
            int px = Math.round(sx);
            int py = Math.round(sy);
            int s = Math.max(1, Math.round(p.size));

            switch (p.type) {
                case SPARK: {
                    int arm = s + 1;
                    canvas.drawRect(px - arm, py, px + arm + 1, py + 1, paint);
                    canvas.drawRect(px, py - arm, px + 1, py + arm + 1, paint);
                    break;
                }
                case SMOKE: {
                    canvas.drawRect(px - s / 2, py - s / 2, px + s / 2 + 1, py + s / 2 + 1, paint);
                    canvas.drawRect(px - s / 2 - 1, py, px + s / 2 + 2, py + 1, paint);
                    break;
                }
                case WATER: {
                    canvas.drawRect(px, py, px + s, py + s + 1, paint);
                    paint.setColor(Palette.WATER_DARK);
                    canvas.drawRect(px, py + s, px + s, py + s + 1, paint);
                    break;
                }
                case SPLASH: {
                    int r = s;
                    canvas.drawRect(px - r, py - r / 2, px + r + 1, py - r / 2 + 1, paint);
                    canvas.drawRect(px - r, py + r / 2, px + r + 1, py + r / 2 + 1, paint);
                    canvas.drawRect(px - r, py - r / 2, px - r + 1, py + r / 2 + 1, paint);
                    canvas.drawRect(px + r, py - r / 2, px + r + 1, py + r / 2 + 1, paint);
                    break;
                }
                default: {
                    canvas.drawRect(px - s / 2, py - s / 2, px + s / 2 + 1, py + s / 2 + 1, paint);
                    if (p.type == ROCK || p.type == DEBRIS) {
                        paint.setColor(Palette.ROCK_DARK);
                        canvas.drawRect(px - s / 2, py + s / 2, px + s / 2 + 1, py + s / 2 + 1, paint);
                    }
                    break;
                }
            }
        }
        paint.setAlpha(255);
    }
}

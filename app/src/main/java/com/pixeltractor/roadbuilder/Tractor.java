package com.pixeltractor.roadbuilder;

/** The player's digging tractor. */
public final class Tractor {
    public float x;
    public float y;
    public float vx;
    public float vy;
    public boolean facingRight = true;
    public boolean onGround;
    public float wheelPhase;
    public float drillPhase;
    public int lastDugTile = -1;
    public int soilCollected;

    private float exhaustTimer;
    private float dustTimer;

    public Tractor(float x, float y) {
        this.x = x;
        this.y = y;
    }

    public float centerX() {
        return x + 16f;
    }

    public float centerY() {
        return y + 10f;
    }

    private boolean collides(float px, float py, World world) {
        float[] xs = {px + 3, px + 16, px + 29};
        float[] ys = {py + 3, py + 11, py + 19};
        for (float sx : xs) {
            for (float sy : ys) {
                if (world.isSolidPixel(sx, sy)) {
                    return true;
                }
            }
        }
        return false;
    }

    public void update(float dt, Input input, World world, ParticleSystem particles) {
        int dir = 0;
        if (input.down(Input.LEFT)) {
            dir -= 1;
        }
        if (input.down(Input.RIGHT)) {
            dir += 1;
        }
        if (dir != 0) {
            facingRight = dir > 0;
            vx += dir * 300f * dt;
        } else {
            vx *= (float) Math.pow(0.82f, dt * 60f);
        }
        if (vx > 84f) {
            vx = 84f;
        }
        if (vx < -84f) {
            vx = -84f;
        }
        if (Math.abs(vx) < 1f) {
            vx = 0;
        }

        vy += 900f * dt;
        if (vy > 420f) {
            vy = 420f;
        }

        // Horizontal movement with one-tile step climbing.
        float nx = x + vx * dt;
        float frontX = nx + (facingRight ? 29f : 3f);
        int rampTx = (int) Math.floor(frontX / GameConstants.TILE);
        int rampTy = (int) Math.floor((y + 19f) / GameConstants.TILE);
        if (Tile.isRamp(world.get(rampTx, rampTy))) {
            float top = world.rampSurfaceY(rampTx, rampTy, frontX);
            float feet = y + 19f;
            if (top < feet && top > y) {
                y -= feet - top;
            }
        }
        if (!collides(nx, y, world)) {
            x = nx;
        } else if (onGround && !collides(nx, y - GameConstants.TILE, world)) {
            x = nx;
            y -= GameConstants.TILE;
            vy = 0;
        } else {
            vx = 0;
        }

        // Vertical movement with snapping to the tile surface.
        float ny = y + vy * dt;
        boolean wasFalling = vy > 0;
        if (!collides(x, ny, world)) {
            y = ny;
            onGround = false;
        } else {
            int guard = 0;
            while (collides(x, y, world) && guard++ < 24) {
                y += wasFalling ? -0.5f : 0.5f;
            }
            vy = 0;
            onGround = wasFalling;
        }

        // Water slows the tractor down and keeps it afloat.
        if (world.isWaterPixel(centerX(), y + 15f)) {
            vy -= 760f * dt;
            vx *= (float) Math.pow(0.9f, dt * 60f);
        }

        wheelPhase += vx * dt * 0.42f;
        exhaustTimer += dt;
        if (exhaustTimer > 0.13f) {
            exhaustTimer = 0;
            particles.emitExhaust(x + (facingRight ? 9 : 23), y + 1, facingRight ? 1 : -1);
        }
        dustTimer += dt;
        if (onGround && Math.abs(vx) > 25f && dustTimer > 0.1f) {
            dustTimer = 0;
            particles.emitDust(x + (facingRight ? 9 : 23), y + 19, facingRight ? 1 : -1, 2);
        }

        // Drill: a 1x3 column just ahead of the machine.
        lastDugTile = -1;
        if (input.down(Input.DIG)) {
            drillPhase += dt * 16f;
            int tx = (int) Math.floor((x + (facingRight ? 30f : 2f)) / GameConstants.TILE);
            int ty = (int) Math.floor((y + 12f) / GameConstants.TILE);
            float tipX = x + (facingRight ? 31f : 1f);
            for (int row = -1; row <= 1; row++) {
                int removed = world.dig(tx, ty + row, 7.5f * dt);
                if (removed >= 0) {
                    lastDugTile = removed;
                    if (Tile.isSoil(removed)) {
                        soilCollected++;
                    }
                    float py = (ty + row) * GameConstants.TILE + 8f;
                    particles.emitDig(tipX, py, dir, removed, removed == Tile.ROCK ? 2 : 3);
                    if (removed == Tile.ROCK && Math.random() < 0.25) {
                        particles.emitRockBreak(tipX, py, 3);
                    }
                    if (removed == Tile.WATER && Math.random() < 0.2) {
                        particles.emitSplash(tipX, py, 6);
                    }
                }
            }
        } else {
            drillPhase += dt * 2f;
        }
    }
}

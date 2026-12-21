package com.pixeltractor.roadbuilder;

/** AI-driven car or truck crossing the player-built road. */
public final class Vehicle {
    public static final int CAR = 0;
    public static final int TRUCK = 1;
    public static final int NONE = 0;
    public static final int DELIVERED = 1;
    public static final int LOST = 2;

    public final int type;
    public final float speed;
    public float x;
    public float y;
    public float vx;
    public float vy;
    public boolean alive = true;
    public boolean doomed;
    public float wheelPhase;
    public int reward;

    private float dustTimer;

    public Vehicle(int type, float x, float y, float speed, int reward) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.vx = speed;
        this.speed = speed;
        this.reward = reward;
    }

    public int width() {
        return type == TRUCK ? 38 : 26;
    }

    public int height() {
        return type == TRUCK ? 16 : 12;
    }

    private boolean collides(float px, float py, World world) {
        float[] xs = {px + 2, px + width() * 0.5f, px + width() - 2f};
        float[] ys = {py + 2, py + height() - 2f};
        for (float sx : xs) {
            for (float sy : ys) {
                if (world.isSolidPixel(sx, sy)) {
                    return true;
                }
            }
        }
        return false;
    }

    public int update(float dt, World world, ParticleSystem particles, float goalX) {
        if (!alive) {
            return NONE;
        }
        int frontTile = (int) Math.floor((x + width() - 3f) / GameConstants.TILE);
        int feetTile = (int) Math.floor((y + height() + 3f) / GameConstants.TILE);
        int required = type == TRUCK ? 2 : 1;

        if (!doomed) {
            // Look for the first solid tile at or below the wheels at the
            // front column, so a downward slope is not mistaken for a hole.
            int supportY = feetTile;
            boolean waterAhead = false;
            while (supportY < world.h && !Tile.isSolid(world.get(frontTile, supportY))) {
                if (world.waterAt(frontTile, supportY) > 150) {
                    waterAhead = true;
                    break;
                }
                supportY++;
            }
            int support = world.supportBelow(frontTile, supportY);
            if (support < required || waterAhead
                    || world.isWaterPixel(x + width() - 2f, y + height() + 2f)) {
                doomed = true;
                particles.emitCrash(x + width() * 0.5f, y + height() * 0.5f);
            }
        }

        if (doomed) {
            vy += 900f * dt;
            if (vy > 400f) {
                vy = 400f;
            }
            y += vy * dt;
            x += vx * dt * 0.4f;
            wheelPhase += vx * dt * 0.3f;
            if (world.isWaterPixel(x + width() * 0.5f, y + height() * 0.5f)) {
                particles.emitSplash(x + width() * 0.5f, y + height() * 0.5f, 24);
                alive = false;
                return LOST;
            }
            if (y > (world.h + 2) * GameConstants.TILE) {
                alive = false;
                return LOST;
            }
            return NONE;
        }

        vx = speed;
        float nx = x + vx * dt;
        float frontX = nx + width() - 2f;
        int rampTx = (int) Math.floor(frontX / GameConstants.TILE);
        int rampTy = (int) Math.floor((y + height()) / GameConstants.TILE);
        if (Tile.isRamp(world.get(rampTx, rampTy))) {
            float top = world.rampSurfaceY(rampTx, rampTy, frontX);
            float feet = y + height();
            if (top < feet && top > y + 2f) {
                y -= feet - top;
            }
        }
        int stepFeet = (int) Math.floor((y - GameConstants.TILE + height() + 3f)
                / GameConstants.TILE);
        int stepGround = stepFeet;
        while (stepGround < world.h && !Tile.isSolid(world.get(frontTile, stepGround))) {
            stepGround++;
        }
        if (!collides(nx, y, world)) {
            x = nx;
        } else if (!collides(nx, y - GameConstants.TILE, world) && stepGround < world.h) {
            x = nx;
            y -= GameConstants.TILE;
        } else {
            vx = 0;
            dustTimer += dt;
            if (dustTimer > 0.18f) {
                dustTimer = 0;
                particles.emitDust(x + width() - 2f, y + height() - 1f, 1, 2);
            }
        }

        vy += 900f * dt;
        float ny = y + vy * dt;
        boolean wasFalling = vy > 0;
        if (!collides(x, ny, world)) {
            y = ny;
        } else {
            int guard = 0;
            while (collides(x, y, world) && guard++ < 20) {
                y += wasFalling ? -0.5f : 0.5f;
            }
            vy = 0;
        }
        wheelPhase += vx * dt * 0.45f;

        if (vx > 10f && wasFalling == false) {
            dustTimer += dt;
            if (dustTimer > 0.16f) {
                dustTimer = 0;
                particles.emitDust(x + 4f, y + height() - 1f, 1, 1);
            }
        }

        if (x > goalX) {
            alive = false;
            particles.emitSuccess(x + width() * 0.5f, y);
            return DELIVERED;
        }
        return NONE;
    }
}

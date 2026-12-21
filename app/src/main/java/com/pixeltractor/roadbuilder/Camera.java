package com.pixeltractor.roadbuilder;

/** Smooth camera locked to the virtual screen size, clamped to the world. */
public final class Camera {
    public float x;
    public float y;

    private final int worldPixelW;
    private final int worldPixelH;

    public Camera(World world) {
        this.worldPixelW = world.w * GameConstants.TILE;
        this.worldPixelH = world.h * GameConstants.TILE;
        this.x = 0;
        this.y = worldPixelH - GameConstants.VIEW_H;
    }

    public void snapTo(float targetX, float targetY) {
        x = clampX(targetX - GameConstants.VIEW_W * 0.42f);
        y = clampY(targetY - GameConstants.VIEW_H * 0.62f);
    }

    public void follow(float targetX, float targetY, float dt) {
        float tx = clampX(targetX - GameConstants.VIEW_W * 0.42f);
        float ty = clampY(targetY - GameConstants.VIEW_H * 0.62f);
        float k = 1f - (float) Math.exp(-6f * dt);
        x += (tx - x) * k;
        y += (ty - y) * k;
    }

    private float clampX(float v) {
        float max = Math.max(0, worldPixelW - GameConstants.VIEW_W);
        if (v < 0) {
            return 0;
        }
        return v > max ? max : v;
    }

    private float clampY(float v) {
        float max = Math.max(0, worldPixelH - GameConstants.VIEW_H);
        if (v < 0) {
            return 0;
        }
        return v > max ? max : v;
    }
}

package com.pixeltractor.roadbuilder;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

/** Owns the game state, rules and the whole pixel-art renderer. */
public final class Game {
    private static final int PIPE_COST = 10;
    private static final int GOAL = 6;

    private final World world = new World(GameConstants.WORLD_W, GameConstants.WORLD_H);
    private final Camera camera = new Camera(world);
    private final ParticleSystem particles = new ParticleSystem();
    private final Tractor tractor;
    private final ArrayList<Vehicle> vehicles = new ArrayList<>();
    private final Paint paint = new Paint();
    private final Input input;
    private final Random random = new Random(99117L);

    private int money = 300;
    private int delivered;
    private int spawnIndex;
    private float time;
    private float waterAccumulator;
    private float spawnTimer = 4f;
    private int cursorOffset;
    private String toast = "";
    private float toastTimer;
    private float shake;
    private boolean won;
    private float introTimer = 8f;
    private int goalX;

    public Game(Input input) {
        this.input = input;
        this.tractor = new Tractor(6f * GameConstants.TILE,
                world.groundY(6) - 21f);
        this.goalX = (GameConstants.WORLD_W - 5) * GameConstants.TILE;
        this.camera.snapTo(tractor.centerX(), tractor.centerY());
        this.paint.setAntiAlias(false);
        this.paint.setStyle(Paint.Style.FILL);
        say("DIG A ROAD TO THE DEPOT", 4f);
    }

    private void say(String message, float seconds) {
        toast = message;
        toastTimer = seconds;
    }

    public void update(float dt) {
        time += dt;
        if (toastTimer > 0) {
            toastTimer -= dt;
        }
        if (introTimer > 0) {
            introTimer -= dt;
        }
        if (shake > 0) {
            shake -= dt * 2.5f;
        }

        if (won) {
            if (input.pressed(Input.SEND)) {
                reset();
            }
            particles.update(dt, world);
            input.endFrame();
            return;
        }

        tractor.update(dt, input, world, particles);
        camera.follow(tractor.centerX(), tractor.centerY(), dt);

        waterAccumulator += dt;
        while (waterAccumulator >= 0.05f) {
            world.stepWater();
            waterAccumulator -= 0.05f;
        }

        if (input.pressed(Input.UP)) {
            cursorOffset--;
            if (cursorOffset < -3) {
                cursorOffset = -3;
            }
        }
        if (input.pressed(Input.DOWN)) {
            cursorOffset++;
            if (cursorOffset > 3) {
                cursorOffset = 3;
            }
        }
        if (input.pressed(Input.PLACE)) {
            placePipe();
        }
        if (input.pressed(Input.SEND)) {
            spawnVehicle(true);
        }

        spawnTimer += dt;
        if (spawnTimer > 11f && vehicles.size() < 3) {
            spawnTimer = 0;
            spawnVehicle(false);
        }

        particles.update(dt, world);

        Iterator<Vehicle> it = vehicles.iterator();
        while (it.hasNext()) {
            Vehicle v = it.next();
            int status = v.update(dt, world, particles, goalX);
            if (status == Vehicle.DELIVERED) {
                money += v.reward;
                delivered++;
                say((v.type == Vehicle.TRUCK ? "TRUCK" : "CAR") + " DELIVERED +" + v.reward, 2.5f);
                if (delivered >= GOAL) {
                    won = true;
                    say("ROAD COMPLETE!", 10f);
                    particles.emitSuccess(tractor.centerX(), tractor.y, 40);
                }
            } else if (status == Vehicle.LOST) {
                money = Math.max(0, money - 15);
                say("VEHICLE LOST -15", 2.5f);
                shake = 0.35f;
            }
            if (!v.alive) {
                it.remove();
            }
        }
        input.endFrame();
    }

    private void reset() {
        World fresh = new World(GameConstants.WORLD_W, GameConstants.WORLD_H);
        // Game fields are final for memory safety; rebuild in place instead.
        System.arraycopy(fresh.tiles, 0, world.tiles, 0, world.tiles.length);
        System.arraycopy(fresh.water, 0, world.water, 0, world.water.length);
        System.arraycopy(fresh.surface, 0, world.surface, 0, world.surface.length);
        System.arraycopy(fresh.hp, 0, world.hp, 0, world.hp.length);
        vehicles.clear();
        tractor.x = 6f * GameConstants.TILE;
        tractor.y = world.groundY(6) - 21f;
        tractor.vx = 0;
        tractor.vy = 0;
        camera.snapTo(tractor.centerX(), tractor.centerY());
        money = 300;
        delivered = 0;
        spawnIndex = 0;
        won = false;
        spawnTimer = 4f;
        introTimer = 8f;
        say("NEW SHIFT - BUILD THE ROAD", 4f);
    }

    private void spawnVehicle(boolean manual) {
        if (vehicles.size() >= 3) {
            if (manual) {
                say("DEPOT IS FULL", 1.5f);
            }
            return;
        }
        int type = (spawnIndex % 3 == 2) ? Vehicle.TRUCK : Vehicle.CAR;
        spawnIndex++;
        float y = world.groundY(5) - (type == Vehicle.TRUCK ? 16f : 12f);
        Vehicle v = new Vehicle(type, 5f * GameConstants.TILE, y,
                type == Vehicle.TRUCK ? 36f : 48f,
                type == Vehicle.TRUCK ? 45 : 25);
        vehicles.add(v);
        say((type == Vehicle.TRUCK ? "HEAVY TRUCK" : "CAR") + " ON THE ROAD", 2f);
    }

    /** Cursor tile for pipe placement, derived from the tractor and cursor offset. */
    private int cursorTileX() {
        int dir = tractor.facingRight ? 1 : -1;
        return (int) Math.floor((tractor.centerX() + dir * 26f) / GameConstants.TILE);
    }

    private int cursorTileY() {
        int feet = (int) Math.floor((tractor.y + 20f) / GameConstants.TILE);
        return feet + cursorOffset;
    }

    private void placePipe() {
        int tx = cursorTileX();
        int ty = cursorTileY();
        if (money < PIPE_COST) {
            say("NEED " + PIPE_COST + " MONEY", 1.5f);
            return;
        }
        if (!world.placePipe(tx, ty)) {
            say("CANNOT PLACE HERE", 1.5f);
            return;
        }
        money -= PIPE_COST;
        float cx = tx * GameConstants.TILE + 8f;
        float cy = ty * GameConstants.TILE + 8f;
        particles.emitPipeImpact(cx, cy);
        particles.emitSplash(cx, cy + 6f, 8);
        say("PIPE PLACED -" + PIPE_COST, 1.2f);
    }

    // ------------------------------------------------------------------ drawing

    public void draw(Canvas c) {
        c.save();
        if (shake > 0) {
            c.translate(random.nextInt(3) - 1, random.nextInt(3) - 1);
        }
        drawSky(c);
        drawParallax(c);
        drawTerrain(c);
        drawWater(c);
        particles.draw(c, paint, camera, false);
        for (Vehicle v : vehicles) {
            float vx = v.x - camera.x;
            float vy = v.y - camera.y;
            if (vx > -48 && vx < GameConstants.VIEW_W + 48) {
                if (v.type == Vehicle.TRUCK) {
                    Sprites.drawTruck(c, paint, Math.round(vx), Math.round(vy), false, v.wheelPhase);
                } else {
                    Sprites.drawCar(c, paint, Math.round(vx), Math.round(vy), false,
                            v.wheelPhase, Palette.BAD);
                }
            }
        }
        Sprites.drawTractor(c, paint, Math.round(tractor.x - camera.x),
                Math.round(tractor.y - camera.y), !tractor.facingRight,
                tractor.wheelPhase, tractor.drillPhase);
        particles.draw(c, paint, camera, true);
        drawCursor(c);
        drawHud(c);
        drawControls(c);
        c.restore();
    }

    private void box(Canvas c, float x, float y, float w, float h, int color) {
        paint.setColor(color);
        c.drawRect(x, y, x + w, y + h, paint);
    }

    private void drawSky(Canvas c) {
        box(c, 0, 0, GameConstants.VIEW_W, 96, Palette.SKY_0);
        box(c, 0, 96, GameConstants.VIEW_W, 54, Palette.SKY_1);
        box(c, 0, 150, GameConstants.VIEW_W, 44, Palette.SKY_2);
        box(c, 0, 194, GameConstants.VIEW_W, GameConstants.VIEW_H - 194, Palette.SKY_3);
        float sunX = 400f - camera.x * 0.015f;
        box(c, sunX, 26, 22, 22, Palette.SUN_GLOW);
        box(c, sunX + 3, 29, 16, 16, Palette.SUN);
    }

    private void drawParallax(Canvas c) {
        // Far hills.
        for (int sx = -8; sx < GameConstants.VIEW_W + 16; sx += 8) {
            float wx = sx + camera.x * 0.22f;
            float base = 132f + (float) Math.sin(wx * 0.008f) * 15f
                    + (float) Math.sin(wx * 0.026f) * 7f;
            box(c, sx, base, 8, 190 - base, Palette.HILL_FAR);
            box(c, sx, base, 8, 2, Palette.HILL_FAR_DARK);
        }
        // Near hills.
        for (int sx = -8; sx < GameConstants.VIEW_W + 16; sx += 8) {
            float wx = sx + camera.x * 0.46f;
            float base = 158f + (float) Math.sin(wx * 0.013f + 2f) * 10f
                    + (float) Math.sin(wx * 0.041f) * 5f;
            box(c, sx, base, 8, 200 - base, Palette.HILL_NEAR);
            box(c, sx, base, 8, 2, Palette.HILL_NEAR_DARK);
        }
        // Blocky clouds.
        for (int i = 0; i < 14; i++) {
            float wx = i * 190f + 40f - camera.x * 0.3f;
            float sx = ((wx % 900f) + 900f) % 900f - 120f;
            float sy = 26f + (i % 4) * 17f;
            box(c, sx, sy + 4, 40, 6, Palette.CLOUD);
            box(c, sx + 6, sy, 24, 6, Palette.CLOUD);
            box(c, sx + 10, sy + 10, 30, 4, Palette.CLOUD_SHADE);
            box(c, sx + 4, sy + 14, 34, 2, Palette.CLOUD_SHADE);
        }
    }

    private void drawTerrain(Canvas c) {
        int tx0 = Math.max(0, (int) Math.floor(camera.x / GameConstants.TILE) - 1);
        int tx1 = Math.min(world.w, (int) Math.ceil((camera.x + GameConstants.VIEW_W) / GameConstants.TILE) + 1);
        int ty0 = Math.max(0, (int) Math.floor(camera.y / GameConstants.TILE) - 1);
        int ty1 = Math.min(world.h, (int) Math.ceil((camera.y + GameConstants.VIEW_H) / GameConstants.TILE) + 1);
        for (int ty = ty0; ty < ty1; ty++) {
            for (int tx = tx0; tx < tx1; tx++) {
                int t = world.get(tx, ty);
                if (t == Tile.AIR) {
                    continue;
                }
                float px = tx * GameConstants.TILE - camera.x;
                float py = ty * GameConstants.TILE - camera.y;
                int hash = (tx * 73856093 ^ ty * 19349663) & 31;
                switch (t) {
                    case Tile.GRASS: {
                        box(c, px, py + 3, 16, 13, Palette.DIRT);
                        box(c, px, py, 16, 3, Palette.GRASS);
                        box(c, px + (hash & 7), py + 2, 2, 2, Palette.GRASS_DARK);
                        box(c, px + ((hash >> 2) & 11), py + 6, 2, 2, Palette.DIRT_DARK);
                        box(c, px + ((hash >> 4) & 9) + 2, py + 11, 3, 1, Palette.DIRT_LIGHT);
                        break;
                    }
                    case Tile.DIRT: {
                        box(c, px, py, 16, 16, Palette.DIRT);
                        box(c, px + (hash & 9), py + ((hash >> 2) & 11), 3, 2, Palette.DIRT_DARK);
                        box(c, px + ((hash >> 3) & 11), py + ((hash >> 1) & 9) + 3, 2, 2, Palette.DIRT_SPECK);
                        break;
                    }
                    case Tile.ROCK: {
                        box(c, px, py, 16, 16, Palette.ROCK);
                        box(c, px + 2, py + 3, 7, 1, Palette.ROCK_CRACK);
                        box(c, px + 9, py + 4, 1, 5, Palette.ROCK_DARK);
                        box(c, px + 5, py + 10, 8, 1, Palette.ROCK_CRACK);
                        box(c, px + (hash & 7), py + 1, 4, 1, Palette.ROCK_LIGHT);
                        break;
                    }
                    case Tile.MUD: {
                        box(c, px, py, 16, 16, Palette.MUD);
                        box(c, px + 3, py + 5, 4, 2, Palette.MUD_DARK);
                        box(c, px + 10, py + 10, 3, 2, Palette.MUD_DARK);
                        box(c, px + 7, py + 2, 2, 1, Palette.DIRT_SPECK);
                        break;
                    }
                    case Tile.PIPE: {
                        box(c, px, py, 16, 16, Palette.PIPE_DARK);
                        box(c, px, py + 2, 16, 10, Palette.PIPE);
                        box(c, px, py + 2, 16, 2, Palette.PIPE_LIGHT);
                        box(c, px, py + 12, 16, 2, Palette.PIPE_DARK);
                        box(c, px + 3, py + 6, 2, 2, Palette.PIPE_RIVET);
                        box(c, px + 11, py + 6, 2, 2, Palette.PIPE_RIVET);
                        box(c, px + 1, py + 10, 14, 1, Palette.PIPE_LIGHT);
                        break;
                    }
                    case Tile.ROAD: {
                        box(c, px, py, 16, 16, Palette.ROAD_DARK);
                        box(c, px, py, 16, 5, Palette.ROAD);
                        box(c, px, py + 5, 16, 2, Palette.ROAD_LIGHT);
                        box(c, px, py + 8, 16, 8, Palette.ROAD);
                        if ((tx & 1) == 0) {
                            box(c, px + 3, py + 12, 6, 1, Palette.ROAD_LINE);
                        }
                        break;
                    }
                    default: {
                        box(c, px, py, 16, 16, Palette.ROCK_DARK);
                        box(c, px + (hash & 7), py + (hash & 7), 3, 3, Palette.ROCK);
                        break;
                    }
                }
                float damage = world.damageRatio(tx, ty);
                if (damage > 0.08f && Tile.isDiggable(t)) {
                    paint.setColor(Palette.BLACK);
                    c.drawRect(px + 3, py + 5, px + 3 + damage * 9f, py + 6, paint);
                    c.drawRect(px + 7, py + 9, px + 7 + damage * 6f, py + 10, paint);
                    c.drawRect(px + 2, py + 12, px + 2 + damage * 7f, py + 13, paint);
                }
            }
        }
    }

    private void drawWater(Canvas c) {
        int tx0 = Math.max(0, (int) Math.floor(camera.x / GameConstants.TILE) - 1);
        int tx1 = Math.min(world.w, (int) Math.ceil((camera.x + GameConstants.VIEW_W) / GameConstants.TILE) + 1);
        int ty0 = Math.max(0, (int) Math.floor(camera.y / GameConstants.TILE) - 1);
        int ty1 = Math.min(world.h, (int) Math.ceil((camera.y + GameConstants.VIEW_H) / GameConstants.TILE) + 1);
        for (int ty = ty0; ty < ty1; ty++) {
            for (int tx = tx0; tx < tx1; tx++) {
                int mass = world.waterAt(tx, ty);
                if (world.get(tx, ty) != Tile.AIR || mass < 25) {
                    continue;
                }
                float px = tx * GameConstants.TILE - camera.x;
                float py = ty * GameConstants.TILE - camera.y;
                float fill = Math.min(1f, mass / (float) World.MAX_WATER);
                int depth = 2 + (int) (fill * 14f);
                int top = 16 - depth;
                box(c, px, py + top, 16, depth, Palette.WATER_DARK);
                box(c, px, py + top, 16, 3, Palette.WATER);
                int wave = (int) (Math.sin(time * 3.4f + tx * 0.8f) * 1.6f);
                box(c, px, py + top + wave, 16, 1, Palette.WATER_LIGHT);
                if (mass > World.MAX_WATER * 0.7f && ((tx + ty) & 3) == 0) {
                    int fx = (int) ((tx * 7 + time * 9f) % 16f);
                    box(c, px + fx, py + top - 1, 3, 1, Palette.FOAM);
                }
                if (world.waterAt(tx - 1, ty) < mass - 120) {
                    box(c, px, py + top + 3, 1, depth - 3, Palette.WATER_LIGHT);
                }
                if (world.waterAt(tx + 1, ty) < mass - 120) {
                    box(c, px + 15, py + top + 3, 1, depth - 3, Palette.WATER_LIGHT);
                }
            }
        }
    }

    private void drawCursor(Canvas c) {
        int tx = cursorTileX();
        int ty = cursorTileY();
        float px = tx * GameConstants.TILE - camera.x;
        float py = ty * GameConstants.TILE - camera.y;
        if (px < -20 || px > GameConstants.VIEW_W || py < -20 || py > GameConstants.VIEW_H) {
            return;
        }
        boolean ok = world.get(tx, ty) == Tile.AIR && money >= PIPE_COST;
        int color = ok ? Palette.GOOD : Palette.BAD;
        if (((int) (time * 4f) & 1) == 0) {
            color = Palette.WHITE;
        }
        paint.setColor(color);
        c.drawRect(px, py, px + 16, py + 1, paint);
        c.drawRect(px, py + 15, px + 16, py + 16, paint);
        c.drawRect(px, py, px + 1, py + 16, paint);
        c.drawRect(px + 15, py, px + 16, py + 16, paint);
        if (ok) {
            box(c, px + 2, py + 5, 12, 6, Palette.PIPE_DARK);
            box(c, px + 2, py + 5, 12, 2, Palette.PIPE_LIGHT);
            box(c, px + 4, py + 8, 2, 2, Palette.PIPE_RIVET);
            box(c, px + 10, py + 8, 2, 2, Palette.PIPE_RIVET);
        }
    }

    private void drawHud(Canvas c) {
        paint.setAlpha(230);
        box(c, 0, 0, GameConstants.VIEW_W, 26, Palette.PANEL);
        paint.setAlpha(255);
        box(c, 0, 26, GameConstants.VIEW_W, 1, Palette.PANEL_LIGHT);
        PixelFont.draw(c, paint, "MONEY " + money, 8, 6, 2, Palette.ACCENT);
        PixelFont.draw(c, paint, "JOB " + delivered + "/" + GOAL, 168, 6, 2, Palette.TEXT);
        PixelFont.draw(c, paint, "PIPE " + PIPE_COST, 330, 6, 2, Palette.PIPE_LIGHT);

        if (introTimer > 0 && !won) {
            String tip = introTimer > 5f ? "HOLD DIG TO CUT EARTH"
                    : introTimer > 2.5f ? "PLACE PIPES OVER RIVERS"
                    : "SEND CARS AND TRUCKS";
            int w = PixelFont.widthOf(tip, 2);
            box(c, 240 - w / 2 - 5, 34, w + 10, 20, Palette.PANEL);
            PixelFont.draw(c, paint, tip, 240 - w / 2, 40, 2, Palette.TEXT);
        }
        if (toastTimer > 0 && toast.length() > 0) {
            int w = PixelFont.widthOf(toast, 2);
            float y = introTimer > 0 ? 60 : 36;
            box(c, 240 - w / 2 - 5, y - 5, w + 10, 20, Palette.PANEL);
            PixelFont.draw(c, paint, toast, 240 - w / 2, y + 1, 2, Palette.GOOD);
        }

        if (won) {
            paint.setAlpha(220);
            box(c, 92, 96, 296, 74, Palette.PANEL);
            paint.setAlpha(255);
            PixelFont.draw(c, paint, "ROAD COMPLETE", 112, 112, 3, Palette.ACCENT);
            PixelFont.draw(c, paint, "PRESS SEND - PLAY AGAIN", 118, 145, 1, Palette.TEXT);
        }
    }

    private void arrow(Canvas c, Paint p, float cx, float cy, int dir, int color) {
        p.setColor(color);
        for (int row = 0; row < 7; row++) {
            float width = 18f - Math.abs(row - 3) * 5f;
            float left = dir > 0 ? cx + 9f - width : cx - 9f;
            float top = cy - 9f + row * 3f;
            c.drawRect(left, top, left + width, top + 3f, p);
        }
    }

    private void drawControls(Canvas c) {
        for (int i = 0; i < Input.COUNT; i++) {
            float[] r = Input.BUTTONS[i];
            boolean down = input.down(i);
            paint.setAlpha(235);
            box(c, r[0], r[1], r[2], r[3], down ? Palette.PANEL_LIGHT : Palette.PANEL);
            paint.setAlpha(255);
            paint.setColor(Palette.BLACK);
            c.drawRect(r[0], r[1], r[0] + r[2], r[1] + 2, paint);
            c.drawRect(r[0], r[1] + r[3] - 2, r[0] + r[2], r[1] + r[3], paint);
            c.drawRect(r[0], r[1], r[0] + 2, r[1] + r[3], paint);
            c.drawRect(r[0] + r[2] - 2, r[1], r[0] + r[2], r[1] + r[3], paint);
            box(c, r[0] + 3, r[1] + 3, r[2] - 6, 1, down ? Palette.ACCENT : Palette.PANEL_LIGHT);

            float cx = r[0] + r[2] / 2f;
            float cy = r[1] + r[3] / 2f + 3f;
            switch (i) {
                case Input.LEFT:
                    arrow(c, paint, cx, cy, -1, Palette.TEXT);
                    break;
                case Input.RIGHT:
                    arrow(c, paint, cx, cy, 1, Palette.TEXT);
                    break;
                case Input.DIG:
                    box(c, cx - 10, cy - 7, 20, 3, Palette.ROCK_LIGHT);
                    box(c, cx - 3, cy - 4, 6, 8, Palette.ACCENT_DARK);
                    box(c, cx - 6, cy + 4, 12, 4, Palette.ROCK);
                    box(c, cx - 9, cy + 7, 18, 2, Palette.ROCK_DARK);
                    break;
                case Input.PLACE:
                    box(c, cx - 12, cy - 4, 24, 8, Palette.PIPE_DARK);
                    box(c, cx - 12, cy - 4, 24, 3, Palette.PIPE_LIGHT);
                    box(c, cx - 8, cy + 1, 3, 3, Palette.PIPE_RIVET);
                    box(c, cx + 5, cy + 1, 3, 3, Palette.PIPE_RIVET);
                    break;
                case Input.UP:
                    box(c, cx - 6, cy - 1, 12, 3, Palette.TEXT);
                    box(c, cx - 3, cy - 4, 6, 3, Palette.TEXT);
                    break;
                case Input.DOWN:
                    box(c, cx - 6, cy + 2, 12, 3, Palette.TEXT);
                    box(c, cx - 3, cy + 5, 6, 3, Palette.TEXT);
                    break;
                case Input.SEND:
                    paint.setColor(Palette.GOOD);
                    for (int k = 0; k < 6; k++) {
                        c.drawRect(cx - 9 + k * 2f, cy - 8 + k * 1.5f,
                                cx - 9 + k * 2f + 18f - k * 3f, cy - 8 + k * 1.5f + 3f, paint);
                    }
                    break;
                default:
                    break;
            }
        }
        PixelFont.draw(c, paint, "DIG", 387, 249, 1, Palette.TEXT);
        PixelFont.draw(c, paint, "PIPE", 434, 249, 1, Palette.TEXT);
        PixelFont.draw(c, paint, "GO", 130, 249, 1, Palette.TEXT);
    }
}

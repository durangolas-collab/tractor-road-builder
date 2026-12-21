package com.pixeltractor.roadbuilder;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

/** Owns game states, rules and the whole pixel-art renderer. */
public final class Game {
    private static final int STATE_MENU = 0;
    private static final int STATE_SHOP = 1;
    private static final int STATE_PLAY = 2;
    private static final int STATE_WIN = 3;

    private static final int POPUP_NONE = 0;
    private static final int POPUP_PLATFORM = 1;
    private static final int POPUP_CONFIRM = 2;

    private static final int SOIL_PRICE = 6;
    private static final int PIPE_PACK_COST = 40;
    private static final int PIPE_PACK_SIZE = 5;
    private static final int PIPE_PRICE = 10;
    private static final int RAMP_PRICE = 15;

    private LevelConfig level = LevelConfig.LEVELS[0];
    private World world;
    private Camera camera;
    private Tractor tractor;
    private final ParticleSystem particles = new ParticleSystem();
    private final ArrayList<Vehicle> vehicles = new ArrayList<>();
    private final Paint paint = new Paint();
    private final Input input;
    private final Random random = new Random(99117L);

    private int state = STATE_MENU;
    private int popup = POPUP_NONE;
    private int selectedLevel = 0;
    private int lastPlatform = Tile.PIPE;
    private int money;
    private int soil;
    private int pipeStock;
    private int delivered;
    private int spawnIndex;
    private int goalX;
    private int cursorOffset;

    private float time;
    private float waterAccumulator;
    private float toastTimer;
    private float shake;
    private String toast = "";

    public Game(Input input) {
        this.input = input;
        this.paint.setAntiAlias(false);
        this.paint.setStyle(Paint.Style.FILL);
        startLevel(0);
        this.state = STATE_MENU;
        this.toast = "";
    }

    private void startLevel(int index) {
        selectedLevel = index;
        level = LevelConfig.LEVELS[index];
        world = new World(level);
        camera = new Camera(world);
        tractor = new Tractor(6f * GameConstants.TILE, world.groundY(6) - 21f);
        vehicles.clear();
        money = level.startMoney;
        soil = level.startSoil;
        pipeStock = level.startPipes;
        delivered = 0;
        spawnIndex = 0;
        cursorOffset = 0;
        goalX = (world.w - 5) * GameConstants.TILE;
        popup = POPUP_NONE;
        state = STATE_PLAY;
        camera.snapTo(tractor.centerX(), tractor.centerY());
        say("BUILD THE ROAD, THEN SEND A VEHICLE", 4f);
    }

    private void say(String message, float seconds) {
        toast = message;
        toastTimer = seconds;
    }

    // ------------------------------------------------------------------ update

    public void update(float dt) {
        time += dt;
        if (toastTimer > 0) {
            toastTimer -= dt;
        }
        if (shake > 0) {
            shake -= dt * 2.5f;
        }
        setUiRects();

        switch (state) {
            case STATE_MENU:
                updateMenu();
                break;
            case STATE_SHOP:
                updateShop();
                break;
            case STATE_PLAY:
                updatePlay(dt);
                break;
            case STATE_WIN:
                if (input.pressed(Input.UI1)) {
                    startLevel(selectedLevel);
                } else if (input.pressed(Input.UI2)) {
                    state = STATE_MENU;
                }
                particles.update(dt, world);
                break;
            default:
                break;
        }
        input.endFrame();
    }

    private void setUiRects() {
        if (state == STATE_MENU) {
            input.setRect(Input.UI1, 92, 108, 140, 48);
            input.setRect(Input.UI2, 248, 108, 140, 48);
            input.setRect(Input.UI3, 92, 166, 140, 48);
            input.setRect(Input.UI4, 248, 166, 140, 48);
        } else if (state == STATE_SHOP) {
            input.setRect(Input.UI1, 50, 150, 180, 42);
            input.setRect(Input.UI2, 50, 200, 180, 42);
            input.setRect(Input.UI3, 250, 200, 180, 42);
            input.setRect(Input.UI4, 250, 150, 180, 42);
        } else if (state == STATE_PLAY && popup == POPUP_PLATFORM) {
            input.setRect(Input.UI1, 46, 122, 92, 72);
            input.setRect(Input.UI2, 146, 122, 92, 72);
            input.setRect(Input.UI3, 246, 122, 92, 72);
            input.setRect(Input.UI4, 346, 122, 88, 72);
        } else if (state == STATE_PLAY && popup == POPUP_CONFIRM) {
            input.setRect(Input.UI1, 112, 130, 120, 54);
            input.setRect(Input.UI2, 248, 130, 120, 54);
        } else if (state == STATE_WIN) {
            input.setRect(Input.UI1, 88, 178, 140, 46);
            input.setRect(Input.UI2, 252, 178, 140, 46);
        } else {
            input.clearUI();
        }
    }

    private void updateMenu() {
        for (int i = 0; i < 4; i++) {
            if (input.pressed(Input.UI1 + i)) {
                selectedLevel = i;
                level = LevelConfig.LEVELS[i];
                money = level.startMoney;
                soil = level.startSoil;
                pipeStock = level.startPipes;
                state = STATE_SHOP;
                return;
            }
        }
    }

    private void updateShop() {
        if (input.pressed(Input.UI1)) {
            if (soil > 0) {
                int gain = soil * SOIL_PRICE;
                money += gain;
                say("SOLD " + soil + " SOIL  +" + gain, 2f);
                soil = 0;
            } else {
                say("NO SOIL TO SELL", 1.5f);
            }
        } else if (input.pressed(Input.UI2)) {
            if (money >= PIPE_PACK_COST) {
                money -= PIPE_PACK_COST;
                pipeStock += PIPE_PACK_SIZE;
                say("+" + PIPE_PACK_SIZE + " PLATFORMS", 1.5f);
            } else {
                say("NEED " + PIPE_PACK_COST + " MONEY", 1.5f);
            }
        } else if (input.pressed(Input.UI3)) {
            startLevel(selectedLevel);
        } else if (input.pressed(Input.UI4)) {
            state = STATE_MENU;
        }
    }

    private void updatePlay(float dt) {
        if (popup != POPUP_NONE) {
            if (popup == POPUP_PLATFORM) {
                if (input.pressed(Input.UI1)) {
                    popup = placePlatform(Tile.PIPE) ? POPUP_NONE : popup;
                } else if (input.pressed(Input.UI2)) {
                    popup = placePlatform(Tile.RAMP_UP) ? POPUP_NONE : popup;
                } else if (input.pressed(Input.UI3)) {
                    popup = placePlatform(Tile.RAMP_DOWN) ? POPUP_NONE : popup;
                } else if (input.pressed(Input.UI4)) {
                    popup = POPUP_NONE;
                }
            } else if (input.pressed(Input.UI1)) {
                popup = POPUP_NONE;
                spawnVehicle();
            } else if (input.pressed(Input.UI2)) {
                popup = POPUP_NONE;
            }
            particles.update(dt, world);
            return;
        }

        tractor.update(dt, input, world, particles);
        soil += tractor.soilCollected;
        tractor.soilCollected = 0;
        camera.follow(tractor.centerX(), tractor.centerY(), dt);

        waterAccumulator += dt;
        while (waterAccumulator >= 0.05f) {
            world.stepWater();
            waterAccumulator -= 0.05f;
        }

        if (input.pressed(Input.UP)) {
            cursorOffset = Math.max(-3, cursorOffset - 1);
        }
        if (input.pressed(Input.DOWN)) {
            cursorOffset = Math.min(3, cursorOffset + 1);
        }
        if (input.pressed(Input.PLACE)) {
            popup = POPUP_PLATFORM;
        }
        if (input.pressed(Input.SEND)) {
            popup = POPUP_CONFIRM;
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
                if (delivered >= level.goal) {
                    state = STATE_WIN;
                    particles.emitSuccess(tractor.centerX(), tractor.y);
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
    }

    private void spawnVehicle() {
        if (vehicles.size() >= 3) {
            say("DEPOT IS FULL", 1.5f);
            return;
        }
        int type = (spawnIndex % 3 == 2) ? Vehicle.TRUCK : Vehicle.CAR;
        spawnIndex++;
        float y = world.groundY(5) - (type == Vehicle.TRUCK ? 16f : 12f);
        vehicles.add(new Vehicle(type, 5f * GameConstants.TILE, y,
                type == Vehicle.TRUCK ? 36f : 48f,
                type == Vehicle.TRUCK ? 45 : 25));
        say((type == Vehicle.TRUCK ? "HEAVY TRUCK" : "CAR") + " ON THE ROAD", 2f);
    }

    private int cursorTileX() {
        int dir = tractor.facingRight ? 1 : -1;
        return (int) Math.floor((tractor.centerX() + dir * 26f) / GameConstants.TILE);
    }

    private int cursorTileY() {
        int feet = (int) Math.floor((tractor.y + 20f) / GameConstants.TILE);
        return feet + cursorOffset;
    }

    private boolean placePlatform(int type) {
        int tx = cursorTileX();
        int ty = cursorTileY();
        boolean useStock = pipeStock > 0;
        int price = type == Tile.PIPE ? PIPE_PRICE : RAMP_PRICE;
        if (!useStock && money < price) {
            say("BUY PLATFORMS IN THE SHOP", 2f);
            return false;
        }
        if (!world.placePlatform(tx, ty, type)) {
            say("CANNOT PLACE HERE", 1.5f);
            return false;
        }
        if (useStock) {
            pipeStock--;
        } else {
            money -= price;
        }
        lastPlatform = type;
        float cx = tx * GameConstants.TILE + 8f;
        float cy = ty * GameConstants.TILE + 8f;
        particles.emitPipeImpact(cx, cy);
        particles.emitSplash(cx, cy + 6f, 8);
        say("PLATFORM SET", 1.2f);
        return true;
    }

    // ------------------------------------------------------------------ drawing

    public void draw(Canvas c) {
        c.save();
        if (shake > 0) {
            c.translate(random.nextInt(3) - 1, random.nextInt(3) - 1);
        }
        drawWorldBackground(c);
        if (state == STATE_MENU) {
            drawMenu(c);
            c.restore();
            return;
        }
        if (state == STATE_SHOP) {
            drawShop(c);
            c.restore();
            return;
        }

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
        if (state == STATE_PLAY) {
            drawCursor(c);
        }
        drawHud(c);
        if (state == STATE_PLAY) {
            drawControls(c);
        }
        if (state == STATE_PLAY && popup != POPUP_NONE) {
            drawPopup(c);
        }
        if (state == STATE_WIN) {
            drawWin(c);
        }
        c.restore();
    }

    private void drawWorldBackground(Canvas c) {
        drawSky(c);
        drawParallax(c);
        drawTerrain(c);
        drawWater(c);
    }

    private void box(Canvas c, float x, float y, float w, float h, int color) {
        paint.setColor(color);
        c.drawRect(x, y, x + w, y + h, paint);
    }

    private void dim(Canvas c, int alpha) {
        paint.setAlpha(alpha);
        box(c, 0, 0, GameConstants.VIEW_W, GameConstants.VIEW_H, Palette.BLACK);
        paint.setAlpha(255);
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
        for (int sx = -8; sx < GameConstants.VIEW_W + 16; sx += 8) {
            float wx = sx + camera.x * 0.22f;
            float base = 132f + (float) Math.sin(wx * 0.008f) * 15f
                    + (float) Math.sin(wx * 0.026f) * 7f;
            box(c, sx, base, 8, 190 - base, Palette.HILL_FAR);
            box(c, sx, base, 8, 2, Palette.HILL_FAR_DARK);
        }
        for (int sx = -8; sx < GameConstants.VIEW_W + 16; sx += 8) {
            float wx = sx + camera.x * 0.46f;
            float base = 158f + (float) Math.sin(wx * 0.013f + 2f) * 10f
                    + (float) Math.sin(wx * 0.041f) * 5f;
            box(c, sx, base, 8, 200 - base, Palette.HILL_NEAR);
            box(c, sx, base, 8, 2, Palette.HILL_NEAR_DARK);
        }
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
                    case Tile.GRASS:
                        box(c, px, py + 3, 16, 13, Palette.DIRT);
                        box(c, px, py, 16, 3, Palette.GRASS);
                        box(c, px + (hash & 7), py + 2, 2, 2, Palette.GRASS_DARK);
                        box(c, px + ((hash >> 2) & 11), py + 6, 2, 2, Palette.DIRT_DARK);
                        box(c, px + ((hash >> 4) & 9) + 2, py + 11, 3, 1, Palette.DIRT_LIGHT);
                        break;
                    case Tile.DIRT:
                        box(c, px, py, 16, 16, Palette.DIRT);
                        box(c, px + (hash & 9), py + ((hash >> 2) & 11), 3, 2, Palette.DIRT_DARK);
                        box(c, px + ((hash >> 3) & 11), py + ((hash >> 1) & 9) + 3, 2, 2, Palette.DIRT_SPECK);
                        break;
                    case Tile.ROCK:
                        box(c, px, py, 16, 16, Palette.ROCK);
                        box(c, px + 2, py + 3, 7, 1, Palette.ROCK_CRACK);
                        box(c, px + 9, py + 4, 1, 5, Palette.ROCK_DARK);
                        box(c, px + 5, py + 10, 8, 1, Palette.ROCK_CRACK);
                        box(c, px + (hash & 7), py + 1, 4, 1, Palette.ROCK_LIGHT);
                        break;
                    case Tile.MUD:
                        box(c, px, py, 16, 16, Palette.MUD);
                        box(c, px + 3, py + 5, 4, 2, Palette.MUD_DARK);
                        box(c, px + 10, py + 10, 3, 2, Palette.MUD_DARK);
                        box(c, px + 7, py + 2, 2, 1, Palette.DIRT_SPECK);
                        break;
                    case Tile.PIPE:
                        box(c, px, py, 16, 16, Palette.PIPE_DARK);
                        box(c, px, py + 2, 16, 10, Palette.PIPE);
                        box(c, px, py + 2, 16, 2, Palette.PIPE_LIGHT);
                        box(c, px, py + 12, 16, 2, Palette.PIPE_DARK);
                        box(c, px + 3, py + 6, 2, 2, Palette.PIPE_RIVET);
                        box(c, px + 11, py + 6, 2, 2, Palette.PIPE_RIVET);
                        box(c, px + 1, py + 10, 14, 1, Palette.PIPE_LIGHT);
                        break;
                    case Tile.RAMP_UP:
                        drawRamp(c, px, py, true);
                        break;
                    case Tile.RAMP_DOWN:
                        drawRamp(c, px, py, false);
                        break;
                    case Tile.ROAD:
                        box(c, px, py, 16, 16, Palette.ROAD_DARK);
                        box(c, px, py, 16, 5, Palette.ROAD);
                        box(c, px, py + 5, 16, 2, Palette.ROAD_LIGHT);
                        box(c, px, py + 8, 16, 8, Palette.ROAD);
                        if ((tx & 1) == 0) {
                            box(c, px + 3, py + 12, 6, 1, Palette.ROAD_LINE);
                        }
                        break;
                    default:
                        box(c, px, py, 16, 16, Palette.ROCK_DARK);
                        box(c, px + (hash & 7), py + (hash & 7), 3, 3, Palette.ROCK);
                        break;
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

    private void drawRamp(Canvas c, float px, float py, boolean up) {
        for (int i = 0; i < 16; i++) {
            int top = up ? 15 - i : i;
            box(c, px + i, py + top, 1, 16 - top, Palette.PIPE_DARK);
            box(c, px + i, py + top, 1, 1, Palette.PIPE_LIGHT);
            if ((i % 5) == 2) {
                box(c, px + i, py + top + 4, 1, 1, Palette.PIPE_RIVET);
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
        boolean ok = world.get(tx, ty) == Tile.AIR
                && (pipeStock > 0 || money >= (lastPlatform == Tile.PIPE ? PIPE_PRICE : RAMP_PRICE));
        int color = ok ? Palette.GOOD : Palette.BAD;
        if (((int) (time * 4f) & 1) == 0) {
            color = Palette.WHITE;
        }
        paint.setColor(color);
        c.drawRect(px, py, px + 16, py + 1, paint);
        c.drawRect(px, py + 15, px + 16, py + 16, paint);
        c.drawRect(px, py, px + 1, py + 16, paint);
        c.drawRect(px + 15, py, px + 16, py + 16, paint);
        if (ok && lastPlatform == Tile.PIPE) {
            box(c, px + 2, py + 5, 12, 6, Palette.PIPE_DARK);
            box(c, px + 2, py + 5, 12, 2, Palette.PIPE_LIGHT);
            box(c, px + 4, py + 8, 2, 2, Palette.PIPE_RIVET);
            box(c, px + 10, py + 8, 2, 2, Palette.PIPE_RIVET);
        } else if (ok) {
            boolean up = lastPlatform == Tile.RAMP_UP;
            for (int i = 0; i < 12; i++) {
                int top = up ? 11 - i : i;
                box(c, px + 2 + i, py + 2 + top, 1, 12 - top, Palette.PIPE_LIGHT);
            }
        }
    }

    // -------------------------------------------------------------------- HUD

    private void drawHud(Canvas c) {
        paint.setAlpha(230);
        box(c, 0, 0, GameConstants.VIEW_W, 26, Palette.PANEL);
        paint.setAlpha(255);
        box(c, 0, 26, GameConstants.VIEW_W, 1, Palette.PANEL_LIGHT);
        PixelFont.draw(c, paint, "MONEY " + money, 8, 6, 2, Palette.ACCENT);
        PixelFont.draw(c, paint, "JOB " + delivered + "/" + level.goal, 142, 6, 2, Palette.TEXT);
        PixelFont.draw(c, paint, "SOIL " + soil, 250, 6, 2, Palette.DIRT_SPECK);
        PixelFont.draw(c, paint, "PIPE " + pipeStock, 366, 6, 2, Palette.PIPE_LIGHT);

        if (toastTimer > 0 && toast.length() > 0) {
            int w = PixelFont.widthOf(toast, 2);
            box(c, 240 - w / 2 - 5, 31, w + 10, 20, Palette.PANEL);
            PixelFont.draw(c, paint, toast, 240 - w / 2, 37, 2, Palette.GOOD);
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
        for (int i = 0; i <= Input.SEND; i++) {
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

    // --------------------------------------------------------------- overlays

    private void drawButtonFrame(Canvas c, int id, int color) {
        float[] r = input.rect(id);
        boolean down = input.down(id);
        paint.setAlpha(240);
        box(c, r[0], r[1], r[2], r[3], down ? Palette.PANEL_LIGHT : Palette.PANEL);
        paint.setAlpha(255);
        paint.setColor(Palette.BLACK);
        c.drawRect(r[0], r[1], r[0] + r[2], r[1] + 2, paint);
        c.drawRect(r[0], r[1] + r[3] - 2, r[0] + r[2], r[1] + r[3], paint);
        c.drawRect(r[0], r[1], r[0] + 2, r[1] + r[3], paint);
        c.drawRect(r[0] + r[2] - 2, r[1], r[0] + r[2], r[1] + r[3], paint);
        box(c, r[0] + 3, r[1] + 3, r[2] - 6, 1, color);
    }

    private void drawButton(Canvas c, int id, String label, int color, int scale) {
        drawButtonFrame(c, id, color);
        float[] r = input.rect(id);
        int w = PixelFont.widthOf(label, scale);
        PixelFont.draw(c, paint, label, r[0] + (r[2] - w) / 2f,
                r[1] + (r[3] - 7 * scale) / 2f, scale, Palette.TEXT);
    }

    private void drawSlopeIcon(Canvas c, float cx, float cy, boolean up, int color) {
        for (int i = 0; i < 20; i++) {
            float y = up ? cy + 8 - i * 0.9f : cy - 8 + i * 0.9f;
            box(c, cx - 10 + i, y, 1, 2, color);
        }
    }

    private void drawMenu(Canvas c) {
        dim(c, 175);
        PixelFont.draw(c, paint, "TRACTOR ROAD BUILDER", 62, 30, 3, Palette.ACCENT);
        String sub = "PICK A CONSTRUCTION SITE";
        PixelFont.draw(c, paint, sub, 240 - PixelFont.widthOf(sub, 2) / 2, 76, 2, Palette.TEXT);
        for (int i = 0; i < 4; i++) {
            LevelConfig cfg = LevelConfig.LEVELS[i];
            drawButton(c, Input.UI1 + i, (i + 1) + " " + cfg.name, Palette.ACCENT, 2);
            float[] r = input.rect(Input.UI1 + i);
            String info = "GOAL " + cfg.goal + "  RIVERS " + cfg.rivers.length;
            PixelFont.draw(c, paint, info, r[0] + 8, r[1] + 30, 1, Palette.CLOUD);
        }
        String foot = "DIG - BUILD - DELIVER";
        PixelFont.draw(c, paint, foot, 240 - PixelFont.widthOf(foot, 1) / 2, 226, 1, Palette.CLOUD);
    }

    private void drawShop(Canvas c) {
        dim(c, 195);
        box(c, 30, 46, 420, 208, Palette.PANEL);
        paint.setColor(Palette.PANEL_LIGHT);
        c.drawRect(30, 46, 450, 48, paint);
        PixelFont.draw(c, paint, level.name + " SUPPLY", 240 - PixelFont.widthOf(level.name + " SUPPLY", 2) / 2,
                60, 2, Palette.ACCENT);
        PixelFont.draw(c, paint, "MONEY " + money, 60, 96, 2, Palette.ACCENT);
        PixelFont.draw(c, paint, "SOIL " + soil, 60, 120, 2, Palette.DIRT_SPECK);
        PixelFont.draw(c, paint, "PLATFORMS " + pipeStock, 250, 120, 2, Palette.PIPE_LIGHT);
        drawButton(c, Input.UI1, "SELL SOIL +" + SOIL_PRICE, Palette.DIRT_SPECK, 2);
        drawButton(c, Input.UI2, "BUY 5 FOR " + PIPE_PACK_COST, Palette.PIPE_LIGHT, 2);
        drawButton(c, Input.UI3, "START LEVEL", Palette.GOOD, 2);
        drawButton(c, Input.UI4, "LEVELS", Palette.TEXT, 2);
    }

    private void drawPopup(Canvas c) {
        dim(c, 170);
        if (popup == POPUP_PLATFORM) {
            box(c, 36, 96, 408, 116, Palette.PANEL);
            PixelFont.draw(c, paint, "CHOOSE PLATFORM", 240 - PixelFont.widthOf("CHOOSE PLATFORM", 2) / 2,
                    102, 2, Palette.ACCENT);
            drawButtonFrame(c, Input.UI1, Palette.PIPE_LIGHT);
            drawButtonFrame(c, Input.UI2, Palette.GOOD);
            drawButtonFrame(c, Input.UI3, Palette.GOOD);
            drawButtonFrame(c, Input.UI4, Palette.BAD);
            float[] r1 = input.rect(Input.UI1);
            PixelFont.draw(c, paint, "PIPE", r1[0] + 23, r1[1] + 52, 2, Palette.TEXT);
            float[] r2 = input.rect(Input.UI2);
            drawSlopeIcon(c, r2[0] + 46, r2[1] + 28, true, Palette.PIPE_LIGHT);
            PixelFont.draw(c, paint, "RAMP UP", r2[0] + 5, r2[1] + 52, 1, Palette.TEXT);
            float[] r3 = input.rect(Input.UI3);
            drawSlopeIcon(c, r3[0] + 46, r3[1] + 28, false, Palette.PIPE_LIGHT);
            PixelFont.draw(c, paint, "RAMP DOWN", r3[0] + 3, r3[1] + 52, 1, Palette.TEXT);
            float[] r4 = input.rect(Input.UI4);
            PixelFont.draw(c, paint, "BACK", r4[0] + 17, r4[1] + 52, 2, Palette.TEXT);
            box(c, r1[0] + 20, r1[1] + 14, 24, 8, Palette.PIPE);
            box(c, r1[0] + 20, r1[1] + 14, 24, 2, Palette.PIPE_LIGHT);
            box(c, r1[0] + 23, r1[1] + 18, 3, 3, Palette.PIPE_RIVET);
            box(c, r1[0] + 38, r1[1] + 18, 3, 3, Palette.PIPE_RIVET);
        } else {
            box(c, 88, 104, 304, 108, Palette.PANEL);
            PixelFont.draw(c, paint, "SEND A VEHICLE?", 240 - PixelFont.widthOf("SEND A VEHICLE?", 2) / 2,
                    110, 2, Palette.ACCENT);
            PixelFont.draw(c, paint, "READY TO DRIVE?", 240 - PixelFont.widthOf("READY TO DRIVE?", 1) / 2,
                    142, 1, Palette.CLOUD);
            drawButton(c, Input.UI1, "YES", Palette.GOOD, 2);
            drawButton(c, Input.UI2, "NO", Palette.BAD, 2);
        }
    }

    private void drawWin(Canvas c) {
        dim(c, 190);
        box(c, 76, 80, 328, 164, Palette.PANEL);
        PixelFont.draw(c, paint, "LEVEL COMPLETE", 240 - PixelFont.widthOf("LEVEL COMPLETE", 3) / 2,
                94, 3, Palette.ACCENT);
        PixelFont.draw(c, paint, "DELIVERED " + delivered + "/" + level.goal,
                240 - PixelFont.widthOf("DELIVERED " + delivered + "/" + level.goal, 2) / 2,
                136, 2, Palette.TEXT);
        PixelFont.draw(c, paint, "SOIL " + soil + "   MONEY " + money,
                240 - PixelFont.widthOf("SOIL " + soil + "   MONEY " + money, 1) / 2,
                164, 1, Palette.CLOUD);
        drawButton(c, Input.UI1, "RETRY", Palette.GOOD, 2);
        drawButton(c, Input.UI2, "LEVELS", Palette.ACCENT, 2);
    }
}

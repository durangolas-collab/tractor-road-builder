package com.pixeltractor.roadbuilder;

import android.graphics.Canvas;
import android.graphics.Paint;

/**
 * All vehicles are drawn from hard-edged rectangles on the 1:1 pixel canvas,
 * then scaled up with nearest-neighbour filtering by the view.
 */
public final class Sprites {
    private Sprites() {
    }

    private static void rect(Canvas c, Paint p, float x, float y, float w, float h, int color) {
        p.setColor(color);
        c.drawRect(x, y, x + w, y + h, p);
    }

    private static void wheel(Canvas c, Paint p, float cx, float cy, float r, float phase) {
        // Chunky tyre built from horizontal pixel rows.
        for (int dy = -4; dy <= 4; dy++) {
            float half = (float) Math.sqrt(Math.max(0, r * r - dy * dy));
            rect(c, p, cx - half, cy + dy, half * 2, 1, Palette.TEXT_SHADOW);
        }
        float inner = r * 0.5f;
        for (int dy = -2; dy <= 2; dy++) {
            float half = (float) Math.sqrt(Math.max(0, inner * inner - dy * dy));
            rect(c, p, cx - half, cy + dy, half * 2, 1, Palette.ROCK);
        }
        float a = phase;
        for (int i = 0; i < 3; i++) {
            float dx = (float) Math.cos(a + i * 2.094f) * inner * 0.8f;
            float dy = (float) Math.sin(a + i * 2.094f) * inner * 0.8f;
            rect(c, p, cx + dx - 1, cy + dy - 1, 2, 2, Palette.ROCK_DARK);
        }
        rect(c, p, cx - 1, cy - 1, 2, 2, Palette.ROCK_LIGHT);
    }

    /** Tractor, 32x21 pixels, facing right unless flipped. */
    public static void drawTractor(Canvas c, Paint p, float x, float y, boolean flip,
                                   float wheelPhase, float drillPhase) {
        c.save();
        if (flip) {
            c.translate(x + 32f, y);
            c.scale(-1f, 1f);
        } else {
            c.translate(x, y);
        }

        // Exhaust stack.
        rect(c, p, 8, 0, 3, 6, Palette.BLACK);
        rect(c, p, 9, 1, 1, 5, Palette.ROCK_DARK);
        rect(c, p, 7, 0, 5, 2, Palette.ROCK_DARK);

        // Cabin and roof.
        rect(c, p, 3, 4, 15, 2, Palette.BLACK);
        rect(c, p, 4, 3, 13, 2, Palette.ACCENT);
        rect(c, p, 4, 6, 14, 8, Palette.BLACK);
        rect(c, p, 5, 7, 12, 6, Palette.ACCENT);
        rect(c, p, 6, 8, 5, 4, Palette.SKY_0);
        rect(c, p, 6, 8, 5, 1, Palette.FOAM);
        rect(c, p, 12, 8, 4, 4, Palette.TEXT_SHADOW);
        rect(c, p, 12, 8, 4, 1, Palette.SKY_0);
        rect(c, p, 5, 13, 12, 2, Palette.ACCENT_DARK);

        // Bonnet and engine.
        rect(c, p, 17, 8, 12, 8, Palette.BLACK);
        rect(c, p, 18, 9, 10, 6, Palette.ACCENT);
        rect(c, p, 19, 10, 3, 2, Palette.ACCENT_DARK);
        rect(c, p, 23, 10, 4, 3, Palette.ACCENT_DARK);
        rect(c, p, 18, 15, 11, 2, Palette.ROCK_DARK);
        rect(c, p, 28, 11, 2, 3, Palette.WHITE);

        // Rear mudguard.
        rect(c, p, 3, 12, 5, 2, Palette.BLACK);
        rect(c, p, 4, 11, 4, 1, Palette.ACCENT_DARK);

        // Front loader bucket: hydraulic arm, scoop and animated cutting teeth.
        int tooth = (int) (drillPhase / 0.7f) % 2;
        rect(c, p, 27, 9, 4, 2, Palette.PIPE_LIGHT);
        rect(c, p, 29, 12, 3, 3, Palette.PIPE_DARK);
        rect(c, p, 30, 16, 3, 2, Palette.ROCK_DARK);
        rect(c, p, 31, 11, 5, 2, Palette.ROCK_DARK);
        rect(c, p, 32, 13, 4, 3, Palette.ROCK);
        rect(c, p, 33, 16, 3, 2, Palette.ROCK_DARK);
        rect(c, p, 31, 11, 4, 1, Palette.ROCK_LIGHT);
        rect(c, p, 32, 13, 1, 3, Palette.ROCK_LIGHT);
        rect(c, p, 36, 11 + tooth, 2, 2, Palette.ROCK_LIGHT);
        rect(c, p, 36, 14 - tooth, 2, 2, Palette.ROCK_LIGHT);
        rect(c, p, 35, 18, 3, 1, Palette.PIPE_RIVET);

        wheel(c, p, 9f, 16f, 5.2f, wheelPhase);
        wheel(c, p, 24f, 17f, 3.6f, wheelPhase * 1.45f);
        c.restore();
    }

    /** Small car, 26x12 pixels. */
    public static void drawCar(Canvas c, Paint p, float x, float y, boolean flip,
                               float wheelPhase, int color) {
        c.save();
        if (flip) {
            c.translate(x + 26f, y);
            c.scale(-1f, 1f);
        } else {
            c.translate(x, y);
        }
        rect(c, p, 3, 3, 19, 2, Palette.BLACK);
        rect(c, p, 5, 2, 13, 2, color);
        rect(c, p, 2, 5, 22, 5, Palette.BLACK);
        rect(c, p, 3, 6, 20, 3, color);
        rect(c, p, 7, 4, 5, 2, Palette.SKY_0);
        rect(c, p, 13, 4, 4, 2, Palette.SKY_0);
        rect(c, p, 22, 7, 2, 2, Palette.SUN_GLOW);
        rect(c, p, 2, 9, 22, 1, Palette.TEXT_SHADOW);
        wheel(c, p, 7f, 10f, 2.4f, wheelPhase);
        wheel(c, p, 19f, 10f, 2.4f, wheelPhase);
        c.restore();
    }

    /** Cargo truck, 38x16 pixels. */
    public static void drawTruck(Canvas c, Paint p, float x, float y, boolean flip,
                                 float wheelPhase) {
        c.save();
        if (flip) {
            c.translate(x + 38f, y);
            c.scale(-1f, 1f);
        } else {
            c.translate(x, y);
        }
        // Trailer.
        rect(c, p, 1, 1, 22, 12, Palette.BLACK);
        rect(c, p, 2, 2, 20, 10, Palette.PIPE);
        rect(c, p, 3, 3, 18, 1, Palette.PIPE_LIGHT);
        rect(c, p, 3, 10, 18, 1, Palette.PIPE_DARK);
        rect(c, p, 6, 5, 12, 4, Palette.PANEL_LIGHT);
        rect(c, p, 7, 6, 10, 2, Palette.ACCENT_DARK);
        // Cab.
        rect(c, p, 23, 4, 14, 9, Palette.BLACK);
        rect(c, p, 24, 5, 12, 7, Palette.BAD);
        rect(c, p, 25, 6, 5, 3, Palette.SKY_0);
        rect(c, p, 31, 6, 4, 3, Palette.SKY_0);
        rect(c, p, 35, 9, 2, 2, Palette.SUN_GLOW);
        rect(c, p, 23, 12, 14, 1, Palette.TEXT_SHADOW);
        wheel(c, p, 7f, 13f, 3f, wheelPhase);
        wheel(c, p, 15f, 13f, 3f, wheelPhase);
        wheel(c, p, 30f, 13f, 3f, wheelPhase);
        c.restore();
    }
}

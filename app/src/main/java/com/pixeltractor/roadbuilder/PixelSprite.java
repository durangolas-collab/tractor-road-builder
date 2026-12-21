package com.pixeltractor.roadbuilder;

import android.graphics.Canvas;
import android.graphics.Paint;

import java.util.ArrayList;
import java.util.List;

/**
 * A tiny sprite renderer: sprites are authored as rows of characters and drawn
 * as runs of solid pixels, which keeps the pixel-art look perfectly crisp.
 */
public final class PixelSprite {
    private final int width;
    private final int height;
    private final int[][] runs;

    public PixelSprite(String[] art, char[] keys, int[] colors) {
        this.height = art.length;
        this.width = art[0].length();
        this.runs = new int[height][];
        for (int y = 0; y < height; y++) {
            String row = art[y];
            List<Integer> data = new ArrayList<>();
            int x = 0;
            while (x < row.length()) {
                int color = colorOf(row.charAt(x), keys, colors);
                int end = x + 1;
                while (end < row.length() && colorOf(row.charAt(end), keys, colors) == color) {
                    end++;
                }
                if (color != 0) {
                    data.add(x);
                    data.add(end);
                    data.add(color);
                }
                x = end;
            }
            int[] array = new int[data.size()];
            for (int i = 0; i < data.size(); i++) {
                array[i] = data.get(i);
            }
            runs[y] = array;
        }
    }

    private static int colorOf(char ch, char[] keys, int[] colors) {
        if (ch == '.' || ch == ' ') {
            return 0;
        }
        for (int i = 0; i < keys.length; i++) {
            if (keys[i] == ch) {
                return colors[i];
            }
        }
        return 0;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public void draw(Canvas canvas, Paint paint, float x, float y, boolean flipX) {
        for (int row = 0; row < height; row++) {
            int[] r = runs[row];
            for (int i = 0; i < r.length; i += 3) {
                int start = r[i];
                int end = r[i + 1];
                paint.setColor(r[i + 2]);
                float left = flipX ? x + (width - end) : x + start;
                canvas.drawRect(left, y + row, left + (end - start), y + row + 1, paint);
            }
        }
    }
}

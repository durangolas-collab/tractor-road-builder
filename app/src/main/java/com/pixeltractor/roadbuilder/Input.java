package com.pixeltractor.roadbuilder;

import android.view.MotionEvent;

import java.util.Arrays;

/** Multi-touch virtual gamepad, expressed in virtual 480x270 coordinates. */
public final class Input {
    public static final int LEFT = 0;
    public static final int RIGHT = 1;
    public static final int DIG = 2;
    public static final int PLACE = 3;
    public static final int UP = 4;
    public static final int DOWN = 5;
    public static final int SEND = 6;
    public static final int COUNT = 7;

    /** x, y, width, height in virtual pixels. */
    public static final float[][] BUTTONS = {
            {10, 212, 46, 46},    // left
            {62, 212, 46, 46},    // right
            {380, 212, 44, 46},   // dig
            {430, 212, 42, 46},   // place pipe
            {176, 212, 30, 20},   // cursor up
            {176, 238, 30, 20},   // cursor down
            {114, 212, 54, 46}    // send vehicle
    };

    private final boolean[] held = new boolean[COUNT];
    private final boolean[] justPressed = new boolean[COUNT];
    private final int[] pointerButton = new int[10];

    public Input() {
        Arrays.fill(pointerButton, -1);
    }

    public boolean down(int button) {
        return held[button];
    }

    public boolean pressed(int button) {
        return justPressed[button];
    }

    private int hit(float x, float y) {
        for (int i = 0; i < COUNT; i++) {
            float[] r = BUTTONS[i];
            if (x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]) {
                return i;
            }
        }
        return -1;
    }

    public void touch(int action, int pointerId, float x, float y) {
        if (pointerId < 0 || pointerId >= pointerButton.length) {
            return;
        }
        int mask = action & MotionEvent.ACTION_MASK;
        if (mask == MotionEvent.ACTION_DOWN || mask == MotionEvent.ACTION_POINTER_DOWN) {
            int b = hit(x, y);
            pointerButton[pointerId] = b;
            if (b >= 0) {
                held[b] = true;
                justPressed[b] = true;
            }
        } else if (mask == MotionEvent.ACTION_MOVE) {
            int old = pointerButton[pointerId];
            int b = hit(x, y);
            if (old != b) {
                if (old >= 0 && !stillHeld(old, pointerId)) {
                    held[old] = false;
                }
                pointerButton[pointerId] = b;
                if (b >= 0) {
                    held[b] = true;
                    justPressed[b] = true;
                }
            }
        } else if (mask == MotionEvent.ACTION_UP || mask == MotionEvent.ACTION_POINTER_UP
                || mask == MotionEvent.ACTION_CANCEL) {
            int b = pointerButton[pointerId];
            if (b >= 0 && !stillHeld(b, pointerId)) {
                held[b] = false;
            }
            pointerButton[pointerId] = -1;
            if (mask == MotionEvent.ACTION_CANCEL) {
                Arrays.fill(held, false);
                Arrays.fill(pointerButton, -1);
            }
        }
    }

    private boolean stillHeld(int button, int excludePointer) {
        for (int i = 0; i < pointerButton.length; i++) {
            if (i != excludePointer && pointerButton[i] == button) {
                return true;
            }
        }
        return false;
    }

    public void endFrame() {
        Arrays.fill(justPressed, false);
    }

    public void reset() {
        Arrays.fill(held, false);
        Arrays.fill(justPressed, false);
        Arrays.fill(pointerButton, -1);
    }
}

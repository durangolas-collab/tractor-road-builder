package com.pixeltractor.roadbuilder;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

/** Renders the 480x270 pixel framebuffer scaled to the screen and runs the game loop. */
public final class GameView extends SurfaceView implements SurfaceHolder.Callback {
    private final Game game;
    private final Input input;
    private final Bitmap frame = Bitmap.createBitmap(GameConstants.VIEW_W, GameConstants.VIEW_H,
            Bitmap.Config.ARGB_8888);
    private final Canvas frameCanvas = new Canvas(frame);
    private final Paint blitPaint = new Paint();
    private final RectF destination = new RectF();

    private Thread gameThread;
    private volatile boolean running;
    private float scale = 1f;
    private float offsetX;
    private float offsetY;

    public GameView(Context context) {
        super(context);
        this.input = new Input();
        this.game = new Game(input);
        getHolder().addCallback(this);
        blitPaint.setFilterBitmap(false);
        setFocusable(true);
        setKeepScreenOn(true);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        running = true;
        gameThread = new Thread(this::loop, "game-loop");
        gameThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        scale = Math.min((float) width / GameConstants.VIEW_W,
                (float) height / GameConstants.VIEW_H);
        offsetX = (width - GameConstants.VIEW_W * scale) * 0.5f;
        offsetY = (height - GameConstants.VIEW_H * scale) * 0.5f;
        destination.set(offsetX, offsetY,
                offsetX + GameConstants.VIEW_W * scale,
                offsetY + GameConstants.VIEW_H * scale);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (gameThread != null) {
            boolean joined = false;
            while (!joined) {
                try {
                    gameThread.join();
                    joined = true;
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    joined = true;
                }
            }
            gameThread = null;
        }
    }

    private void loop() {
        long last = System.nanoTime();
        float accumulator = 0f;
        while (running) {
            long now = System.nanoTime();
            float dt = (now - last) / 1_000_000_000f;
            last = now;
            if (dt > 0.25f) {
                dt = 0.25f;
            }
            accumulator += dt;
            int guard = 0;
            while (accumulator >= GameConstants.STEP && guard++ < 8) {
                game.update(GameConstants.STEP);
                accumulator -= GameConstants.STEP;
            }
            render();
            Thread.yield();
        }
    }

    private void render() {
        SurfaceHolder holder = getHolder();
        Canvas canvas = holder.lockCanvas();
        if (canvas == null) {
            return;
        }
        try {
            game.draw(frameCanvas);
            canvas.drawColor(Palette.BLACK);
            canvas.drawBitmap(frame, null, destination, blitPaint);
        } finally {
            holder.unlockCanvasAndPost(canvas);
        }
    }

    private float virtualX(float x) {
        return (x - offsetX) / scale;
    }

    private float virtualY(float y) {
        return (y - offsetY) / scale;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_MOVE) {
            for (int i = 0; i < event.getPointerCount(); i++) {
                input.touch(action, event.getPointerId(i),
                        virtualX(event.getX(i)), virtualY(event.getY(i)));
            }
        } else if (action != MotionEvent.ACTION_CANCEL) {
            int index = Math.max(0, event.getActionIndex());
            input.touch(action, event.getPointerId(index),
                    virtualX(event.getX(index)), virtualY(event.getY(index)));
        } else {
            input.reset();
        }
        return true;
    }

    private void key(int keyCode, boolean down) {
        int button;
        boolean ui = false;
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_A:
                button = Input.LEFT;
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_D:
                button = Input.RIGHT;
                break;
            case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                button = Input.DIG;
                break;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_E:
                button = Input.PLACE;
                break;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_W:
                button = Input.UP;
                break;
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_S:
                button = Input.DOWN;
                break;
            case KeyEvent.KEYCODE_SHIFT_LEFT:
            case KeyEvent.KEYCODE_SHIFT_RIGHT:
                button = Input.SEND;
                break;
            case KeyEvent.KEYCODE_1:
                button = Input.UI1;
                ui = true;
                break;
            case KeyEvent.KEYCODE_2:
                button = Input.UI2;
                ui = true;
                break;
            case KeyEvent.KEYCODE_3:
                button = Input.UI3;
                ui = true;
                break;
            case KeyEvent.KEYCODE_4:
                button = Input.UI4;
                ui = true;
                break;
            case KeyEvent.KEYCODE_5:
                button = Input.UI5;
                ui = true;
                break;
            default:
                return;
        }
        float[] r = ui ? input.rect(button) : Input.BUTTONS[button];
        int pointer = (ui ? 20 : 3) + button;
        input.touch(down ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_UP, pointer,
                r[0] + r[2] * 0.5f, r[1] + r[3] * 0.5f);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        key(keyCode, true);
        return true;
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        key(keyCode, false);
        return true;
    }
}

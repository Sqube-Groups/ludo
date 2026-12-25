package app.ludo.offline;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.LinearInterpolator;

import java.util.Arrays;
import java.util.List;

/** Draws the board and tokens, animates moves and reports which token was tapped. */
final class BoardView extends View {
    interface OnToken { void picked(int token); }

    private static final int WHITE = 0xFFFFFFFF, GRID = 0xFFC8C4D6;
    /** The first 13 track squares; the other three quarters are rotations of these. */
    private static final int[][] QUARTER = {{6, 13}, {6, 12}, {6, 11}, {6, 10}, {6, 9}, {5, 8}, {4, 8},
        {3, 8}, {2, 8}, {1, 8}, {0, 8}, {0, 7}, {0, 6}};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(), pin = new Path(), clip = new Path();
    private final RectF rect = new RectF();
    private final android.graphics.Rect digit = new android.graphics.Rect();
    private final int[][] shown = new int[4][4];
    private final float[][] x = new float[4][4], y = new float[4][4], size = new float[4][4];
    private final boolean[] visible = new boolean[4], movable = new boolean[4];
    private int active = -1, choosing = -1, front = -1;
    private float cell;
    private ValueAnimator running;
    private OnToken listener;
    /** Steps left to move, shown in the middle of the board. 0 hides it. */
    private int count;
    private long countAt, rippleAt;
    private float rippleX, rippleY, rippleSize;
    private int rippleColor;

    BoardView(Context c) {
        super(c);
        for (int[] row : shown) Arrays.fill(row, Engine.YARD);
        setContentDescription("Ludo board");
        // Pin outline in units of one cell, with its point at the origin.
        pin.moveTo(0, 0);
        pin.cubicTo(-.12f, -.26f, -.37f, -.4f, -.37f, -.68f);
        pin.arcTo(-.37f, -1.05f, .37f, -.31f, 180, 180, false);
        pin.cubicTo(.37f, -.4f, .12f, -.26f, 0, 0);
        pin.close();
    }

    void sync(Engine e) {
        cancel();
        for (int c = 0; c < 4; c++) {
            visible[c] = e.kind[c] != Engine.OFF;
            System.arraycopy(e.pos[c], 0, shown[c], 0, 4);
        }
        settle();
    }

    void setActive(int color) {
        active = color;
        invalidate();
    }

    void setCount(int steps) {
        count = steps;
        countAt = SystemClock.uptimeMillis();
        invalidate();
    }

    private void ripple(int color, float atX, float atY, float radius) {
        rippleColor = color;
        rippleX = atX;
        rippleY = atY;
        rippleSize = radius;
        rippleAt = SystemClock.uptimeMillis();
    }

    void choose(Engine e, OnToken picked) {
        choosing = e.turn;
        for (int t = 0; t < 4; t++) movable[t] = e.canMove(t);
        listener = picked;
        invalidate();
    }

    void stopChoosing() {
        choosing = -1;
        listener = null;
        invalidate();
    }

    void cancel() {
        stopChoosing();
        count = 0;
        front = -1;
        if (running != null) {
            running.removeAllListeners();
            running.cancel();
            running = null;
        }
    }

    // ---- Geometry, in units of one cell ----

    private static float[] turn(int times, float px, float py) {
        for (int i = 0; i < times; i++) {
            float old = px;
            px = 15 - py;
            py = old;
        }
        return new float[] {px, py};
    }

    private static float[] square(int index) {
        int[] q = QUARTER[index % 13];
        return turn(index / 13, q[0] + .5f, q[1] + .5f);
    }

    private static float[] place(int color, int p, int token) {
        if (p == Engine.YARD) return turn(color, token % 2 == 0 ? 2.05f : 3.95f, token < 2 ? 11.05f : 12.95f);
        if (p <= Engine.LAST_TRACK) return square(Engine.square(color, p));
        if (p < Engine.HOME) return turn(color, 7.5f, 13.5f - (p - Engine.LAST_TRACK - 1));
        return turn(color, 7.5f + (token - 1.5f) * .5f, 8.62f);
    }

    /** Puts every token in place, spreading out those that share a square. */
    private void settle() {
        for (int c = 0; c < 4; c++) {
            for (int t = 0; t < 4; t++) {
                int p = shown[c][t];
                float[] at = place(c, p, t);
                float scale = 1, dx = 0, dy = 0;
                if (p == Engine.HOME) {
                    scale = .6f;
                } else if (p != Engine.YARD) {
                    int count = 0, index = 0;
                    for (int c2 = 0; c2 < 4; c2++) {
                        for (int t2 = 0; t2 < 4; t2++) {
                            if (!visible[c2] || !same(c, p, c2, shown[c2][t2])) continue;
                            if (c2 == c && t2 == t) index = count;
                            count++;
                        }
                    }
                    if (count > 1) {
                        int across = count <= 4 ? 2 : count <= 9 ? 3 : 4;
                        int down = (count + across - 1) / across;
                        scale = across == 2 ? .72f : across == 3 ? .52f : .42f;
                        dx = ((index % across) - (across - 1) / 2f) * (.92f / across);
                        dy = ((index / across) - (down - 1) / 2f) * (.8f / across);
                    }
                }
                x[c][t] = at[0] + dx;
                y[c][t] = at[1] + dy;
                size[c][t] = scale;
            }
        }
        invalidate();
    }

    private static boolean same(int c1, int p1, int c2, int p2) {
        int s1 = Engine.square(c1, p1), s2 = Engine.square(c2, p2);
        return s1 >= 0 ? s1 == s2 : c1 == c2 && p1 == p2;
    }

    // ---- Animation ----

    void animate(Engine.Move m, boolean fast, Runnable onStep, Runnable onCapture, Runnable end) {
        stopChoosing();
        front = m.color * 4 + m.token;
        size[m.color][m.token] = 1;
        int hops = m.from == Engine.YARD ? 1 : m.to - m.from;
        float startX = x[m.color][m.token], startY = y[m.color][m.token];
        int[] landed = {0};
        play(hops, (long) hops * (fast ? 95 : 170), v -> {
            int i = Math.min((int) v, hops - 1);
            float f = v - i;
            float[] a = i == 0 ? new float[] {startX, startY} : place(m.color, m.from + i, m.token);
            float[] b = place(m.color, m.from + i + 1, m.token);
            x[m.color][m.token] = a[0] + (b[0] - a[0]) * f;
            y[m.color][m.token] = a[1] + (b[1] - a[1]) * f - (float) Math.sin(Math.PI * f) * .45f;
            int done = (int) v;
            if (done > landed[0]) {
                landed[0] = done;
                if (m.from != Engine.YARD) setCount(hops - done);
                ripple(m.color, b[0], b[1], .75f);
                onStep.run();
            }
        }, () -> {
            shown[m.color][m.token] = m.to;
            setCount(0);
            if (m.reachedHome) ripple(m.color, 7.5f, 7.5f, 2.6f);
            if (!m.captured.isEmpty()) ripple(m.color, x[m.color][m.token], y[m.color][m.token], 2);
            if (m.captured.isEmpty()) {
                front = -1;
                settle();
                end.run();
            } else {
                onCapture.run();
                sendBack(m.captured, fast, end);
            }
        });
    }

    /** Captured tokens run back along their own path to the yard. */
    private void sendBack(List<int[]> captured, boolean fast, Runnable end) {
        play(1, fast ? 350 : 650, v -> {
            for (int[] k : captured) {
                float p = k[2] * (1 - v);
                int low = (int) p;
                float[] a = place(k[0], low, k[1]), b = place(k[0], Math.min(low + 1, k[2]), k[1]);
                x[k[0]][k[1]] = a[0] + (b[0] - a[0]) * (p - low);
                y[k[0]][k[1]] = a[1] + (b[1] - a[1]) * (p - low);
            }
        }, () -> {
            for (int[] k : captured) shown[k[0]][k[1]] = Engine.YARD;
            front = -1;
            settle();
            end.run();
        });
    }

    private interface Frame { void at(float value); }

    private void play(float to, long duration, Frame frame, Runnable end) {
        ValueAnimator a = ValueAnimator.ofFloat(0, to);
        a.setDuration(duration);
        a.setInterpolator(new LinearInterpolator());
        a.addUpdateListener(v -> {
            frame.at((float) v.getAnimatedValue());
            invalidate();
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) {
                running = null;
                end.run();
            }
        });
        running = a;
        a.start();
    }

    // ---- Input ----

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (choosing < 0) return false;
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            int best = -1;
            float nearest = 1.5f;
            for (int t = 0; t < 4; t++) {
                if (!movable[t]) continue;
                float lift = .35f * size[choosing][t];
                float d = (float) Math.hypot(e.getX() / cell - x[choosing][t], e.getY() / cell - y[choosing][t] + lift);
                if (d < nearest) {
                    nearest = d;
                    best = t;
                }
            }
            if (best >= 0) {
                performClick();
                pick(best);
            }
        }
        return true;
    }

    @Override public boolean performClick() {
        return super.performClick();
    }

    private void pick(int token) {
        OnToken l = listener;
        stopChoosing();
        if (l != null) l.picked(token);
    }

    /** Lets screen readers list and choose the tokens that can move. */
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (choosing < 0) return;
        for (int t = 0; t < 4; t++) {
            if (!movable[t]) continue;
            int p = shown[choosing][t];
            String where = p == Engine.YARD ? "from the yard" : (Engine.HOME - p) + " squares from home";
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(0x01000001 + t, "Move token " + (t + 1) + ", " + where));
        }
    }

    @Override public boolean performAccessibilityAction(int action, Bundle args) {
        int t = action - 0x01000001;
        if (t >= 0 && t < 4 && choosing >= 0 && movable[t]) {
            pick(t);
            return true;
        }
        return super.performAccessibilityAction(action, args);
    }

    // ---- Drawing ----

    @Override protected void onMeasure(int w, int h) {
        int side = Math.min(MeasureSpec.getSize(w), MeasureSpec.getMode(h) == MeasureSpec.UNSPECIFIED
            ? Integer.MAX_VALUE : MeasureSpec.getSize(h));
        setMeasuredDimension(side, side);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        cell = w / 15f;
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.save();
        canvas.scale(cell, cell);
        canvas.save();
        clip.reset();
        rect.set(0, 0, 15, 15);
        clip.addRoundRect(rect, .35f, .35f, Path.Direction.CW);
        canvas.clipPath(clip);
        canvas.drawColor(WHITE);
        for (int c = 0; c < 4; c++) drawQuarter(canvas, c);
        drawGrid(canvas);
        drawCentre(canvas);
        canvas.restore();
        stroke(Ui.INK, .1f);
        rect.set(.05f, .05f, 14.95f, 14.95f);
        canvas.drawRoundRect(rect, .3f, .3f, paint);
        boolean moving = drawRipple(canvas);
        drawTokens(canvas);
        moving |= drawCount(canvas);
        canvas.restore();
        if (choosing >= 0 || moving) postInvalidateOnAnimation();
    }

    private void fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }

    private void stroke(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setColor(color);
    }

    private void drawQuarter(Canvas canvas, int c) {
        int color = Ui.COLORS[c];
        float[] middle = turn(c, 3, 12);
        float mx = middle[0], my = middle[1];
        fill(color);
        canvas.drawRect(mx - 3, my - 3, mx + 3, my + 3, paint);
        if (active == c) {
            fill(Ui.darker(color, .7f));
            rect.set(mx - 2.45f, my - 2.45f, mx + 2.45f, my + 2.45f);
            canvas.drawRoundRect(rect, .9f, .9f, paint);
        }
        fill(WHITE);
        rect.set(mx - 2.1f, my - 2.1f, mx + 2.1f, my + 2.1f);
        canvas.drawRoundRect(rect, .65f, .65f, paint);
        for (int t = 0; t < 4; t++) {
            float[] at = place(c, Engine.YARD, t);
            fill(color);
            canvas.drawCircle(at[0], at[1], .62f, paint);
            fill(Ui.darker(color, .8f));
            canvas.drawCircle(at[0], at[1], .4f, paint);
        }
        fill(color);
        for (int p = Engine.LAST_TRACK + 1; p < Engine.HOME; p++) square(canvas, place(c, p, 0));
        float[] start = square(c * 13);
        square(canvas, start);
        star(canvas, start, WHITE, true);
        star(canvas, square(c * 13 + 8), 0xFF8E87A6, false);
        arrow(canvas, c);
    }

    private void square(Canvas canvas, float[] at) {
        canvas.drawRect(at[0] - .5f, at[1] - .5f, at[0] + .5f, at[1] + .5f, paint);
    }

    private void star(Canvas canvas, float[] at, int color, boolean solid) {
        path.reset();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * i / 5 - Math.PI / 2;
            float r = i % 2 == 0 ? .36f : .16f;
            float px = at[0] + r * (float) Math.cos(a), py = at[1] + r * (float) Math.sin(a);
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
        }
        path.close();
        if (solid) fill(color); else stroke(color, .06f);
        canvas.drawPath(path, paint);
    }

    /** Shows where a colour leaves the shared track for its home column. */
    private void arrow(Canvas canvas, int c) {
        stroke(Ui.COLORS[c], .11f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        float[][] line = {{7.5f, 14.75f, 7.5f, 14.25f}, {7.28f, 14.47f, 7.5f, 14.25f}, {7.72f, 14.47f, 7.5f, 14.25f}};
        for (float[] l : line) {
            float[] a = turn(c, l[0], l[1]), b = turn(c, l[2], l[3]);
            canvas.drawLine(a[0], a[1], b[0], b[1], paint);
        }
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private void drawGrid(Canvas canvas) {
        stroke(GRID, .035f);
        for (int i = 0; i < Engine.TRACK; i++) square(canvas, square(i));
        for (int c = 0; c < 4; c++) {
            for (int p = Engine.LAST_TRACK + 1; p < Engine.HOME; p++) square(canvas, place(c, p, 0));
        }
    }

    private void drawCentre(Canvas canvas) {
        for (int c = 0; c < 4; c++) {
            float[] a = turn(c, 6, 9), b = turn(c, 9, 9);
            path.reset();
            path.moveTo(7.5f, 7.5f);
            path.lineTo(a[0], a[1]);
            path.lineTo(b[0], b[1]);
            path.close();
            fill(Ui.COLORS[c]);
            canvas.drawPath(path, paint);
            stroke(WHITE, .07f);
            canvas.drawPath(path, paint);
        }
    }

    /** A ring that spreads from where a token landed. */
    private boolean drawRipple(Canvas canvas) {
        float f = (SystemClock.uptimeMillis() - rippleAt) / (rippleSize > 1 ? 500f : 260f);
        if (f >= 1) return false;
        stroke(Ui.darker(Ui.COLORS[rippleColor], .75f), .16f * (1 - f) + .02f);
        paint.setAlpha(Math.round(255 * (1 - f)));
        canvas.drawCircle(rippleX, rippleY, .3f + (rippleSize - .3f) * f, paint);
        return true;
    }

    private boolean drawCount(Canvas canvas) {
        if (count == 0) return false;
        float f = Math.min(1, (SystemClock.uptimeMillis() - countAt) / 160f);
        canvas.save();
        canvas.translate(7.5f, 7.5f);
        canvas.scale(1.35f - .35f * f, 1.35f - .35f * f);
        fill(WHITE);
        canvas.drawCircle(0, 0, .78f, paint);
        stroke(Ui.INK, .1f);
        canvas.drawCircle(0, 0, .78f, paint);
        canvas.scale(.01f, .01f); // Very small text sizes are not drawn reliably.
        fill(Ui.INK);
        paint.setTypeface(Ui.font(getContext(), true));
        paint.setTextSize(120);
        paint.setTextAlign(Paint.Align.CENTER);
        String s = String.valueOf(count);
        paint.getTextBounds(s, 0, 1, digit);
        canvas.drawText(s, 0, -digit.exactCenterY(), paint);
        canvas.restore();
        return f < 1;
    }

    private void drawTokens(Canvas canvas) {
        Integer[] all = new Integer[16];
        for (int i = 0; i < 16; i++) all[i] = i;
        Arrays.sort(all, (a, b) -> Float.compare(depth(a), depth(b)));
        float pulse = (float) (Math.sin(SystemClock.uptimeMillis() / 160.0) + 1) / 2;
        for (int i : all) {
            int c = i / 4, t = i % 4;
            if (!visible[c]) continue;
            boolean can = c == choosing && movable[t];
            float s = size[c][t] * (can ? 1 + .1f * pulse : 1);
            float px = x[c][t], py = y[c][t];
            if (can) {
                stroke(Ui.INK, .1f);
                canvas.drawCircle(px, py, (.4f + .12f * pulse) * size[c][t], paint);
                stroke(WHITE, .05f);
                canvas.drawCircle(px, py, (.4f + .12f * pulse) * size[c][t], paint);
            }
            drawPin(canvas, Ui.COLORS[c], px, py + .24f * s, s);
        }
    }

    private float depth(int i) {
        if (i == front) return 100;
        return y[i / 4][i % 4] + (i / 4 == choosing && movable[i % 4] ? 20 : 0);
    }

    private void drawPin(Canvas canvas, int color, float px, float py, float s) {
        canvas.save();
        canvas.translate(px, py);
        canvas.scale(s, s);
        fill(0x40000000);
        rect.set(-.26f, -.09f, .26f, .09f);
        canvas.drawOval(rect, paint);
        fill(WHITE);
        canvas.drawPath(pin, paint);
        stroke(Ui.darker(color, .5f), .07f);
        canvas.drawPath(pin, paint);
        fill(color);
        canvas.drawCircle(0, -.68f, .25f, paint);
        fill(0x59FFFFFF);
        canvas.drawCircle(-.08f, -.76f, .08f, paint);
        canvas.restore();
    }
}

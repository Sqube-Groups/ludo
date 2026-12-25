package app.ludo.offline;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/** A die that tumbles before showing the number already rolled. */
final class DiceView extends View {
    private static final int[][] PIPS = {{4}, {2, 6}, {2, 4, 6}, {0, 2, 6, 8}, {0, 2, 4, 6, 8}, {0, 2, 3, 5, 6, 8}};
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private ValueAnimator running;
    private int face = 6;
    private float spin, scale = 1;
    private boolean ready, big;

    DiceView(Context c) {
        super(c);
        Ui.click(this, () -> {});
        setReady(false);
    }

    /** The large die shown over the middle of the board. It is only for show. */
    static DiceView centre(Context c) {
        DiceView d = new DiceView(c);
        d.big = true;
        d.setClickable(false);
        d.setFocusable(false);
        d.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        d.setVisibility(INVISIBLE);
        return d;
    }

    /** Drops the large die in and tumbles it. */
    void throwIn(int value, boolean fast, Runnable end) {
        animate().cancel();
        setAlpha(1);
        setVisibility(VISIBLE);
        setScaleX(1);
        setScaleY(1);
        roll(value, fast, () -> {
            setScaleX(1.22f);
            setScaleY(1.22f);
            animate().scaleX(1).scaleY(1).setDuration(180);
            end.run();
        });
    }

    void fadeOut() {
        animate().scaleX(.35f).scaleY(.35f).alpha(0).setDuration(150).withEndAction(() -> setVisibility(INVISIBLE));
    }

    void hideNow() {
        cancel();
        animate().cancel();
        setVisibility(INVISIBLE);
    }

    void setReady(boolean on) {
        ready = on;
        setEnabled(on);
        setContentDescription(on ? "Roll the dice" : "Dice showing " + face);
        invalidate();
    }

    void show(int value) {
        face = value;
        setReady(false);
    }

    void roll(int value, boolean fast, Runnable end) {
        cancel();
        setReady(false);
        ValueAnimator a = ValueAnimator.ofFloat(0, 1);
        a.setDuration(fast ? 330 : 620);
        int first = face;
        a.addUpdateListener(v -> {
            float f = (float) v.getAnimatedValue();
            face = f > .85f ? value : (first + (int) (f * 9)) % 6 + 1;
            float rest = 1 - f;
            spin = (big ? -540 : -360) * rest * rest;
            scale = big ? .55f + .45f * f + .25f * (float) Math.sin(Math.PI * f) : 1 - .22f * (float) Math.sin(Math.PI * f);
            invalidate();
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) {
                running = null;
                spin = 0;
                scale = 1;
                show(value);
                end.run();
            }
        });
        running = a;
        a.start();
    }

    void cancel() {
        if (running == null) return;
        running.removeAllListeners();
        running.cancel();
        running = null;
        spin = 0;
        scale = 1;
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), pulse = ready ? (float) Math.sin(SystemClock.uptimeMillis() / 170.0) : 0;
        float s = scale * (1 + .05f * pulse);
        canvas.save();
        canvas.translate(w / 2, getHeight() / 2f);
        if (big) {
            paint.setColor(0x9912204D);
            canvas.drawCircle(0, 0, w / 2, paint);
            s *= .74f;
        }
        canvas.rotate(spin);
        canvas.scale(w * s, w * s);
        paint.setColor(0xFFB9B2CF);
        rect.set(-.4f, -.38f, .4f, .43f);
        canvas.drawRoundRect(rect, .17f, .17f, paint);
        paint.setColor(0xFFFFFFFF);
        rect.set(-.4f, -.43f, .4f, .37f);
        canvas.drawRoundRect(rect, .17f, .17f, paint);
        paint.setColor(face == 1 ? 0xFFD3262A : Ui.INK);
        for (int p : PIPS[face - 1]) {
            canvas.drawCircle((p % 3 - 1) * .22f, (p / 3 - 1) * .22f - .03f, face == 1 ? .12f : .077f, paint);
        }
        canvas.restore();
        if (ready) postInvalidateOnAnimation();
    }
}

package app.ludo.offline;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/** One short fall of confetti behind the results. */
final class ConfettiView extends View {
    private static final int PIECES = 70;
    private static final float SECONDS = 4;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[][] piece = new float[PIECES][5];
    private long start;

    ConfettiView(Context c) {
        super(c);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        Random r = new Random();
        for (float[] p : piece) for (int i = 0; i < p.length; i++) p[i] = r.nextFloat();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (!ValueAnimator.areAnimatorsEnabled()) return;
        if (start == 0) start = SystemClock.uptimeMillis();
        float t = (SystemClock.uptimeMillis() - start) / 1000f;
        if (t > SECONDS) return;
        float size = Ui.dp(getContext(), 10);
        for (int i = 0; i < PIECES; i++) {
            float[] p = piece[i];
            float y = (t * (.35f + .3f * p[1]) - p[2] * .5f) * getHeight();
            float x = p[0] * getWidth() + (float) Math.sin(t * 3 + p[3] * 6) * size * 2;
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(t * 200 * (p[4] - .5f) + p[3] * 360);
            canvas.scale(1, (float) Math.cos(t * 6 + p[4] * 6));
            paint.setColor(Ui.COLORS[i % 4]);
            paint.setAlpha(Math.round(255 * Math.min(1, SECONDS - t)));
            canvas.drawRect(-size / 2, -size / 3, size / 2, size / 3, paint);
            canvas.restore();
        }
        postInvalidateOnAnimation();
    }
}

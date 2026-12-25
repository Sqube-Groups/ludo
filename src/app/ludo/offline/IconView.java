package app.ludo.offline;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Small line icons for the top bar. */
final class IconView extends View {
    static final int BACK = 0, SETTINGS = 1;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int icon;

    IconView(Context c, int icon, String label, Runnable action) {
        super(c);
        this.icon = icon;
        setContentDescription(label);
        setBackground(Ui.box(c, Ui.PANEL, 15));
        Ui.click(this, action);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(Ui.TEXT);
    }

    @Override protected void onDraw(Canvas canvas) {
        float s = getWidth() / 24f;
        canvas.scale(s, s);
        paint.setStrokeWidth(2);
        if (icon == BACK) {
            canvas.drawLine(14, 7, 9, 12, paint);
            canvas.drawLine(9, 12, 14, 17, paint);
            return;
        }
        float[] knobs = {14.5f, 9.5f, 13};
        for (int i = 0; i < 3; i++) {
            float y = 7.5f + i * 4.5f;
            canvas.drawLine(6.5f, y, 17.5f, y, paint);
            canvas.drawCircle(knobs[i], y, 1.9f, paint);
        }
    }
}

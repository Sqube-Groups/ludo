package app.ludo.offline;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Blue glow with a faint pattern of tilted dice, used behind every screen. */
final class Backdrop extends Drawable {
    private final Paint glow = new Paint(), mark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;

    Backdrop(Context c) {
        dp = c.getResources().getDisplayMetrics().density;
        mark.setColor(0x0FFFFFFF);
    }

    @Override protected void onBoundsChange(Rect b) {
        glow.setShader(new RadialGradient(b.exactCenterX(), b.exactCenterY(), Math.max(1, b.height() * .62f),
            0xFF2461DB, Ui.BACK, Shader.TileMode.CLAMP));
    }

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        canvas.drawRect(b, glow);
        float step = 64 * dp, side = 15 * dp;
        for (int row = 0; row * step < b.height() + step; row++) {
            for (int col = 0; col * step < b.width() + step; col++) {
                canvas.save();
                canvas.translate(b.left + col * step + (row % 2 == 0 ? 0 : step / 2), b.top + row * step);
                canvas.rotate(row % 2 == 0 ? 20 : -25);
                mark.setStyle(Paint.Style.STROKE);
                mark.setStrokeWidth(2 * dp);
                canvas.drawRoundRect(-side, -side, side, side, 5 * dp, 5 * dp, mark);
                mark.setStyle(Paint.Style.FILL);
                for (int i = -1; i <= 1; i++) {
                    canvas.drawCircle(i * 8 * dp, i * 8 * dp, 2.4f * dp, mark);
                }
                canvas.restore();
            }
        }
    }

    @Override public void setAlpha(int alpha) {}

    @Override public void setColorFilter(ColorFilter filter) {}

    @SuppressWarnings("deprecation")
    @Override public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}

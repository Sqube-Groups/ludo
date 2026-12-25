package app.ludo.offline;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

/** A player's place beside the board: avatar tile, dice tile, and an arrow when it is time to roll. */
final class SeatView extends ViewGroup {
    private static final int FRAME = 0xFFFFFFFF, WELL = 0xFF0A2468;
    final DiceView dice;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();
    private final int color;
    private final boolean left, bot;
    private boolean active, waiting;
    private int home;
    private String place = "";
    private float tile;

    SeatView(Context c, int color, boolean left, boolean bot) {
        super(c);
        this.color = color;
        this.left = left;
        this.bot = bot;
        dice = new DiceView(c);
        addView(dice);
        setWillNotDraw(false);
    }

    void set(boolean active, int home, String place) {
        this.active = active;
        this.home = home;
        this.place = place;
        if (!active) waiting = false;
        dice.setVisibility(active ? VISIBLE : INVISIBLE);
        invalidate();
    }

    void setWaiting(boolean on) {
        waiting = on;
        dice.setReady(on);
        invalidate();
    }

    /** Width is two tiles plus room for the arrow. */
    @Override protected void onMeasure(int w, int h) {
        tile = MeasureSpec.getSize(h);
        int die = MeasureSpec.makeMeasureSpec(Math.round(tile * .94f), MeasureSpec.EXACTLY);
        dice.measure(die, die);
        setMeasuredDimension(Math.round(tile * 2.6f), Math.round(tile));
    }

    /** Left edge of a tile. Tile 0 is the avatar, tile 1 the dice; the right side is mirrored. */
    private float edge(int index) {
        return left ? index * tile * 1.02f : getWidth() - tile - index * tile * 1.02f;
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int d = dice.getMeasuredWidth(), x = Math.round(edge(1) + (tile - d) / 2), y = Math.round((tile - d) / 2);
        dice.layout(x, y, x + d, y + d);
    }

    private void fill(int c) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(c);
    }

    private void box(Canvas canvas, float x, float inset, int c) {
        fill(c);
        rect.set(x + inset, inset, x + tile - inset, tile - inset);
        float r = tile * .17f - inset * .6f;
        canvas.drawRoundRect(rect, r, r, paint);
    }

    @Override protected void onDraw(Canvas canvas) {
        int own = Ui.COLORS[color];
        float line = tile * .045f;
        // Dice tile
        box(canvas, edge(1), 0, active ? Ui.GOLD : 0x66FFFFFF);
        box(canvas, edge(1), line, active ? Ui.darker(own, .55f) : WELL);
        // Avatar tile
        float x = edge(0);
        box(canvas, x, 0, active ? Ui.GOLD : FRAME);
        box(canvas, x, line, own);
        canvas.save();
        rect.set(x + line, line, x + tile - line, tile - line);
        path.reset();
        path.addRoundRect(rect, tile * .14f, tile * .14f, Path.Direction.CW);
        canvas.clipPath(path);
        canvas.translate(x + tile / 2, 0);
        canvas.scale(tile, tile);
        int dark = Ui.darker(own, .55f);
        if (place.isEmpty()) {
            if (bot) drawRobot(canvas, dark); else drawPerson(canvas, dark);
        } else {
            fill(Ui.on(own));
            paint.setTypeface(Ui.font(getContext(), true));
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.save();
            canvas.scale(.01f, .01f);
            paint.setTextSize(38);
            canvas.drawText(place, 0, 53, paint);
            canvas.restore();
        }
        // One dot for each token, filled once it is home
        fill(0x99000000);
        canvas.drawRect(-.5f, .78f, .5f, 1, paint);
        for (int i = 0; i < 4; i++) {
            fill(i < home ? Ui.GOLD : 0x66FFFFFF);
            canvas.drawCircle((i - 1.5f) * .19f, .87f, .06f, paint);
        }
        canvas.restore();
        if (waiting) {
            float bob = (float) Math.sin(SystemClock.uptimeMillis() / 140.0) * tile * .06f;
            float tip = left ? edge(1) + tile * 1.12f + bob : edge(1) - tile * .12f - bob, way = left ? 1 : -1;
            path.reset();
            path.moveTo(tip, tile * .5f);
            path.lineTo(tip + way * tile * .3f, tile * .28f);
            path.lineTo(tip + way * tile * .3f, tile * .72f);
            path.close();
            fill(Ui.GOLD);
            canvas.drawPath(path, paint);
            postInvalidateOnAnimation();
        }
    }

    private void drawPerson(Canvas canvas, int dark) {
        fill(dark);
        canvas.drawOval(-.36f, .56f, .36f, 1.2f, paint);
        canvas.drawCircle(0, .33f, .2f, paint);
        fill(FRAME);
        canvas.drawOval(-.31f, .61f, .31f, 1.2f, paint);
        canvas.drawCircle(0, .33f, .155f, paint);
    }

    private void drawRobot(Canvas canvas, int dark) {
        fill(dark);
        canvas.drawRect(-.02f, .1f, .02f, .24f, paint);
        canvas.drawCircle(0, .12f, .05f, paint);
        canvas.drawRoundRect(-.31f, .22f, .31f, .68f, .12f, .12f, paint);
        fill(FRAME);
        canvas.drawRoundRect(-.265f, .265f, .265f, .635f, .085f, .085f, paint);
        fill(dark);
        canvas.drawCircle(-.115f, .42f, .055f, paint);
        canvas.drawCircle(.115f, .42f, .055f, paint);
        canvas.drawRoundRect(-.11f, .53f, .11f, .565f, .02f, .02f, paint);
    }
}

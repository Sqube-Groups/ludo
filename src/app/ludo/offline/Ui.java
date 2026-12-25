package app.ludo.offline;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared colours, type and controls. */
final class Ui {
    static final int BACK = 0xFF0B2C86, PANEL = 0xFF0C2873, LINE = 0xFF4A68B8;
    static final int TEXT = 0xFFFFFFFF, SOFT = 0xFFC6D6FF, INK = 0xFF12204D, GOLD = 0xFFFFC531;
    static final int[] COLORS = {0xFFE5383B, 0xFF1FA35B, 0xFFFFC22E, 0xFF2D7FF0};
    static final String[] NAMES = {"Red", "Green", "Yellow", "Blue"};

    private static Typeface regular, bold;

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static Typeface font(Context c, boolean heavy) {
        if (regular == null) {
            regular = load(c, 500);
            bold = load(c, 700);
        }
        return heavy ? bold : regular;
    }

    private static Typeface load(Context c, int weight) {
        Typeface t = new Typeface.Builder(c.getAssets(), "baloo2.ttf")
            .setFontVariationSettings("'wght' " + weight).setWeight(weight).build();
        return t != null ? t : Typeface.create(Typeface.DEFAULT, weight > 600 ? Typeface.BOLD : Typeface.NORMAL);
    }

    static int darker(int color, float keep) {
        return Color.rgb(Math.round(Color.red(color) * keep), Math.round(Color.green(color) * keep),
            Math.round(Color.blue(color) * keep));
    }

    /** Text colour that stays readable on a player colour. */
    static int on(int color) {
        return color == COLORS[2] || color == GOLD ? INK : TEXT;
    }

    static GradientDrawable box(Context c, int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    static TextView text(Context c, String s, float sp, int color, boolean heavy) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setTypeface(font(c, heavy));
        v.setIncludeFontPadding(false);
        return v;
    }

    /** A raised button that sinks when pressed. */
    static TextView button(Context c, String label, int color, Runnable action) {
        TextView v = text(c, label, 20, on(color), true);
        v.setGravity(Gravity.CENTER);
        int edge = dp(c, 5);
        LayerDrawable up = new LayerDrawable(new Drawable[] {box(c, darker(color, .68f), 18), box(c, color, 18)});
        up.setLayerInset(1, 0, 0, 0, edge);
        LayerDrawable down = new LayerDrawable(new Drawable[] {box(c, darker(color, .9f), 18)});
        down.setLayerInset(0, 0, edge, 0, 0);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_pressed}, down);
        states.addState(new int[] {}, up);
        v.setBackground(states);
        v.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12) + edge);
        v.setMinHeight(dp(c, 60));
        click(v, action);
        return v;
    }

    static void click(View v, Runnable action) {
        v.setFocusable(true);
        v.setOnClickListener(x -> action.run());
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Button");
            }
        });
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams wide(Context c, float top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(c, top);
        return p;
    }

    static LinearLayout.LayoutParams share(float weight) {
        return new LinearLayout.LayoutParams(0, -2, weight);
    }

    static View space(Context c, float weight) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, 0, weight));
        return v;
    }

    interface Pick { void at(int index); }

    /** A row of options with one selected. */
    static LinearLayout choice(Context c, String[] labels, int selected, Pick pick) {
        LinearLayout group = row(c);
        group.setBackground(box(c, PANEL, 16));
        int gap = dp(c, 4);
        group.setPadding(gap, gap, gap, gap);
        TextView[] items = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            int index = i;
            TextView item = text(c, labels[i], 17, TEXT, true);
            item.setGravity(Gravity.CENTER);
            item.setMinHeight(dp(c, 48));
            click(item, () -> {
                paint(c, items, index);
                pick.at(index);
            });
            items[i] = item;
            group.addView(item, share(1));
        }
        paint(c, items, selected);
        return group;
    }

    private static void paint(Context c, TextView[] items, int selected) {
        for (int i = 0; i < items.length; i++) {
            boolean on = i == selected;
            items[i].setSelected(on);
            items[i].setBackground(on ? box(c, GOLD, 13) : null);
            items[i].setTextColor(on ? INK : SOFT);
        }
    }
}

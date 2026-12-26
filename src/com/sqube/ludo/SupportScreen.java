package com.sqube.ludo;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.UnaryOperator;

/** The optional "Support Sqube" page. Every price on it comes from Google Play. */
final class SupportScreen extends LinearLayout implements Support.Listener {
    private final Activity page;
    private final UnaryOperator<String> words;
    private final LinearLayout amounts;
    private final TextView badge, message;
    final Support support;

    /** @param words gives the text for a key such as "s_why" */
    SupportScreen(Activity page, UnaryOperator<String> words) {
        super(page);
        this.page = page;
        this.words = words;
        setOrientation(VERTICAL);
        add("s_why", 19, Ui.TEXT, 20);
        add("s_same", 17, Ui.SOFT, 12);
        badge = add("supporter", 19, Ui.GOLD, 20);
        badge.setText("★ " + words.apply("supporter"));
        amounts = Ui.column(page);
        addView(amounts, Ui.wide(page, 12));
        message = add("s_loading", 17, Ui.TEXT, 18);
        message.setGravity(Gravity.CENTER);
        message.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        add("s_note", 15, Ui.SOFT, 18);
        support = new Support(page, this);
        support.open();
    }

    private TextView add(String key, float size, int color, int top) {
        TextView t = Ui.text(page, words.apply(key), size, color, false);
        addView(t, Ui.wide(page, top));
        return t;
    }

    @Override public void onChanged() {
        badge.setVisibility(Support.isSupporter(page) ? VISIBLE : GONE);
        amounts.removeAllViews();
        if (support == null || support.state == Support.State.LOADING) {
            say("s_loading");
            return;
        }
        if (support.state == Support.State.UNAVAILABLE) {
            say("s_none");
            amounts.addView(Ui.button(page, words.apply("retry"), Ui.PANEL, support::open), Ui.wide(page, 8));
            return;
        }
        message.setVisibility(GONE);
        for (Support.Offer o : support.offers) amounts.addView(amount(o), Ui.wide(page, 10));
    }

    private View amount(Support.Offer o) {
        LinearLayout row = Ui.row(page);
        row.setBackground(Ui.box(page, Ui.PANEL, 16));
        row.setMinimumHeight(Ui.dp(page, 60));
        row.setPadding(Ui.dp(page, 18), 0, Ui.dp(page, 18), 0);
        row.addView(Ui.text(page, words.apply(o.id), 19, Ui.TEXT, true), Ui.share(1));
        row.addView(Ui.text(page, o.price, 19, Ui.GOLD, true));
        Ui.click(row, () -> support.buy(page, o));
        return row;
    }

    @Override public void onEvent(Support.Event e) {
        say(e == Support.Event.THANKS ? "s_thanks" : e == Support.Event.PENDING ? "s_pending"
            : e == Support.Event.CANCELLED ? "s_cancelled" : "s_failed");
    }

    private void say(String key) {
        message.setText(words.apply(key));
        message.setVisibility(VISIBLE);
    }
}

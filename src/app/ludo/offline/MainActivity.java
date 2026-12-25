package app.ludo.offline;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Insets;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.security.SecureRandom;

/** Home, setup, results, settings and rules. The game itself is in GameScreen. */
public final class MainActivity extends Activity {
    private static final int[][] SEATS = {{0, 2}, {0, 1, 2}, {0, 1, 2, 3}};
    private FrameLayout root;
    private Store store;
    private Sfx sfx;
    private GameScreen table;
    private Dialog dialog;
    private boolean atHome, foreground;

    // Choices on the setup screen, kept so "Play again" can reuse them.
    private boolean againstBots;
    private int players = 4, myColor = 0, level = Bot.NORMAL;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        sfx = new Sfx(this);
        root = new FrameLayout(this);
        root.setBackground(new Backdrop(this));
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                // The table's top corners sit beside a centred camera hole, so it can use that strip.
                DisplayCutout hole = insets.getDisplayCutout();
                Rect at = hole == null ? null : hole.getBoundingRectTop();
                boolean centred = at != null && !at.isEmpty() && at.left > dp(72) && at.right < v.getWidth() - dp(72)
                    && at.bottom <= dp(56);
                v.setPadding(i.left, table != null && centred ? 0 : i.top, i.right, i.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams p = getWindow().getAttributes();
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(p);
        }
        showHome();
    }

    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) fullScreen(getWindow());
    }

    /** Hides the status and navigation bars. A swipe from the edge shows them briefly. */
    @SuppressWarnings("deprecation")
    private static void fullScreen(Window w) {
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            WindowInsetsController c = w.getDecorView().getWindowInsetsController();
            if (c == null) return;
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            c.hide(WindowInsets.Type.systemBars());
        } else {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        foreground = true;
        if (table != null && dialog == null) table.resume();
    }

    @Override protected void onPause() {
        foreground = false;
        if (table != null) table.pause();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (dialog != null) dialog.dismiss();
        sfx.release();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (atHome) super.onBackPressed();
        else showHome(); // A running game is already saved.
    }

    private void show(View screen, boolean home) {
        if (table != null) table.pause();
        table = null;
        atHome = home;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        View focus = getCurrentFocus();
        if (focus != null) {
            ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
        root.requestApplyInsets();
        root.removeAllViews();
        root.addView(screen, new FrameLayout.LayoutParams(-1, -1));
        screen.setAlpha(0);
        screen.animate().alpha(1).setDuration(160);
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    /** A scrolling page whose content stays a comfortable width on tablets. */
    private View page(LinearLayout content) {
        content.setPadding(dp(20), dp(12), dp(20), dp(20));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        FrameLayout frame = new FrameLayout(this);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, dp(480));
        frame.addView(content, new FrameLayout.LayoutParams(width, -1, Gravity.CENTER_HORIZONTAL));
        scroll.addView(frame);
        return scroll;
    }

    private View bar(String title, boolean settings) {
        LinearLayout bar = Ui.row(this);
        bar.addView(new IconView(this, IconView.BACK, "Back to home", this::showHome), dp(48), dp(48));
        TextView t = Ui.text(this, title, 24, Ui.TEXT, true);
        t.setPadding(dp(14), 0, 0, 0);
        bar.addView(t, Ui.share(1));
        if (settings) bar.addView(new IconView(this, IconView.SETTINGS, "Settings", this::showSettings), dp(48), dp(48));
        return bar;
    }

    // ---- Home ----

    private void showHome() {
        LinearLayout c = Ui.column(this);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(Ui.space(this, 1));
        TextView title = Ui.text(this, "Ludo", 68, Ui.TEXT, true);
        title.setGravity(Gravity.CENTER);
        c.addView(title);
        c.setClipChildren(false);
        BoardView board = new BoardView(this);
        board.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Engine scene = new Engine(new int[] {1, 1, 1, 1}, 0, 0);
        int[][] places = {{4, 24, -1, 53}, {9, 30, -1, -1}, {3, 19, 56, -1}, {12, -1, 45, -1}};
        for (int i = 0; i < 4; i++) scene.pos[i] = places[i];
        board.sync(scene);
        // Everything else on this page needs about 500dp of height.
        int side = Math.max(dp(190), Math.min(getResources().getDisplayMetrics().widthPixels - dp(32),
            getResources().getDisplayMetrics().heightPixels - dp(530)));
        side = Math.min(side, dp(440));
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(side, side);
        at.setMargins(0, dp(8), 0, dp(28));
        c.addView(board, at);
        Engine saved = store.loadGame();
        if (saved != null) {
            c.addView(Ui.button(this, "Continue game", Ui.GOLD, () -> play(saved, store.loadNames())), Ui.wide(this, 0));
        }
        c.addView(Ui.button(this, "Play vs computer", Ui.COLORS[0], () -> showSetup(true)), Ui.wide(this, 12));
        c.addView(Ui.button(this, "Play with friends", Ui.COLORS[3], () -> showSetup(false)), Ui.wide(this, 12));
        LinearLayout links = Ui.row(this);
        links.addView(link("How to play", this::showRules), Ui.share(1));
        links.addView(link("Settings", this::showSettings), Ui.share(1));
        c.addView(links, Ui.wide(this, 12));
        credits(c, "Developed by Sqube Groups", "Contributor: Shreenidhi H D");
        c.addView(Ui.space(this, 1));
        show(page(c), true);
    }

    /** Who made the game, shown at the bottom of the home page. */
    private void credits(LinearLayout c, String developer, String contributor) {
        TextView made = Ui.text(this, developer, 15, Ui.GOLD, true);
        made.setGravity(Gravity.CENTER);
        c.addView(made, Ui.wide(this, 8));
        TextView by = Ui.text(this, contributor, 14, Ui.SOFT, false);
        by.setGravity(Gravity.CENTER);
        c.addView(by, Ui.wide(this, 0));
    }

    private TextView link(String label, Runnable action) {
        TextView t = Ui.text(this, label, 18, Ui.SOFT, true);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(48));
        Ui.click(t, action);
        return t;
    }

    // ---- Setup ----

    private void showSetup(boolean bots) {
        againstBots = bots;
        LinearLayout c = Ui.column(this);
        c.addView(bar(bots ? "Play vs computer" : "Play with friends", false));
        LinearLayout people = Ui.column(this);
        String[] names = store.loadNames();
        heading(c, "Players");
        c.addView(Ui.choice(this, new String[] {"2", "3", "4"}, players - 2, i -> {
            players = i + 2;
            if (!bots) fillNames(people, names);
        }), Ui.wide(this, 6));
        if (bots) {
            heading(c, "Your colour");
            c.addView(colours(), Ui.wide(this, 6));
            heading(c, "Computer level");
            c.addView(Ui.choice(this, new String[] {"Easy", "Normal", "Hard"}, level, i -> level = i), Ui.wide(this, 6));
        } else {
            heading(c, "Names");
            fillNames(people, names);
            c.addView(people);
            TextView hint = Ui.text(this, "Pass the phone around. Everyone plays on this device.", 16, Ui.SOFT, false);
            c.addView(hint, Ui.wide(this, 14));
        }
        View gap = Ui.space(this, 1);
        gap.setMinimumHeight(dp(24));
        c.addView(gap);
        if (store.loadGame() != null) {
            TextView warn = Ui.text(this, "Starting a new game replaces your saved one.", 16, Ui.SOFT, false);
            warn.setGravity(Gravity.CENTER);
            c.addView(warn, Ui.wide(this, 20));
        }
        c.addView(Ui.button(this, "Start game", Ui.GOLD, () -> {
            if (!bots) {
                for (int i = 0; i < 4; i++) names[i] = Store.clean(names[i], Ui.NAMES[i]);
                store.saveNames(names);
            }
            start();
        }), Ui.wide(this, 12));
        show(page(c), false);
    }

    private void heading(LinearLayout c, String s) {
        c.addView(Ui.text(this, s, 18, Ui.SOFT, true), Ui.wide(this, 24));
    }

    private View colours() {
        LinearLayout row = Ui.row(this);
        TextView[] items = new TextView[4];
        Runnable paint = () -> {
            for (int i = 0; i < 4; i++) {
                android.graphics.drawable.GradientDrawable d = Ui.box(this, Ui.COLORS[i], 16);
                boolean on = i == myColor;
                if (on) d.setStroke(dp(4), Ui.TEXT);
                items[i].setBackground(d);
                items[i].setSelected(on);
                items[i].setAlpha(on ? 1 : .72f);
            }
        };
        for (int i = 0; i < 4; i++) {
            int index = i;
            TextView t = items[i] = Ui.text(this, Ui.NAMES[i], 17, Ui.on(Ui.COLORS[i]), true);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(dp(60));
            Ui.click(t, () -> {
                myColor = index;
                paint.run();
            });
            LinearLayout.LayoutParams p = Ui.share(1);
            if (i > 0) p.leftMargin = dp(8);
            row.addView(t, p);
        }
        paint.run();
        return row;
    }

    private void fillNames(LinearLayout people, String[] names) {
        people.removeAllViews();
        for (int color : SEATS[players - 2]) {
            EditText e = new EditText(this);
            e.setText(names[color].equals(Ui.NAMES[color]) ? "" : names[color]);
            e.setHint(Ui.NAMES[color]);
            e.setHintTextColor(Ui.SOFT);
            e.setTextColor(Ui.TEXT);
            e.setTextSize(19);
            e.setTypeface(Ui.font(this, true));
            e.setSingleLine();
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
            e.setFilters(new InputFilter[] {new InputFilter.LengthFilter(Store.NAME_LIMIT)});
            e.setBackground(Ui.box(this, Ui.PANEL, 16));
            e.setPadding(dp(16), dp(12), dp(16), dp(12));
            e.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void afterTextChanged(Editable s) {
                    names[color] = s.toString();
                }
            });
            LinearLayout row = Ui.row(this);
            View dot = new View(this);
            dot.setBackground(Ui.box(this, Ui.COLORS[color], 14));
            row.addView(dot, dp(28), dp(28));
            LinearLayout.LayoutParams p = Ui.share(1);
            p.leftMargin = dp(12);
            row.addView(e, p);
            people.addView(row, Ui.wide(this, 8));
        }
    }

    private void start() {
        int[] kinds = new int[4];
        int offset = againstBots ? myColor : 0;
        for (int seat : SEATS[players - 2]) kinds[(seat + offset) % 4] = againstBots ? Engine.BOT : Engine.HUMAN;
        if (againstBots) kinds[myColor] = Engine.HUMAN;
        SecureRandom random = new SecureRandom();
        int first;
        do first = random.nextInt(4); while (kinds[first] == Engine.OFF);
        Engine e = new Engine(kinds, level, first);
        store.saveGame(e);
        play(e, store.loadNames());
    }

    // ---- Game and results ----

    private void play(Engine e, String[] names) {
        // Play again after "Continue" should use the same kind of game.
        againstBots = false;
        for (int c = 0; c < 4; c++) if (e.kind[c] == Engine.BOT) againstBots = true;
        players = e.playerCount();
        level = e.level;
        if (againstBots) {
            for (int c = 0; c < 4; c++) {
                names[c] = e.kind[c] == Engine.HUMAN ? "You" : Ui.NAMES[c];
                if (e.kind[c] == Engine.HUMAN) myColor = c;
            }
        }
        LinearLayout c = Ui.column(this);
        View bar = bar("", true);
        bar.setPadding(dp(10), dp(8), dp(10), dp(8));
        c.addView(bar);
        GameScreen game = new GameScreen(this, e, names, store, sfx, result -> showResults(result, names));
        c.addView(game, new LinearLayout.LayoutParams(-1, 0, 1));
        show(c, false);
        table = game;
        root.requestApplyInsets();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (foreground) game.resume();
    }

    private void showResults(Engine e, String[] names) {
        LinearLayout c = Ui.column(this);
        c.addView(Ui.space(this, 1));
        int winner = e.order[0];
        String line = names[winner].equals("You") ? "You win!" : names[winner] + " wins!";
        TextView title = Ui.text(this, line, 44, Ui.TEXT, true);
        title.setGravity(Gravity.CENTER);
        c.addView(title, Ui.wide(this, 0));
        View gap = new View(this);
        c.addView(gap, 0, dp(20));
        for (int i = 0; i < 4 && e.order[i] >= 0; i++) {
            int color = e.order[i];
            int text = i == 0 ? Ui.on(Ui.COLORS[color]) : Ui.TEXT;
            LinearLayout row = Ui.row(this);
            row.setPadding(dp(18), dp(i == 0 ? 20 : 14), dp(18), dp(i == 0 ? 20 : 14));
            row.setBackground(Ui.box(this, i == 0 ? Ui.COLORS[color] : Ui.PANEL, 18));
            row.addView(Ui.text(this, String.valueOf(i + 1), 24, text, true), dp(34), -2);
            View dot = new View(this);
            dot.setBackground(Ui.box(this, i == 0 ? text : Ui.COLORS[color], 9));
            row.addView(dot, dp(18), dp(18));
            TextView name = Ui.text(this, names[color], 21, text, true);
            name.setPadding(dp(12), 0, dp(12), 0);
            row.addView(name, Ui.share(1));
            row.addView(Ui.text(this, e.tokensHome(color) + " of 4 home", 16, text, false));
            c.addView(row, Ui.wide(this, 8));
        }
        c.addView(Ui.space(this, 1));
        c.addView(Ui.button(this, "Play again", Ui.GOLD, this::start), Ui.wide(this, 28));
        c.addView(link("Home", this::showHome), Ui.wide(this, 8));
        FrameLayout party = new FrameLayout(this);
        party.addView(new ConfettiView(this));
        party.addView(page(c));
        show(party, false);
    }

    // ---- Dialogs ----

    private void open(String title, LinearLayout body, String close) {
        if (dialog != null) return;
        if (table != null) table.pause();
        LinearLayout box = Ui.column(this);
        box.setBackground(Ui.box(this, Ui.PANEL, 24));
        box.setPadding(dp(22), dp(22), dp(22), dp(22));
        box.addView(Ui.text(this, title, 26, Ui.TEXT, true));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(body);
        LinearLayout.LayoutParams fit = new LinearLayout.LayoutParams(-1, -2, 1);
        fit.topMargin = dp(10);
        box.addView(scroll, fit);
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        box.addView(Ui.button(this, close, Ui.GOLD, d::dismiss), Ui.wide(this, 18));
        d.setContentView(box);
        d.setOnDismissListener(x -> {
            dialog = null;
            if (table != null && foreground) table.resume();
        });
        Window w = d.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        dialog = d;
        d.show();
        fullScreen(w);
        w.setLayout(Math.min(getResources().getDisplayMetrics().widthPixels - dp(32), dp(440)), -2);
    }

    private interface Change { void to(boolean on); }

    private void showSettings() {
        LinearLayout b = Ui.column(this);
        b.addView(toggle("Sound", store.sound, v -> store.sound = v));
        b.addView(toggle("Vibration", store.vibrate, v -> store.vibrate = v));
        b.addView(toggle("Fast animations", store.fast, v -> store.fast = v));
        b.addView(toggle("Move automatically when there is one choice", store.autoMove, v -> store.autoMove = v));
        open("Settings", b, "Done");
    }

    private View toggle(String label, boolean start, Change change) {
        LinearLayout row = Ui.row(this);
        row.setMinimumHeight(dp(60));
        row.addView(Ui.text(this, label, 19, Ui.TEXT, false), Ui.share(1));
        FrameLayout track = new FrameLayout(this);
        track.setPadding(dp(4), dp(4), dp(4), dp(4));
        View knob = new View(this);
        knob.setBackground(Ui.box(this, Ui.TEXT, 12));
        FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(dp(24), dp(24));
        track.addView(knob, at);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(54), dp(32));
        size.leftMargin = dp(12);
        row.addView(track, size);
        boolean[] on = {start};
        Runnable paint = () -> {
            track.setBackground(Ui.box(this, on[0] ? Ui.COLORS[1] : Ui.LINE, 16));
            at.gravity = on[0] ? Gravity.END : Gravity.START;
            knob.setLayoutParams(at);
        };
        paint.run();
        row.setFocusable(true);
        row.setContentDescription(label);
        row.setOnClickListener(v -> {
            on[0] = !on[0];
            paint.run();
            change.to(on[0]);
            store.saveSettings();
        });
        row.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Switch");
                info.setCheckable(true);
                info.setChecked(on[0]);
            }
        });
        return row;
    }

    private void showRules() {
        LinearLayout b = Ui.column(this);
        String[][] rules = {
            {"Goal", "Bring all four of your tokens around the board and into the centre."},
            {"Leaving the yard", "Roll a 6 to bring a token out to your start square."},
            {"Extra rolls", "You roll again after a 6, a capture or getting a token home. Three sixes in a row lose the turn."},
            {"Capturing", "Land on a rival's square to send every token there back to its yard."},
            {"Safe squares", "Tokens on a star or a coloured start square cannot be captured."},
            {"Getting home", "You need the exact number to reach the centre."},
        };
        for (String[] r : rules) {
            b.addView(Ui.text(this, r[0], 19, Ui.GOLD, true), Ui.wide(this, 12));
            TextView t = Ui.text(this, r[1], 17, Ui.TEXT, false);
            b.addView(t, Ui.wide(this, 2));
        }
        open("How to play", b, "Got it");
    }
}

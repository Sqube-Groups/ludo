package app.ludo.offline;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.security.SecureRandom;

/** The table: board, four player seats and the turn loop. */
final class GameScreen extends ViewGroup {
    interface Ended { void show(Engine result); }

    private static final String[] PLACES = {"1st", "2nd", "3rd", "4th"};
    /** Seat position of each colour as {column, row}, beside its own yard. */
    private static final int[][] CORNER = {{0, 1}, {0, 0}, {1, 0}, {1, 1}};

    private final Engine game;
    private final String[] names;
    private final Store store;
    private final Sfx sfx;
    private final Ended ended;
    private final SecureRandom random = new SecureRandom();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final BoardView board;
    private final DiceView[] dice = new DiceView[4];
    private final SeatView[] seats = new SeatView[4];
    private final TextView[] titles = new TextView[4];
    private final TextView status;
    private final DiceView centre;
    private boolean resumed;

    GameScreen(Context c, Engine game, String[] names, Store store, Sfx sfx, Ended ended) {
        super(c);
        this.game = game;
        this.names = names;
        this.store = store;
        this.sfx = sfx;
        this.ended = ended;
        board = new BoardView(c);
        setClipChildren(false); // Tokens on the top row stand slightly above the board.
        addView(board);
        for (int i = 0; i < 4; i++) {
            int color = i;
            boolean left = CORNER[i][0] == 0;
            seats[i] = new SeatView(c, i, left, game.kind[i] == Engine.BOT);
            dice[i] = seats[i].dice;
            dice[i].setOnClickListener(v -> {
                if (resumed && dice[color].isEnabled()) roll();
            });
            titles[i] = Ui.text(c, names[i], 19, Ui.TEXT, true);
            titles[i].setSingleLine();
            titles[i].setEllipsize(TextUtils.TruncateAt.END);
            titles[i].setGravity(Gravity.CENTER_VERTICAL | (left ? Gravity.START : Gravity.END));
            int shown = game.kind[i] == Engine.OFF ? INVISIBLE : VISIBLE;
            seats[i].setVisibility(shown);
            titles[i].setVisibility(shown);
            addView(seats[i]);
            addView(titles[i]);
        }
        status = Ui.text(c, "", 19, Ui.TEXT, true);
        status.setGravity(Gravity.CENTER);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        addView(status);
        centre = DiceView.centre(c);
        addView(centre);
    }

    /** Seats sit against the board, with the name on the outer side. */
    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w), height = MeasureSpec.getSize(h);
        int name = lineHeight(30), message = lineHeight(40), gaps = 4 * gap();
        int tile = Math.max(dp(48), Math.min(dp(76), (height - width - 2 * name - message - gaps) / 2));
        int side = Math.max(1, Math.min(width, height - 2 * (tile + name) - message - gaps));
        board.measure(exactly(side), exactly(side));
        centre.measure(exactly(side * 2 / 5), exactly(side * 2 / 5));
        for (int c = 0; c < 4; c++) {
            seats[c].measure(0, exactly(tile));
            titles[c].measure(exactly(width / 2 - 2 * gap()), exactly(name));
        }
        status.measure(exactly(width), exactly(message));
        setMeasuredDimension(width, height);
    }

    private int dp(float v) {
        return Ui.dp(getContext(), v);
    }

    private int gap() {
        return dp(8);
    }

    private int lineHeight(int size) {
        return Math.round(dp(size) * Math.max(1, getResources().getConfiguration().fontScale));
    }

    private static int exactly(int size) {
        return MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY);
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int width = r - l, side = board.getMeasuredWidth(), x = (width - side) / 2, gap = gap();
        int tile = seats[0].getMeasuredHeight(), name = titles[0].getMeasuredHeight(), message = status.getMeasuredHeight();
        int total = side + 2 * (tile + name) + message + 4 * gap;
        int y = Math.max(0, (b - t - total) / 2) + name + tile + gap;
        board.layout(x, y, x + side, y + side);
        int half = centre.getMeasuredWidth() / 2, mx = width / 2, my = y + side / 2;
        centre.layout(mx - half, my - half, mx + half, my + half);
        for (int c = 0; c < 4; c++) {
            boolean left = CORNER[c][0] == 0, above = CORNER[c][1] == 0;
            int sw = seats[c].getMeasuredWidth(), sx = left ? x + gap : x + side - gap - sw;
            int sy = above ? y - gap - tile : y + side + gap;
            seats[c].layout(sx, sy, sx + sw, sy + tile);
            int tw = titles[c].getMeasuredWidth(), tx = left ? x + gap : x + side - gap - tw;
            int ty = above ? sy - name : sy + tile;
            titles[c].layout(tx, ty, tx + tw, ty + name);
        }
        int bottom = y + side + gap + tile + name + gap;
        status.layout(0, bottom, width, bottom + message);
    }

    // ---- Turn loop ----

    void resume() {
        if (resumed) return;
        resumed = true;
        board.sync(game);
        for (SeatView s : seats) s.setWaiting(false);
        if (game.over) {
            ended.show(game);
        } else if (game.dice > 0) {
            // The roll was saved before the app closed, so it cannot be rolled again.
            refresh();
            dice[game.turn].show(game.dice);
            board.setCount(game.dice);
            choose();
        } else {
            next();
        }
    }

    void pause() {
        resumed = false;
        handler.removeCallbacksAndMessages(null);
        board.cancel();
        centre.hideNow();
        for (DiceView d : dice) d.cancel();
    }

    private void later(long delay, Runnable r) {
        handler.postDelayed(r, store.fast ? delay / 2 : delay);
    }

    private boolean isBot() {
        return game.kind[game.turn] == Engine.BOT;
    }

    private String name() {
        return names[game.turn];
    }

    private void refresh() {
        for (int c = 0; c < 4; c++) {
            if (game.kind[c] == Engine.OFF) continue;
            boolean on = c == game.turn && !game.over;
            int place = game.place(c);
            seats[c].set(on, game.tokensHome(c), place >= 0 ? PLACES[place] : "");
            titles[c].setTextColor(on ? Ui.GOLD : Ui.TEXT);
            titles[c].setContentDescription(names[c] + ", " + game.tokensHome(c) + " of 4 home");
        }
        board.setActive(game.over ? -1 : game.turn);
    }

    private void next() {
        if (game.over) {
            refresh();
            sound(Sfx.WIN);
            later(900, () -> ended.show(game));
            return;
        }
        refresh();
        if (isBot()) {
            status.setText(name() + " is rolling");
            later(550, this::roll);
        } else {
            status.setText(name().equals("You") ? "Your turn. Tap the dice." : name() + ", tap the dice");
            seats[game.turn].setWaiting(true);
        }
    }

    private void roll() {
        int who = game.turn, value = random.nextInt(6) + 1;
        seats[who].setWaiting(false);
        Engine.Roll result = game.roll(value);
        store.saveGame(game);
        sound(Sfx.DICE);
        buzz(HapticFeedbackConstants.VIRTUAL_KEY);
        status.setText(" ");
        dice[who].roll(value, store.fast, () -> {});
        // The number stays in the middle for a moment before anything moves.
        centre.throwIn(value, store.fast, () -> later(480, () -> {
            centre.fadeOut();
            switch (result) {
                case CHOOSE:
                    board.setCount(value);
                    choose();
                    break;
                case THREE_SIXES:
                    status.setText("Three sixes in a row. Turn lost.");
                    later(1400, this::next);
                    break;
                case NO_MOVE_ROLL_AGAIN:
                    status.setText("No move for 6. Roll again.");
                    later(1000, this::next);
                    break;
                default:
                    status.setText("No move for " + value);
                    later(1000, this::next);
            }
        }));
    }

    private void choose() {
        if (isBot()) {
            later(350, () -> move(Bot.choose(game, random)));
            return;
        }
        int only = game.onlyMove();
        if (only >= 0 && store.autoMove) {
            later(200, () -> move(only));
            return;
        }
        status.setText("Rolled " + game.dice + ". Choose a token.");
        board.choose(game, this::move);
    }

    private void move(int token) {
        int who = game.turn;
        Engine.Move m = game.move(token);
        store.saveGame(game);
        status.setText(" ");
        board.animate(m, store.fast, () -> sound(Sfx.STEP), () -> {
            sound(Sfx.CAPTURE);
            buzz(HapticFeedbackConstants.LONG_PRESS);
            status.setText(names[who] + " captured " + names[m.captured.get(0)[0]]);
        }, () -> {
            if (m.reachedHome && !game.over) {
                sound(Sfx.HOME);
                status.setText(m.playerFinished ? names[who] + " finished " + PLACES[game.place(who)] : names[who] + " got a token home");
                later(800, this::next);
            } else {
                later(m.captured.isEmpty() ? 150 : 600, this::next);
            }
        });
    }

    private void sound(int id) {
        if (store.sound) sfx.play(id);
    }

    private void buzz(int kind) {
        if (store.vibrate) performHapticFeedback(kind);
    }
}

package app.ludo.offline;

import java.util.Random;

/** Computer player. It sees only the board and the dice already rolled, never future rolls. */
final class Bot {
    static final int EASY = 0, NORMAL = 1, HARD = 2;

    private Bot() {}

    static int choose(Engine e, Random random) {
        if (e.level == EASY && random.nextInt(3) > 0) {
            int t;
            do t = random.nextInt(4); while (!e.canMove(t));
            return t;
        }
        int me = e.turn, best = -1;
        double bestScore = 0;
        for (int t = 0; t < 4; t++) {
            if (!e.canMove(t)) continue;
            double score;
            if (e.level == HARD) {
                Engine after = new Engine(e);
                Engine.Move m = after.move(t);
                score = value(after, me) + (m.rollAgain ? 6 : 0);
            } else {
                score = simple(e, t);
            }
            if (best < 0 || score > bestScore) {
                best = t;
                bestScore = score;
            }
        }
        return best;
    }

    /** Ordinary priorities: capture, go home, leave the yard, reach safety, then advance. */
    private static double simple(Engine e, int token) {
        int from = e.pos[e.turn][token];
        Engine.Move m = new Engine(e).move(token);
        double s = m.to / 10.0;
        if (!m.captured.isEmpty()) s += 50;
        if (m.reachedHome) s += 40;
        if (from == Engine.YARD) s += 30;
        int square = Engine.square(e.turn, m.to);
        if (square < 0 || Engine.isSafe(square)) s += 15;
        return s;
    }

    private static double value(Engine e, int me) {
        double total = side(e, me);
        int rivals = 0;
        double theirs = 0;
        for (int c = 0; c < 4; c++) {
            if (c == me || e.kind[c] == Engine.OFF) continue;
            rivals++;
            theirs += e.progress(c);
        }
        return total - theirs / rivals;
    }

    private static double side(Engine e, int me) {
        double s = 0;
        for (int p : e.pos[me]) {
            if (p == Engine.YARD) continue;
            s += 12 + p;
            if (p == Engine.HOME) s += 14;
            else if (p > Engine.LAST_TRACK) s += 8;
            else if (Engine.isSafe(Engine.square(me, p))) s += 4;
            else s -= danger(e, me, p) * (p + 14);
        }
        return s;
    }

    /** Approximate chance that a rival lands on this square on their next turn. */
    private static double danger(Engine e, int me, int p) {
        double escape = 1;
        int here = Engine.square(me, p);
        for (int c = 0; c < 4; c++) {
            if (c == me) continue;
            for (int q : e.pos[c]) {
                int there = Engine.square(c, q);
                if (there < 0) continue;
                int gap = (here - there + Engine.TRACK) % Engine.TRACK;
                if (gap == 0 || q + gap > Engine.LAST_TRACK) continue;
                if (gap <= 6) escape *= 5 / 6.0;
                else if (gap < 12) escape *= 35 / 36.0;
            }
        }
        return 1 - escape;
    }
}

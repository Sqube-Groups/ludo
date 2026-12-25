package app.ludo.offline;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Ludo rules and game state. Contains no Android code so it can be tested on a computer.
 *
 * Colours are 0 red, 1 green, 2 yellow, 3 blue, in clockwise turn order.
 * A token position is -1 in the yard, 0..50 on the shared track counted from its own
 * start square, 51..55 in its home column and 56 when home.
 */
final class Engine {
    static final int OFF = 0, HUMAN = 1, BOT = 2;
    static final int YARD = -1, LAST_TRACK = 50, HOME = 56, TRACK = 52;

    enum Roll { CHOOSE, NO_MOVE, NO_MOVE_ROLL_AGAIN, THREE_SIXES }

    static final class Move {
        int color, token, from, to;
        /** Captured tokens as {color, token, position before capture}. */
        final List<int[]> captured = new ArrayList<>();
        boolean reachedHome, playerFinished, rollAgain;
    }

    final int[] kind = new int[4];
    final int[][] pos = new int[4][4];
    /** Finished players, best first. Unused places are -1. */
    final int[] order = {-1, -1, -1, -1};
    int level, turn, dice, sixes;
    boolean over;

    Engine(int[] kinds, int level, int firstTurn) {
        System.arraycopy(kinds, 0, kind, 0, 4);
        for (int[] row : pos) Arrays.fill(row, YARD);
        this.level = level;
        turn = firstTurn;
        if (playerCount() < 2 || kind[turn] == OFF) throw new IllegalArgumentException("players");
    }

    Engine(Engine other) {
        System.arraycopy(other.kind, 0, kind, 0, 4);
        System.arraycopy(other.order, 0, order, 0, 4);
        for (int c = 0; c < 4; c++) System.arraycopy(other.pos[c], 0, pos[c], 0, 4);
        level = other.level;
        turn = other.turn;
        dice = other.dice;
        sixes = other.sixes;
        over = other.over;
    }

    int playerCount() {
        int n = 0;
        for (int k : kind) if (k != OFF) n++;
        return n;
    }

    /** Index on the shared track, or -1 when the token is not on it. */
    static int square(int color, int p) {
        return p < 0 || p > LAST_TRACK ? -1 : (color * 13 + p) % TRACK;
    }

    /** The four start squares and the four star squares. */
    static boolean isSafe(int square) {
        return square % 13 == 0 || square % 13 == 8;
    }

    static int target(int p, int dice) {
        if (p == YARD) return dice == 6 ? 0 : -1;
        return p + dice <= HOME && p != HOME ? p + dice : -1;
    }

    boolean canMove(int token) {
        return dice > 0 && !over && target(pos[turn][token], dice) >= 0;
    }

    boolean anyMove() {
        for (int t = 0; t < 4; t++) if (canMove(t)) return true;
        return false;
    }

    /** The token to move when every legal move is the same, otherwise -1. */
    int onlyMove() {
        int found = -1;
        for (int t = 0; t < 4; t++) {
            if (!canMove(t)) continue;
            if (found >= 0 && pos[turn][found] != pos[turn][t]) return -1;
            if (found < 0) found = t;
        }
        return found;
    }

    Roll roll(int value) {
        if (over || dice != 0) throw new IllegalStateException("not waiting for a roll");
        if (value < 1 || value > 6) throw new IllegalArgumentException("dice");
        sixes = value == 6 ? sixes + 1 : 0;
        if (sixes == 3) {
            nextTurn();
            return Roll.THREE_SIXES;
        }
        dice = value;
        if (anyMove()) return Roll.CHOOSE;
        dice = 0;
        if (value == 6) return Roll.NO_MOVE_ROLL_AGAIN;
        nextTurn();
        return Roll.NO_MOVE;
    }

    Move move(int token) {
        if (token < 0 || token > 3 || !canMove(token)) throw new IllegalStateException("illegal move");
        Move m = new Move();
        m.color = turn;
        m.token = token;
        m.from = pos[turn][token];
        m.to = target(m.from, dice);
        pos[turn][token] = m.to;
        int landed = square(turn, m.to);
        if (landed >= 0 && !isSafe(landed)) {
            for (int c = 0; c < 4; c++) {
                if (c == turn) continue;
                for (int t = 0; t < 4; t++) {
                    if (square(c, pos[c][t]) == landed) {
                        m.captured.add(new int[] {c, t, pos[c][t]});
                        pos[c][t] = YARD;
                    }
                }
            }
        }
        m.reachedHome = m.to == HOME;
        m.playerFinished = m.reachedHome && allHome(turn);
        m.rollAgain = !m.playerFinished && (dice == 6 || m.reachedHome || !m.captured.isEmpty());
        dice = 0;
        if (m.playerFinished) {
            addToOrder(turn);
            finishIfDecided();
        }
        if (!m.rollAgain && !over) nextTurn();
        return m;
    }

    boolean allHome(int color) {
        for (int p : pos[color]) if (p != HOME) return false;
        return true;
    }

    int tokensHome(int color) {
        int n = 0;
        for (int p : pos[color]) if (p == HOME) n++;
        return n;
    }

    /** 0 for first place, or -1 while still playing. */
    int place(int color) {
        for (int i = 0; i < 4; i++) if (order[i] == color) return i;
        return -1;
    }

    int progress(int color) {
        int sum = 0;
        for (int p : pos[color]) sum += p + 1;
        return sum;
    }

    private void addToOrder(int color) {
        for (int i = 0; i < 4; i++) {
            if (order[i] < 0) {
                order[i] = color;
                return;
            }
        }
    }

    private boolean playing(int color) {
        return kind[color] != OFF && place(color) < 0;
    }

    /** Ends the game once one player, or only computer players, are left. */
    private void finishIfDecided() {
        int left = 0, humans = 0;
        for (int c = 0; c < 4; c++) {
            if (!playing(c)) continue;
            left++;
            if (kind[c] == HUMAN) humans++;
        }
        if (left > 1 && humans > 0) return;
        while (left-- > 0) {
            int best = -1;
            for (int c = 0; c < 4; c++) {
                if (playing(c) && (best < 0 || progress(c) > progress(best))) best = c;
            }
            addToOrder(best);
        }
        over = true;
    }

    private void nextTurn() {
        sixes = 0;
        do turn = (turn + 1) % 4; while (!playing(turn));
    }

    String encode() {
        StringBuilder s = new StringBuilder("1");
        for (int v : kind) s.append(',').append(v);
        s.append(',').append(level).append(',').append(turn).append(',').append(dice).append(',').append(sixes);
        for (int v : order) s.append(',').append(v);
        for (int[] row : pos) for (int v : row) s.append(',').append(v);
        return s.toString();
    }

    /** Restores a saved game. Returns null unless every value describes a playable position. */
    static Engine decode(String text) {
        if (text == null || text.length() > 200) return null;
        try {
            String[] parts = text.split(",", -1);
            if (parts.length != 29 || !parts[0].equals("1")) return null;
            int[] v = new int[29];
            for (int i = 0; i < 29; i++) v[i] = Integer.parseInt(parts[i]);
            int[] kinds = Arrays.copyOfRange(v, 1, 5);
            for (int k : kinds) if (k < OFF || k > BOT) return null;
            if (v[5] < 0 || v[5] > 2 || v[6] < 0 || v[6] > 3) return null;
            if (v[7] < 0 || v[7] > 6 || v[8] < 0 || v[8] > 2) return null;
            Engine e = new Engine(kinds, v[5], v[6]);
            e.dice = v[7];
            e.sixes = v[8];
            for (int i = 0; i < 16; i++) {
                int p = v[13 + i];
                if (p < YARD || p > HOME || (kinds[i / 4] == OFF && p != YARD)) return null;
                e.pos[i / 4][i % 4] = p;
            }
            boolean ended = false;
            for (int i = 0; i < 4; i++) {
                int c = v[9 + i];
                if (c < -1 || c > 3) return null;
                if (c == -1) {
                    ended = true;
                    continue;
                }
                if (ended || kinds[c] == OFF || e.place(c) >= 0 || !e.allHome(c)) return null;
                e.order[i] = c;
            }
            int left = 0, humans = 0;
            for (int c = 0; c < 4; c++) {
                if (!e.playing(c)) continue;
                if (e.allHome(c)) return null;
                left++;
                if (kinds[c] == HUMAN) humans++;
            }
            if (left < 2 || humans < 1 || !e.playing(e.turn)) return null;
            if (e.dice > 0 && !e.anyMove()) return null;
            return e;
        } catch (IllegalArgumentException bad) {
            return null;
        }
    }
}

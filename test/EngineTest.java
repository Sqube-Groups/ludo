package com.sqube.ludo;

import java.util.Random;

public final class EngineTest {
    static final java.util.concurrent.atomic.LongAdder checks = new java.util.concurrent.atomic.LongAdder();

    static void check(boolean ok, String what) {
        checks.increment();
        if (!ok) throw new AssertionError(what);
    }

    static Engine two() {
        return new Engine(new int[] {1, 0, 1, 0}, 1, 0);
    }

    @org.junit.Test public void everything() { main(new String[0]); }

    public static void main(String[] args) {
        // Each part is independent, so they can run side by side.
        java.util.List<Runnable> parts = java.util.List.of(EngineTest::rules, EngineTest::saves,
            () -> games(2, 3000), () -> games(3, 3000), () -> games(4, 3000), EngineTest::strength);
        parts.parallelStream().forEach(Runnable::run);
        System.out.println("PASS " + checks + " checks");
    }

    static void rules() {
        Engine e = two();
        check(e.roll(5) == Engine.Roll.NO_MOVE && e.turn == 2, "yard needs a six, empty seat skipped");
        check(e.roll(6) == Engine.Roll.CHOOSE, "six opens");
        check(e.onlyMove() == 0, "four yard tokens are one choice");
        Engine.Move m = e.move(0);
        check(m.to == 0 && m.rollAgain && e.turn == 2, "six rolls again");
        check(e.roll(6) == Engine.Roll.CHOOSE && e.onlyMove() == -1, "two choices");
        e.move(1);
        check(e.roll(6) == Engine.Roll.THREE_SIXES && e.turn == 0 && e.sixes == 0, "third six loses the turn");

        e = two();
        e.pos[0][0] = 1;
        e.pos[2][0] = 30; // yellow 30 is square (26 + 30) % 52 = 4
        e.pos[2][1] = 30;
        e.roll(3);
        m = e.move(0);
        check(m.captured.size() == 2 && e.pos[2][0] == -1 && e.pos[2][1] == -1, "capture");
        check(m.rollAgain && e.turn == 0, "capture rolls again");

        e = two();
        e.pos[0][0] = 5;
        e.pos[2][0] = 34; // square 8, a star
        e.roll(3);
        m = e.move(0);
        check(m.captured.isEmpty() && e.pos[2][0] == 34 && e.turn == 2, "star is safe");

        e = two();
        e.pos[0][0] = 53;
        check(e.roll(4) == Engine.Roll.NO_MOVE, "exact roll needed");
        e.turn = 0;
        e.roll(3);
        m = e.move(0);
        check(m.reachedHome && m.rollAgain && !m.playerFinished, "home rolls again");

        e = two();
        for (int t = 0; t < 4; t++) e.pos[0][t] = t == 3 ? 55 : 56;
        check(e.roll(6) == Engine.Roll.NO_MOVE_ROLL_AGAIN && e.turn == 0, "blocked six rolls again");
        e.roll(1);
        m = e.move(3);
        check(m.playerFinished && e.over && e.order[0] == 0 && e.order[1] == 2, "game over and ranked");

        e = new Engine(new int[] {1, 2, 2, 2}, 1, 0);
        for (int t = 0; t < 4; t++) e.pos[0][t] = t == 3 ? 55 : 56;
        e.pos[3][0] = 20;
        e.roll(1);
        e.move(3);
        check(e.over && e.order[1] == 3 && e.order[3] >= 0, "ends when only computers remain");

        boolean threw = false;
        try { two().move(0); } catch (IllegalStateException x) { threw = true; }
        check(threw, "cannot move without rolling");
    }

    static void saves() {
        String good = two().encode();
        check(Engine.decode(good) != null, "round trip");
        String[] bad = {null, "", "x", good + ",1", good.replaceFirst("1", "2"), good.replace("-1", "57"),
            good.replace("-1", "99999999999"), "1,0,0,0,0" + good.substring(9), good.replace("-1", "-2")};
        for (String s : bad) check(Engine.decode(s) == null, "rejects " + s);
        Random r = new Random(4);
        for (int i = 0; i < 200000; i++) {
            String[] parts = good.split(",");
            for (int k = 0; k < 3; k++) parts[r.nextInt(29)] = String.valueOf(r.nextInt(62) - 3);
            Engine e = Engine.decode(String.join(",", parts));
            if (e == null) continue;
            for (int k = 0; k < 20 && !e.over; k++) step(e, r); // must never crash or hang
        }
    }

    static void step(Engine e, Random r) {
        if (e.dice == 0 && e.roll(1 + r.nextInt(6)) != Engine.Roll.CHOOSE) return;
        int t = Bot.choose(e, r);
        check(e.canMove(t), "bot move is legal");
        e.move(t);
    }

    static void games(int players, int count) {
        Random r = new Random(players);
        long turns = 0;
        for (int g = 0; g < count; g++) {
            int[] kinds = players == 2 ? new int[] {1, 0, 1, 0} : new int[] {1, 1, 1, players == 4 ? 1 : 0};
            Engine e = new Engine(kinds, g % 3, 0);
            int n = 0;
            while (!e.over) {
                step(e, r);
                check(++n < 20000, "game ends");
                if (!e.over) {
                    String s = e.encode();
                    Engine back = Engine.decode(s);
                    check(back != null && back.encode().equals(s), "every position saves: " + s);
                }
                for (int s = 0; s < 52; s++) {
                    if (Engine.isSafe(s)) continue;
                    int seen = -1;
                    for (int c = 0; c < 4; c++) for (int p : e.pos[c]) {
                        if (Engine.square(c, p) != s) continue;
                        check(seen < 0 || seen == c, "two colours share an unsafe square");
                        seen = c;
                    }
                }
            }
            for (int i = 0; i < players; i++) check(e.order[i] >= 0, "all ranked");
            turns += n;
        }
        System.out.println(players + " players: " + count + " games, average " + turns / count + " rolls");
    }

    static void strength() {
        for (int[] pair : new int[][] {{1, 0}, {2, 1}, {2, 0}}) {
            Random r = new Random(9);
            int wins = 0, n = 6000;
            for (int g = 0; g < n; g++) {
                Engine e = new Engine(new int[] {1, 0, 1, 0}, 0, g % 2 * 2);
                while (!e.over) {
                    e.level = e.turn == 0 ? pair[0] : pair[1];
                    step(e, r);
                }
                if (e.order[0] == 0) wins++;
            }
            System.out.printf("level %d beats level %d in %.1f%% of games%n", pair[0], pair[1], 100.0 * wins / n);
            check(wins > n / 2, "stronger level wins more");
        }
    }
}

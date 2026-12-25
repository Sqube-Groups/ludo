package app.ludo.offline;

import android.content.Context;
import android.content.SharedPreferences;

/** Settings and the current game, kept in the app's private storage. */
final class Store {
    static final int NAME_LIMIT = 12;
    private final SharedPreferences prefs;
    boolean sound, vibrate, fast, autoMove;

    Store(Context c) {
        prefs = c.getSharedPreferences("ludo", Context.MODE_PRIVATE);
        sound = prefs.getBoolean("sound", true);
        vibrate = prefs.getBoolean("vibrate", true);
        fast = prefs.getBoolean("fast", false);
        autoMove = prefs.getBoolean("autoMove", true);
    }

    void saveSettings() {
        prefs.edit().putBoolean("sound", sound).putBoolean("vibrate", vibrate)
            .putBoolean("fast", fast).putBoolean("autoMove", autoMove).apply();
    }

    Engine loadGame() {
        return Engine.decode(prefs.getString("game", null));
    }

    void saveGame(Engine e) {
        if (e.over) prefs.edit().remove("game").apply();
        else prefs.edit().putString("game", e.encode()).apply();
    }

    String[] loadNames() {
        String[] names = new String[4];
        for (int c = 0; c < 4; c++) names[c] = clean(prefs.getString("name" + c, ""), Ui.NAMES[c]);
        return names;
    }

    void saveNames(String[] names) {
        SharedPreferences.Editor e = prefs.edit();
        for (int c = 0; c < 4; c++) e.putString("name" + c, names[c]);
        e.apply();
    }

    static String clean(String s, String fallback) {
        s = s.replaceAll("\\p{Cntrl}", "").trim();
        if (s.length() > NAME_LIMIT) s = s.substring(0, NAME_LIMIT).trim();
        return s.isEmpty() ? fallback : s;
    }
}

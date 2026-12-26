package com.sqube.ludo;

import android.app.Activity;
import android.content.Context;

import java.util.Collections;
import java.util.List;

/** Used while payments are off: no payment library, no payment permission. See play-store/SUPPORT_PAYMENTS.md. */
final class Support {
    static final boolean ON = false;
    static final List<String> IDS = Collections.emptyList();

    enum State { LOADING, READY, UNAVAILABLE }
    enum Event { THANKS, PENDING, CANCELLED, FAILED }

    interface Listener {
        void onChanged();
        void onEvent(Event e);
    }

    static final class Offer {
        final String id = "", price = "";
    }

    final State state = State.UNAVAILABLE;
    final List<Offer> offers = Collections.emptyList();

    Support(Context c, Listener listener) {}

    static boolean isSupporter(Context c) { return false; }

    static Support finishEarlier(Context c, Listener listener) { return null; }

    void open() {}

    void close() {}

    void buy(Activity a, Offer o) {}
}

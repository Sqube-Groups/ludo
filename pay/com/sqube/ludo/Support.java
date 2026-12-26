package com.sqube.ludo;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClient.BillingResponseCode;
import com.android.billingclient.api.BillingClient.ProductType;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingFlowParams.ProductDetailsParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.ConsumeParams;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.ProductDetails.OneTimePurchaseOfferDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryProductDetailsParams.Product;
import com.android.billingclient.api.QueryPurchasesParams;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

/**
 * Optional one-time payments to Sqube through Google Play. They unlock nothing but a small badge,
 * and the app works the same without them. The same file is used in every Sqube app.
 */
final class Support implements PurchasesUpdatedListener {
    static final boolean ON = true;
    static final List<String> IDS = List.of("support_small", "support_medium", "support_large", "support_max");

    enum State { LOADING, READY, UNAVAILABLE }
    enum Event { THANKS, PENDING, CANCELLED, FAILED }

    interface Listener {
        /** The state or the badge changed. */
        void onChanged();
        void onEvent(Event e);
    }

    /** One amount, with the price exactly as Google Play words it for this user. */
    static final class Offer {
        final String id, price;
        private final ProductDetails details;
        private final String token;

        Offer(String id, String price, ProductDetails details, String token) {
            this.id = id;
            this.price = price;
            this.details = details;
            this.token = token;
        }
    }

    private static final String OPEN = "support_open", BADGE = "supporter", DONE = "support_done";

    private final SharedPreferences prefs;
    private final PublicKey key;
    private final Executor ui;
    private final Set<String> consuming = new HashSet<>();
    private BillingClient client;
    private Listener listener;
    private boolean closed;
    State state = State.LOADING;
    List<Offer> offers = Collections.emptyList();

    Support(Context c, Listener listener) {
        this(prefs(c), BuildConfig.PLAY_KEY, new Handler(Looper.getMainLooper())::post, listener);
        client = BillingClient.newBuilder(c.getApplicationContext()).setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection().build();
    }

    /** For tests, which bring their own client. */
    Support(SharedPreferences prefs, String key, Executor ui, Listener listener) {
        this.prefs = prefs;
        this.key = key(key);
        this.ui = ui;
        this.listener = listener;
    }

    void use(BillingClient c) { client = c; }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("support", Context.MODE_PRIVATE);
    }

    static boolean isSupporter(Context c) {
        return prefs(c).getBoolean(BADGE, false);
    }

    /** Finishes a payment that was cut short or was waiting for the bank. Does nothing for everyone else. */
    static Support finishEarlier(Context c, Listener listener) {
        if (!prefs(c).getBoolean(OPEN, false)) return null;
        Support s = new Support(c, listener);
        s.open();
        return s;
    }

    // ---- Connection ----

    /** Connects to Google Play and loads the amounts. Safe to call again to retry. */
    void open() {
        if (closed) return;
        if (key == null) { // purchases couldn't be checked, so none are offered
            set(State.UNAVAILABLE);
            return;
        }
        set(State.LOADING);
        if (client.isReady()) {
            load();
            return;
        }
        client.startConnection(new BillingClientStateListener() {
            @Override public void onBillingSetupFinished(BillingResult r) {
                ui.execute(() -> {
                    if (closed) return;
                    if (ok(r)) load();
                    else set(State.UNAVAILABLE);
                });
            }
            @Override public void onBillingServiceDisconnected() {} // the library reconnects by itself
        });
    }

    void close() {
        closed = true;
        listener = null;
        client.endConnection();
    }

    private void load() {
        recheck();
        List<Product> wanted = new ArrayList<>();
        for (String id : IDS) wanted.add(Product.newBuilder().setProductId(id).setProductType(ProductType.INAPP).build());
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(wanted).build(), (r, found) ->
            ui.execute(() -> show(r, found.getProductDetailsList())));
    }

    private void show(BillingResult r, List<ProductDetails> found) {
        List<Offer> list = new ArrayList<>();
        if (ok(r)) for (String id : IDS) for (ProductDetails d : found) {
            OneTimePurchaseOfferDetails o = d.getOneTimePurchaseOfferDetails();
            if (id.equals(d.getProductId()) && o != null) list.add(new Offer(id, o.getFormattedPrice(), d, o.getOfferToken()));
        }
        offers = list;
        set(list.isEmpty() ? State.UNAVAILABLE : State.READY);
    }

    // ---- Paying ----

    void buy(Activity a, Offer o) {
        prefs.edit().putBoolean(OPEN, true).apply(); // so a payment is finished even if the app is closed now
        ProductDetailsParams.Builder p = ProductDetailsParams.newBuilder().setProductDetails(o.details);
        if (o.token != null) p.setOfferToken(o.token);
        result(client.launchBillingFlow(a, BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(List.of(p.build())).build()), null);
    }

    @Override public void onPurchasesUpdated(BillingResult r, List<Purchase> list) {
        ui.execute(() -> result(r, list));
    }

    private void result(BillingResult r, List<Purchase> list) {
        switch (r.getResponseCode()) {
            case BillingResponseCode.OK:
                if (list != null) for (Purchase p : list) handle(p, true);
                break;
            case BillingResponseCode.USER_CANCELED:
                tell(Event.CANCELLED);
                break;
            case BillingResponseCode.ITEM_ALREADY_OWNED: // an earlier payment was never finished
                recheck();
                break;
            default:
                tell(Event.FAILED);
        }
    }

    /** Asks Google Play for payments that aren't finished yet: after a restart, a lost connection or a bank delay. */
    void recheck() {
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(ProductType.INAPP).build(), (r, list) ->
            ui.execute(() -> {
                if (!ok(r)) return;
                if (list.isEmpty()) prefs.edit().putBoolean(OPEN, false).apply();
                for (Purchase p : list) handle(p, false);
            }));
    }

    private void handle(Purchase p, boolean now) {
        if (Collections.disjoint(ids(p), IDS)) return;
        if (p.getPurchaseState() == Purchase.PurchaseState.PENDING) {
            if (now) tell(Event.PENDING);
            return;
        }
        if (p.getPurchaseState() != Purchase.PurchaseState.PURCHASED) return;
        if (!genuine(p)) { // left unfinished, so Google refunds it after three days
            if (now) tell(Event.FAILED);
            return;
        }
        // Remember it first: if the app dies here, the next start finishes it without counting it twice.
        if (remember(p.getPurchaseToken())) {
            tell(Event.THANKS);
            changed();
        }
        if (!consuming.add(p.getPurchaseToken())) return;
        client.consumeAsync(ConsumeParams.newBuilder().setPurchaseToken(p.getPurchaseToken()).build(), (r, token) ->
            ui.execute(() -> {
                consuming.remove(token);
                if (ok(r)) recheck(); // clears the reminder once nothing is left; otherwise tried again next time
            }));
    }

    private static List<String> ids(Purchase p) {
        List<String> out = new ArrayList<>();
        for (Purchase.Product x : p.getProductsList()) out.add(x.getProductId());
        return out;
    }

    /** True the first time a payment is seen. Only a fingerprint of it is kept. */
    private boolean remember(String token) {
        Set<String> done = new HashSet<>(prefs.getStringSet(DONE, Collections.emptySet()));
        if (!done.add(fingerprint(token))) return false;
        prefs.edit().putStringSet(DONE, done).putBoolean(BADGE, true).commit(); // must be on disk before consuming
        return true;
    }

    private static String fingerprint(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().withoutPadding().encodeToString(hash);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e); // every Android phone has SHA-256
        }
    }

    // ---- Checking ----

    private static PublicKey key(String text) {
        if (text.isEmpty()) return null;
        try {
            return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(text)));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return null;
        }
    }

    /** Was this really signed by Google Play for this app? */
    private boolean genuine(Purchase p) {
        try {
            Signature s = Signature.getInstance("SHA1withRSA"); // the kind Google Play uses
            s.initVerify(key);
            s.update(p.getOriginalJson().getBytes(StandardCharsets.UTF_8));
            return s.verify(Base64.getDecoder().decode(p.getSignature()))
                && BuildConfig.APPLICATION_ID.equals(p.getPackageName());
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    // ---- Small things ----

    private static boolean ok(BillingResult r) { return r.getResponseCode() == BillingResponseCode.OK; }

    private void set(State s) {
        state = s;
        changed();
    }

    private void changed() { if (listener != null) listener.onChanged(); }

    private void tell(Event e) { if (listener != null) listener.onEvent(e); }
}

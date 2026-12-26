package com.sqube.ludo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.SharedPreferences;

import com.android.billingclient.api.*;
import com.android.billingclient.api.BillingClient.BillingResponseCode;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Payment handling against a pretend Google Play that keeps payments until they are consumed. */
public class SupportTest {
    private static final int PURCHASED = 0, PENDING = 4; // as Google Play writes them

    private final Map<String, Object> disk = new HashMap<>();
    private final List<Support.Event> events = new ArrayList<>();
    private final Play play = new Play();
    private KeyPair keys;
    private Support support;

    @Before public void start() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        keys = g.generateKeyPair();
        support = launch(Base64.getEncoder().encodeToString(keys.getPublic().getEncoded()));
    }

    /** The app starting, with whatever is on disk. */
    private Support launch(String key) {
        Support s = new Support(prefs(disk), key, Runnable::run, new Support.Listener() {
            @Override public void onChanged() {}
            @Override public void onEvent(Support.Event e) { events.add(e); }
        });
        s.use(play);
        return s;
    }

    private Support restart() { return launch(Base64.getEncoder().encodeToString(keys.getPublic().getEncoded())); }

    private Purchase pay(String token, String id, int state) throws Exception { return pay(token, id, state, keys.getPrivate(), BuildConfig.APPLICATION_ID); }

    private Purchase pay(String token, String id, int state, PrivateKey by, String app) throws Exception {
        String json = new JSONObject().put("packageName", app).put("purchaseToken", token).put("purchaseState", state)
            .put("productId", id).put("productIds", new JSONArray().put(id)).put("quantity", 1).put("acknowledged", false).toString();
        Signature s = Signature.getInstance("SHA1withRSA");
        s.initSign(by);
        s.update(json.getBytes(StandardCharsets.UTF_8));
        Purchase p = new Purchase(json, Base64.getEncoder().encodeToString(s.sign()));
        play.owned.put(token, p);
        return p;
    }

    private void deliver(int code, Purchase... p) { support.onPurchasesUpdated(result(code), p.length == 0 ? null : List.of(p)); }

    private boolean badge() { return Boolean.TRUE.equals(disk.get("supporter")); }

    @Test public void successGivesTheBadgeAndConsumes() throws Exception {
        deliver(BillingResponseCode.OK, pay("t1", "support_small", PURCHASED));
        assertEquals(List.of(Support.Event.THANKS), events);
        assertTrue(badge());
        assertTrue(play.owned.isEmpty());
        assertEquals(false, disk.get("support_open"));
    }

    @Test public void theSameAmountCanBePaidAgain() throws Exception {
        deliver(BillingResponseCode.OK, pay("t1", "support_small", PURCHASED));
        deliver(BillingResponseCode.OK, pay("t2", "support_small", PURCHASED));
        assertEquals(List.of(Support.Event.THANKS, Support.Event.THANKS), events);
        assertEquals(2, play.consumed);
    }

    @Test public void aRepeatedCallbackCountsOnce() throws Exception {
        play.answer = BillingResponseCode.NETWORK_ERROR; // it stays unconsumed, so Google keeps reporting it
        Purchase p = pay("t1", "support_max", PURCHASED);
        deliver(BillingResponseCode.OK, p);
        deliver(BillingResponseCode.OK, p);
        support.recheck();
        assertEquals(List.of(Support.Event.THANKS), events);
    }

    @Test public void cancelledChangesNothing() {
        deliver(BillingResponseCode.USER_CANCELED);
        assertEquals(List.of(Support.Event.CANCELLED), events);
        assertFalse(badge());
    }

    @Test public void failuresAreReported() {
        for (int code : new int[] {BillingResponseCode.ERROR, BillingResponseCode.NETWORK_ERROR,
            BillingResponseCode.SERVICE_UNAVAILABLE, BillingResponseCode.ITEM_UNAVAILABLE}) deliver(code);
        assertEquals(4, events.size());
        for (Support.Event e : events) assertEquals(Support.Event.FAILED, e);
        assertFalse(badge());
    }

    @Test public void pendingWaitsAndIsFinishedLater() throws Exception {
        disk.put("support_open", true);
        deliver(BillingResponseCode.OK, pay("t1", "support_large", PENDING));
        assertEquals(List.of(Support.Event.PENDING), events);
        assertFalse(badge());
        assertEquals(0, play.consumed);
        support = restart(); // still waiting: nothing given, and it keeps looking
        support.recheck();
        assertEquals(true, disk.get("support_open"));
        assertFalse(badge());
        pay("t1", "support_large", PURCHASED); // the bank said yes
        support.recheck();
        assertTrue(badge());
        assertTrue(play.owned.isEmpty());
        assertEquals(false, disk.get("support_open"));
    }

    @Test public void pendingThatIsDeclinedGivesNothing() throws Exception {
        disk.put("support_open", true);
        deliver(BillingResponseCode.OK, pay("t1", "support_large", PENDING));
        play.owned.clear();
        support = restart();
        support.recheck();
        assertFalse(badge());
        assertEquals(false, disk.get("support_open"));
    }

    @Test public void appClosedDuringPaymentIsFinishedAtNextStart() throws Exception {
        disk.put("support_open", true);
        pay("t1", "support_medium", PURCHASED); // no callback ever arrived
        support = restart();
        support.recheck();
        assertEquals(List.of(Support.Event.THANKS), events);
        assertTrue(play.owned.isEmpty());
    }

    @Test public void consumeIsRetriedAfterANetworkFailureWithoutASecondThanks() throws Exception {
        disk.put("support_open", true);
        play.answer = BillingResponseCode.NETWORK_ERROR;
        deliver(BillingResponseCode.OK, pay("t1", "support_small", PURCHASED));
        assertEquals(1, play.owned.size());
        assertEquals(true, disk.get("support_open"));
        play.answer = BillingResponseCode.OK;
        support = restart();
        support.recheck();
        assertTrue(play.owned.isEmpty());
        assertEquals(1, events.size());
    }

    @Test public void alreadyOwnedFinishesTheOldPayment() throws Exception {
        pay("t1", "support_small", PURCHASED);
        deliver(BillingResponseCode.ITEM_ALREADY_OWNED);
        assertTrue(play.owned.isEmpty());
        assertTrue(badge());
    }

    @Test public void fakePaymentsAreRefused() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        deliver(BillingResponseCode.OK, pay("t1", "support_small", PURCHASED, g.generateKeyPair().getPrivate(), BuildConfig.APPLICATION_ID));
        deliver(BillingResponseCode.OK, pay("t2", "support_small", PURCHASED, keys.getPrivate(), "some.other.app"));
        assertEquals(List.of(Support.Event.FAILED, Support.Event.FAILED), events);
        assertFalse(badge());
        assertEquals(0, play.consumed);
    }

    @Test public void otherProductsAreLeftAlone() throws Exception {
        deliver(BillingResponseCode.OK, pay("t1", "something_else", PURCHASED));
        assertTrue(events.isEmpty());
        assertEquals(1, play.owned.size());
    }

    @Test public void refundedBeforeItWasFinishedGivesNothing() {
        disk.put("support_open", true);
        support = restart(); // Google Play no longer lists it
        support.recheck();
        assertFalse(badge());
        assertEquals(false, disk.get("support_open"));
    }

    @Test public void unavailableWhenPlayIsMissingOrNothingIsOnSale() {
        play.connect = BillingResponseCode.BILLING_UNAVAILABLE;
        support.open();
        assertEquals(Support.State.UNAVAILABLE, support.state);
        play.connect = BillingResponseCode.OK; // connected, but no products exist yet
        support.open();
        assertEquals(Support.State.UNAVAILABLE, support.state);
    }

    @Test public void nothingIsOfferedWithoutACheckingKey() {
        for (String key : new String[] {"", "not a key"}) {
            Support s = launch(key);
            s.open();
            assertEquals(Support.State.UNAVAILABLE, s.state);
        }
        assertEquals(0, play.connections);
    }

    @Test public void nothingIsReportedAfterClosing() throws Exception {
        support.close();
        deliver(BillingResponseCode.OK, pay("t1", "support_small", PURCHASED));
        assertTrue(events.isEmpty());
        assertTrue(badge()); // but the payment isn't lost
    }

    // ---- Pretend phone and shop ----

    private static BillingResult result(int code) { return BillingResult.newBuilder().setResponseCode(code).build(); }

    @SuppressWarnings("unchecked")
    private static SharedPreferences prefs(Map<String, Object> disk) {
        ClassLoader l = SupportTest.class.getClassLoader();
        SharedPreferences.Editor[] e = new SharedPreferences.Editor[1];
        e[0] = (SharedPreferences.Editor) Proxy.newProxyInstance(l, new Class<?>[] {SharedPreferences.Editor.class}, (p, m, a) -> {
            if (m.getName().startsWith("put")) disk.put((String) a[0], a[1]);
            return m.getReturnType() == boolean.class ? true : m.getReturnType() == void.class ? null : e[0];
        });
        return (SharedPreferences) Proxy.newProxyInstance(l, new Class<?>[] {SharedPreferences.class}, (p, m, a) ->
            m.getName().equals("edit") ? e[0] : disk.getOrDefault((String) a[0], a[1]));
    }

    private static final class Play extends BillingClient {
        final Map<String, Purchase> owned = new LinkedHashMap<>();
        int answer = BillingResponseCode.OK, connect = BillingResponseCode.OK, consumed, connections;

        @Override public void startConnection(BillingClientStateListener l) {
            connections++;
            l.onBillingSetupFinished(result(connect));
        }
        @Override public void queryPurchasesAsync(QueryPurchasesParams p, PurchasesResponseListener l) {
            l.onQueryPurchasesResponse(result(BillingResponseCode.OK), new ArrayList<>(owned.values()));
        }
        @Override public void queryProductDetailsAsync(QueryProductDetailsParams p, ProductDetailsResponseListener l) {
            l.onProductDetailsResponse(result(BillingResponseCode.OK), QueryProductDetailsResult.create(List.of(), List.of()));
        }
        @Override public void consumeAsync(ConsumeParams p, ConsumeResponseListener l) {
            if (answer == BillingResponseCode.OK) {
                owned.remove(p.getPurchaseToken());
                consumed++;
            }
            l.onConsumeResponse(result(answer), p.getPurchaseToken());
        }
        @Override public boolean isReady() { return false; }
        @Override public int getConnectionState() { return ConnectionState.DISCONNECTED; }
        @Override public void endConnection() {}
        @Override public BillingResult isFeatureSupported(String f) { return result(BillingResponseCode.OK); }
        @Override public BillingResult launchBillingFlow(Activity a, BillingFlowParams p) { return result(BillingResponseCode.OK); }
        @Override public void acknowledgePurchase(AcknowledgePurchaseParams p, AcknowledgePurchaseResponseListener l) {}
        @Override public BillingResult showInAppMessages(Activity a, InAppMessageParams p, InAppMessageResponseListener l) { return result(BillingResponseCode.OK); }
        @Override public void getBillingConfigAsync(GetBillingConfigParams p, BillingConfigResponseListener l) {}
        @Override public void isBillingProgramAvailableAsync(int i, BillingProgramAvailabilityListener l) {}
        @Override public void createBillingProgramReportingDetailsAsync(BillingProgramReportingDetailsParams p, BillingProgramReportingDetailsListener l) {}
        @Override public void showBillingProgramInformationDialog(Activity a, BillingProgramInformationDialogParams p, BillingProgramInformationDialogListener l) {}
        @Override public void launchExternalLink(Activity a, LaunchExternalLinkParams p, LaunchExternalLinkResponseListener l) {}
        @Override public Set<SubscriptionManagementActionFlowParams.SubscriptionManagementAction> getSupportedSubscriptionManagementActions() { return Set.of(); }
        @Override public void launchSubscriptionManagementActionFlow(Activity a, SubscriptionManagementActionFlowParams p, SubscriptionManagementActionFlowResponseListener l) {}
        @Override public void isAlternativeBillingOnlyAvailableAsync(AlternativeBillingOnlyAvailabilityListener l) {}
        @Override public void createAlternativeBillingOnlyReportingDetailsAsync(AlternativeBillingOnlyReportingDetailsListener l) {}
        @Override public BillingResult showAlternativeBillingOnlyInformationDialog(Activity a, AlternativeBillingOnlyInformationDialogListener l) { return result(BillingResponseCode.OK); }
        @Override public void isExternalOfferAvailableAsync(ExternalOfferAvailabilityListener l) {}
        @Override public void createExternalOfferReportingDetailsAsync(ExternalOfferReportingDetailsListener l) {}
        @Override public BillingResult showExternalOfferInformationDialog(Activity a, ExternalOfferInformationDialogListener l) { return result(BillingResponseCode.OK); }
        @Override public void getBillingChoiceInfoAsync(GetBillingChoiceInfoParams p, BillingChoiceInfoResponseListener l) {}
    }
}

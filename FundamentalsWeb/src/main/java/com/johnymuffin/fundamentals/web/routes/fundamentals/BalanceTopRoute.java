package com.johnymuffin.fundamentals.web.routes.fundamentals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.johnymuffin.beta.fundamentals.Fundamentals;
import com.johnymuffin.beta.webapi.routes.NormalRoute;
import com.johnymuffin.fundamentals.web.Paging;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * GET /api/v1/fundamentals/balancetop?page=1&amp;limit=10: the richest players, as /balancetop shows in game.
 * Public: no sign-in, and any website may read it.
 * <p>
 * Balances are whole numbers and include the banks a player owns. Players with almost no money aren't listed.
 */
public class BalanceTopRoute extends NormalRoute {
    // Anyone can call this, so the list is rebuilt on the main thread at most this often
    private static final long SNAPSHOT_SECONDS = 60L;

    private final Fundamentals fundamentals;
    private final Object refreshLock = new Object();
    private volatile Snapshot snapshot;

    public BalanceTopRoute(Fundamentals fundamentals) {
        this.fundamentals = fundamentals;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Snapshot current = currentSnapshot();
        Paging paging = Paging.of(request.getParameter("page"), request.getParameter("limit"), current.entries.size());

        JsonArray entries = new JsonArray();
        for (int index = paging.from(); index < paging.to(); index++) {
            Entry entry = current.entries.get(index);
            JsonObject json = new JsonObject();
            json.addProperty("rank", index + 1);
            json.addProperty("uuid", entry.uuid.toString());
            json.addProperty("username", entry.username);
            json.addProperty("balance", entry.balance);
            entries.add(json);
        }

        JsonObject body = new JsonObject();
        body.addProperty("page", paging.page());
        body.addProperty("limit", paging.limit());
        body.addProperty("total", paging.total());
        body.addProperty("economy_size", current.economySize);
        body.addProperty("updated_at", current.createdAt);
        body.add("entries", entries);

        response.setHeader("Access-Control-Allow-Origin", "*");
        response.setHeader("Cache-Control", "public, max-age=" + SNAPSHOT_SECONDS);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().println(body.toString());
    }

    private Snapshot currentSnapshot() {
        Snapshot current = snapshot;
        if (current != null && !current.isStale()) {
            return current;
        }
        // One request rebuilds it; the rest wait here and then find it fresh
        synchronized (refreshLock) {
            current = snapshot;
            if (current == null || current.isStale()) {
                current = callOnMainThread(this::takeSnapshot);
                snapshot = current;
            }
            return current;
        }
    }

    /**
     * Must run on the main thread.
     */
    private Snapshot takeSnapshot() {
        List<Entry> entries = new ArrayList<>();
        for (Map.Entry<UUID, Integer> balance : fundamentals.getEconomyCache().getSortedBalances()) {
            String username = fundamentals.getPlayerCache().getUsernameFromUUID(balance.getKey());
            entries.add(new Entry(balance.getKey(), username, balance.getValue()));
        }
        return new Snapshot(entries, fundamentals.getEconomySize(), System.currentTimeMillis() / 1000L);
    }

    private record Entry(UUID uuid, String username, int balance) {
    }

    private record Snapshot(List<Entry> entries, double economySize, long createdAt) {
        boolean isStale() {
            return System.currentTimeMillis() / 1000L - createdAt >= SNAPSHOT_SECONDS;
        }
    }
}

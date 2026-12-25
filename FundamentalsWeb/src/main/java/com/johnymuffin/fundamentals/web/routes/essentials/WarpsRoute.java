package com.johnymuffin.fundamentals.web.routes.essentials;

import com.earth2me.essentials.IEssentials;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.johnymuffin.beta.webapi.routes.NormalRoute;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bukkit.Location;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * GET /api/v1/essentials/warps: every Essentials warp and where it is. Public: no sign-in, and any website may read it.
 * <p>
 * Answers 403 when Essentials has per-warp permissions turned on, because then not every player may see every warp
 * and this route can't tell who is asking.
 */
public class WarpsRoute extends NormalRoute {
    // Anyone can call this, so the list is read on the main thread at most this often
    private static final long SNAPSHOT_SECONDS = 60L;

    private final IEssentials essentials;
    private final Object refreshLock = new Object();
    private volatile Snapshot snapshot;

    public WarpsRoute(IEssentials essentials) {
        this.essentials = essentials;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Snapshot current = currentSnapshot();
        if (current.restricted) {
            writeJsonError(response, HttpServletResponse.SC_FORBIDDEN, "Warps are not public on this server");
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("updated_at", current.createdAt);
        body.add("warps", current.warps);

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
        long now = System.currentTimeMillis() / 1000L;
        if (essentials.getSettings().getPerWarpPermission()) {
            return new Snapshot(true, new JsonArray(), now);
        }

        List<String> names = new ArrayList<>(essentials.getWarps().getWarpNames());
        names.sort(String.CASE_INSENSITIVE_ORDER);

        JsonArray warps = new JsonArray();
        for (String name : names) {
            JsonObject warp = new JsonObject();
            warp.addProperty("name", name);
            Location location = locationOf(name);
            warp.addProperty("world_loaded", location != null);
            if (location != null) {
                warp.addProperty("world", location.getWorld().getName());
                warp.addProperty("x", location.getBlockX());
                warp.addProperty("y", location.getBlockY());
                warp.addProperty("z", location.getBlockZ());
            }
            warps.add(warp);
        }
        return new Snapshot(false, warps, now);
    }

    /**
     * @return Where the warp is, or null if Essentials can't place it (its world isn't loaded, or its file is broken).
     */
    private Location locationOf(String name) {
        try {
            Location location = essentials.getWarps().getWarp(name);
            return location == null || location.getWorld() == null ? null : location;
        } catch (Exception exception) {
            return null;
        }
    }

    // The JsonArray is never changed after the snapshot is built, so sharing it between requests is safe
    private record Snapshot(boolean restricted, JsonArray warps, long createdAt) {
        boolean isStale() {
            return System.currentTimeMillis() / 1000L - createdAt >= SNAPSHOT_SECONDS;
        }
    }
}

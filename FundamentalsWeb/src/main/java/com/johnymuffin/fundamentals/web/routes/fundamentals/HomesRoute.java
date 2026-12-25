package com.johnymuffin.fundamentals.web.routes.fundamentals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.johnymuffin.beta.fundamentals.Fundamentals;
import com.johnymuffin.beta.fundamentals.player.FundamentalsPlayer;
import com.johnymuffin.beta.webapi.routes.SessionRoute;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bukkit.Location;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * GET /api/v1/fundamentals/homes: the signed-in player's own homes.
 */
public class HomesRoute extends SessionRoute {
    private final Fundamentals fundamentals;

    public HomesRoute(Fundamentals fundamentals) {
        this.fundamentals = fundamentals;
    }

    @Override
    protected String allowedMethods() {
        return "GET, OPTIONS";
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        // Only ever the session's own player: there is no parameter to ask for someone else's homes
        UUID uuid = session(request).uuid();

        JsonArray homes = callOnMainThread(() -> readHomes(uuid));
        if (homes == null) {
            writeJsonError(response, HttpServletResponse.SC_NOT_FOUND, "No player data");
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("uuid", uuid.toString());
        body.add("homes", homes);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().println(body.toString());
    }

    /**
     * @return The homes, or null for a player who has never joined. Must run on the main thread.
     */
    private JsonArray readHomes(UUID uuid) {
        // getPlayer creates data for anyone it is asked about, so check first
        if (!fundamentals.getPlayerMap().isPlayerKnown(uuid)) {
            return null;
        }
        FundamentalsPlayer player = fundamentals.getPlayerMap().getPlayer(uuid);
        List<String> names = new ArrayList<>(player.getPlayerHomes());
        Collections.sort(names);

        JsonArray homes = new JsonArray();
        for (String name : names) {
            JsonObject home = new JsonObject();
            home.addProperty("name", name);
            // Fundamentals can't give a location for a home in a world that isn't loaded (or with a name it no
            // longer accepts), so those are listed without one
            Location location = player.isHomeInValidWorld(name) ? player.getPlayerHome(name) : null;
            home.addProperty("world_loaded", location != null);
            if (location != null) {
                home.addProperty("world", location.getWorld().getName());
                home.addProperty("x", location.getBlockX());
                home.addProperty("y", location.getBlockY());
                home.addProperty("z", location.getBlockZ());
            }
            homes.add(home);
        }
        return homes;
    }
}

package com.johnymuffin.fundamentals.web.routes.fundamentals;

import com.google.gson.JsonObject;
import com.johnymuffin.beta.fundamentals.Fundamentals;
import com.johnymuffin.beta.fundamentals.api.EconomyAPI;
import com.johnymuffin.beta.fundamentals.player.FundamentalsPlayer;
import com.johnymuffin.beta.webapi.routes.SessionRoute;
import com.johnymuffin.beta.webapi.session.PlayerSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.UUID;

/**
 * GET /api/v1/fundamentals/account: a summary of the signed-in player's own Fundamentals data.
 */
public class AccountRoute extends SessionRoute {
    private final Fundamentals fundamentals;

    public AccountRoute(Fundamentals fundamentals) {
        this.fundamentals = fundamentals;
    }

    @Override
    protected String allowedMethods() {
        return "GET, OPTIONS";
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        PlayerSession session = session(request);

        JsonObject body = callOnMainThread(() -> readAccount(session));
        if (body == null) {
            writeJsonError(response, HttpServletResponse.SC_NOT_FOUND, "No player data");
            return;
        }
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().println(body.toString());
    }

    /**
     * @return The summary, or null for a player who has never joined. Must run on the main thread.
     */
    private JsonObject readAccount(PlayerSession session) {
        UUID uuid = session.uuid();
        if (!fundamentals.getPlayerMap().isPlayerKnown(uuid)) {
            return null;
        }
        FundamentalsPlayer player = fundamentals.getPlayerMap().getPlayer(uuid);

        JsonObject body = new JsonObject();
        body.addProperty("uuid", uuid.toString());
        // The name the server last saw, falling back to the one from sign-in
        String username = fundamentals.getPlayerCache().getUsernameFromUUID(uuid);
        body.addProperty("username", username != null ? username : session.username());
        body.addProperty("nickname", player.getNickname());

        // A null world lets Fundamentals pick the balance the same way /balance does
        EconomyAPI.BalanceWrapper balance = fundamentals.getEconomyAPI().getBalance(uuid, null);
        if (balance.getEconomyResult() == EconomyAPI.EconomyResult.successful) {
            body.addProperty("balance", balance.getBalance());
        } else {
            body.add("balance", null);
        }

        boolean online = player.isPlayerOnline();
        body.addProperty("online", online);
        body.addProperty("last_seen", lastSeen(player));
        body.addProperty("home_count", player.getPlayerHomes().size());
        return body;
    }

    /**
     * @return Unix seconds, or null when the data file has no usable value.
     */
    private static Long lastSeen(FundamentalsPlayer player) {
        try {
            return player.getLastSeen();
        } catch (RuntimeException exception) {
            return null;
        }
    }
}

package com.johnymuffin.fundamentals.web.routes.fundamentals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.johnymuffin.beta.fundamentals.Fundamentals;
import com.johnymuffin.beta.fundamentals.banks.FundamentalsBank;
import com.johnymuffin.beta.fundamentals.settings.BankManager;
import com.johnymuffin.beta.webapi.routes.SessionRoute;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * GET /api/v1/fundamentals/banks: the bank accounts the signed-in player owns or is a member of.
 */
public class BanksRoute extends SessionRoute {
    private final Fundamentals fundamentals;

    public BanksRoute(Fundamentals fundamentals) {
        this.fundamentals = fundamentals;
    }

    @Override
    protected String allowedMethods() {
        return "GET, OPTIONS";
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        UUID uuid = session(request).uuid();

        JsonArray banks = callOnMainThread(() -> readBanks(uuid));

        JsonObject body = new JsonObject();
        body.addProperty("uuid", uuid.toString());
        body.add("banks", banks);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().println(body.toString());
    }

    /**
     * Must run on the main thread.
     */
    private JsonArray readBanks(UUID uuid) {
        // Sorted by name so the order is stable between requests
        Map<String, BankManager.AccessType> accessible = new TreeMap<>(fundamentals.getBankManager().getAccessibleBanks(uuid));

        JsonArray banks = new JsonArray();
        for (Map.Entry<String, BankManager.AccessType> entry : accessible.entrySet()) {
            FundamentalsBank bank = fundamentals.getBanks().get(entry.getKey().toLowerCase());
            if (bank == null) {
                continue;
            }
            JsonObject json = new JsonObject();
            json.addProperty("name", bank.getBankName());
            json.addProperty("access", entry.getValue().name());
            json.addProperty("balance", bank.getBalance());
            banks.add(json);
        }
        return banks;
    }
}

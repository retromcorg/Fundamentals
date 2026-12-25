package com.johnymuffin.fundamentals.web;

import com.johnymuffin.beta.fundamentals.Fundamentals;
import com.johnymuffin.beta.webapi.JWebAPI;
import com.johnymuffin.fundamentals.web.routes.fundamentals.AccountRoute;
import com.johnymuffin.fundamentals.web.routes.fundamentals.BalanceTopRoute;
import com.johnymuffin.fundamentals.web.routes.fundamentals.BanksRoute;
import com.johnymuffin.fundamentals.web.routes.fundamentals.HomesRoute;
import com.johnymuffin.fundamentals.web.routes.essentials.EssentialsRoutes;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/**
 * Serves player data over HTTP through JWebAPI. Routes for each data source live in their own package under
 * routes, and are registered below under /api/v1/&lt;source&gt;/.
 * <p>
 * JWebAPI removes the routes by itself when this plugin disables.
 */
public class FundamentalsWeb extends JavaPlugin {
    private static final String FUNDAMENTALS_PATH = "/api/v1/fundamentals/";

    @Override
    public void onEnable() {
        JWebAPI webAPI = (JWebAPI) Bukkit.getPluginManager().getPlugin("JWebAPI");
        if (webAPI == null || !webAPI.isRunning()) {
            log(Level.WARNING, "JWebAPI's webserver is not running, so no routes were registered.");
            return;
        }

        Fundamentals fundamentals = (Fundamentals) Bukkit.getPluginManager().getPlugin("Fundamentals");
        // For the signed-in player. These answer 503 while JWebAPI's sign-in is disabled.
        webAPI.registerRoute(this, new HomesRoute(fundamentals), FUNDAMENTALS_PATH + "homes");
        webAPI.registerRoute(this, new AccountRoute(fundamentals), FUNDAMENTALS_PATH + "account");
        webAPI.registerRoute(this, new BanksRoute(fundamentals), FUNDAMENTALS_PATH + "banks");
        // Public
        webAPI.registerRoute(this, new BalanceTopRoute(fundamentals), FUNDAMENTALS_PATH + "balancetop");
        log(Level.INFO, "Registered Fundamentals routes under " + FUNDAMENTALS_PATH);
        if (JWebAPI.getSessionProvider() == null) {
            log(Level.WARNING, "JWebAPI's sign-in is disabled, so only " + FUNDAMENTALS_PATH + "balancetop will answer.");
        }

        // Essentials is optional. EssentialsRoutes must not be touched without it, as it refers to Essentials classes.
        Plugin essentials = Bukkit.getPluginManager().getPlugin("Essentials");
        if (essentials != null && essentials.isEnabled()) {
            EssentialsRoutes.register(this, webAPI, essentials);
            log(Level.INFO, "Essentials found, registered its routes under " + EssentialsRoutes.PATH);
        }
    }

    @Override
    public void onDisable() {
    }

    private void log(Level level, String message) {
        Bukkit.getLogger().log(level, "[" + getDescription().getName() + "] " + message);
    }
}

package com.johnymuffin.fundamentals.web.routes.essentials;

import com.earth2me.essentials.IEssentials;
import com.johnymuffin.beta.webapi.JWebAPI;
import org.bukkit.plugin.Plugin;

/**
 * Registers the Essentials routes. Only touch this class once Essentials is known to be enabled: it and the routes
 * are the only classes that refer to Essentials, so the plugin still loads on servers without it.
 */
public final class EssentialsRoutes {
    public static final String PATH = "/api/v1/essentials/";

    private EssentialsRoutes() {
    }

    public static void register(Plugin owner, JWebAPI webAPI, Plugin essentials) {
        webAPI.registerRoute(owner, new WarpsRoute((IEssentials) essentials), PATH + "warps");
    }
}

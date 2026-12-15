package com.uxplima.minions.adapter.outbound.price;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import com.uxplima.minions.application.port.Prices;
import org.jspecify.annotations.Nullable;

public final class ShopPrices implements Prices {

    public static final String ID = "uxmshop";

    public static final String PLUGIN = "uxmShop";

    public static final String SERVICE = "com.uxplima.shop.api.PriceService";

    private static final String METHOD = "sellPriceOf";

    private final Server server;

    public ShopPrices(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean available() {
        return service() != null;
    }

    @Override
    public Optional<Double> unitPrice(String material) {
        Objects.requireNonNull(material, "material");
        Object provider = service();
        if (provider == null) {
            return Optional.empty();
        }
        try {
            Method method = provider.getClass().getMethod(METHOD, String.class);
            Object answer = method.invoke(provider, material.toUpperCase(Locale.ROOT));
            return toPrice(answer);
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            return Optional.empty();
        }
    }

    private @Nullable Object service() {
        Plugin shop = server.getPluginManager().getPlugin(PLUGIN);
        if (shop == null || !shop.isEnabled()) {
            return null;
        }
        Class<?> type;
        try {
            type = Class.forName(SERVICE, false, shop.getClass().getClassLoader());
        } catch (ClassNotFoundException | LinkageError notPublished) {
            return null;
        }
        RegisteredServiceProvider<?> registration = server.getServicesManager().getRegistration(type);
        return registration == null ? null : registration.getProvider();
    }

    private static Optional<Double> toPrice(@Nullable Object answer) {
        if (answer instanceof Optional<?> maybe) {
            return maybe.filter(Number.class::isInstance)
                    .map(Number.class::cast)
                    .map(Number::doubleValue)
                    .filter(price -> price > 0);
        }
        if (answer instanceof Number number && number.doubleValue() > 0) {
            return Optional.of(number.doubleValue());
        }
        return Optional.empty();
    }
}

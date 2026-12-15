package com.uxplima.minions.application.sell;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.minions.application.port.Prices;

public final class PriceChain implements Prices {

    public static final String ID = "chain";

    private final List<Prices> sources;

    public PriceChain(List<Prices> sources) {
        this.sources = List.copyOf(Objects.requireNonNull(sources, "sources"));
    }

    public static PriceChain none() {
        return new PriceChain(List.of());
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean available() {
        return sources.stream().anyMatch(Prices::available);
    }

    @Override
    public Optional<Double> unitPrice(String material) {
        Objects.requireNonNull(material, "material");
        for (Prices source : sources) {
            if (!source.available()) {
                continue;
            }
            Optional<Double> price = source.unitPrice(material);
            if (price.isPresent() && price.get() > 0) {
                return price;
            }
        }
        return Optional.empty();
    }

    public List<String> availableSources() {
        return sources.stream().filter(Prices::available).map(Prices::id).toList();
    }
}

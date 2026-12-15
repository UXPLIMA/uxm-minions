package com.uxplima.minions.application.port;

import java.util.Optional;

public interface Prices {

    String id();

    boolean available();

    Optional<Double> unitPrice(String material);
}

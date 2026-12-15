package com.uxplima.minions.application.port;

import java.util.function.Supplier;

public interface Transactions {

    <R> R inOne(Supplier<R> work);

    static Transactions direct() {
        return new Transactions() {
            @Override
            public <R> R inOne(Supplier<R> work) {
                return work.get();
            }
        };
    }
}

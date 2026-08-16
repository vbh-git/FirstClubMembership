package com.firstclub.membership.infra;

import java.util.function.Supplier;

public interface TransactionTemplate {

    <T> T execute(Supplier<T> work);

    default void execute(Runnable work) {
        execute(() -> {
            work.run();
            return null;
        });
    }
}

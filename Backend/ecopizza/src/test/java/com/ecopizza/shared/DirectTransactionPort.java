package com.ecopizza.shared;

import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.function.Supplier;

public class DirectTransactionPort implements TransactionPort {

    @Override
    public <T> T executeInTransaction(Supplier<T> action) {
        return action.get();
    }

    @Override
    public void executeInTransactionVoid(Runnable action) {
        action.run();
    }

    @Override
    public <T> T executeReadOnly(Supplier<T> action) {
        return action.get();
    }
}

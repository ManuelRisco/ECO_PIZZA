package com.ecopizza.shared.domain.port.out;

import java.util.function.Supplier;

public interface TransactionPort {

    <T> T executeInTransaction(Supplier<T> action);

    void executeInTransactionVoid(Runnable action);

    <T> T executeReadOnly(Supplier<T> action);
}

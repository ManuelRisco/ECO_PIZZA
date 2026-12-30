package com.ecopizza.shared.domain.port.out;

public interface AsyncTaskPort {

    void executeAsync(Runnable task);
}

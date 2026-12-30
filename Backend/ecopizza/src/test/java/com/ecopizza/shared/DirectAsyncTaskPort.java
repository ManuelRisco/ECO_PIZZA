package com.ecopizza.shared;

import com.ecopizza.shared.domain.port.out.AsyncTaskPort;

public class DirectAsyncTaskPort implements AsyncTaskPort {

    @Override
    public void executeAsync(Runnable task) {
        if (task != null) {
            task.run();
        }
    }
}

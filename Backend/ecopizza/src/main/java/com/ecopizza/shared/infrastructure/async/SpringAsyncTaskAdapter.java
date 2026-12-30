package com.ecopizza.shared.infrastructure.async;

import com.ecopizza.shared.domain.port.out.AsyncTaskPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executor;

@Component
public class SpringAsyncTaskAdapter implements AsyncTaskPort {

    private final Executor mailTaskExecutor;

    public SpringAsyncTaskAdapter(@Qualifier("mailTaskExecutor") @Autowired(required = false) Executor mailTaskExecutor) {
        this.mailTaskExecutor = mailTaskExecutor;
    }

    @Override
    public void executeAsync(Runnable task) {
        if (task == null) {
            return;
        }
        if (mailTaskExecutor != null) {
            mailTaskExecutor.execute(task);
        } else {
            task.run();
        }
    }
}

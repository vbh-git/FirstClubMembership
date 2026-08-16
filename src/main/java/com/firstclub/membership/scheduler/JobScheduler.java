package com.firstclub.membership.scheduler;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class JobScheduler {

    private final ScheduledExecutorService executor;

    public JobScheduler(long intervalSeconds, List<Runnable> jobs) {
        this.executor = Executors.newSingleThreadScheduledExecutor();
        int delay = 0;
        for (Runnable job : jobs) {
            this.executor.scheduleAtFixedRate(job, delay++, intervalSeconds, TimeUnit.SECONDS);
        }
    }

    public void stop() {
        executor.shutdownNow();
    }
}

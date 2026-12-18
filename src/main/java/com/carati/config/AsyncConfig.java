package com.carati.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * MULTITHREADING: the thread pools the app uses.
 *
 *  - mailExecutor  : sends emails in the background, so a shopper never waits for the SMTP server.
 *                    Used by @Async("mailExecutor") in service/EmailNotifier.
 *  - statsExecutor : runs the admin dashboard's database counts in parallel (service/DashboardService).
 *
 * The reservation expiry job (@Scheduled) runs on Spring's own scheduler thread.
 * Thread names start with "mail-" / "stats-", so you can see them in the console log.
 */
@Configuration
public class AsyncConfig {

    @Bean(name = "mailExecutor")
    public ThreadPoolTaskExecutor mailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("mail-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(10);
        executor.initialize();
        return executor;
    }

    @Bean(name = "statsExecutor")
    public ThreadPoolTaskExecutor statsExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(50);
        executor.setThreadNamePrefix("stats-");
        executor.initialize();
        return executor;
    }
}

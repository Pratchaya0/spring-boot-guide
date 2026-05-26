package com.enterprise.infrastructure.scheduler;

import com.enterprise.application.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCleanupScheduler {

    private final OrderService orderService;

    /**
     * Cancels PENDING orders that have not been confirmed within 24 hours.
     * Runs every hour at minute 0.
     */
    @Scheduled(cron = "0 0 * * * *")
    public void cancelStalePendingOrders() {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(24);
        log.info("[Scheduler] Cancelling stale PENDING orders created before {}", cutoff);
        orderService.cancelStalePendingOrders(cutoff);
    }
}

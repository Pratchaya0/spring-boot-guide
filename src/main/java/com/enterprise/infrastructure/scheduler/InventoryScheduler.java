package com.enterprise.infrastructure.scheduler;

import com.enterprise.domain.entity.Product;
import com.enterprise.domain.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryScheduler {

    private final ProductRepository productRepository;

    @Value("${app.scheduler.low-stock-threshold}")
    private int lowStockThreshold;

    /**
     * Runs every day at 08:00 server time.
     * In production: send an alert email / Slack notification / PagerDuty event.
     */
    @Scheduled(cron = "0 0 8 * * *")
    public void reportLowStockProducts() {
        List<Product> lowStock = productRepository.findLowStockProducts(lowStockThreshold);
        if (lowStock.isEmpty()) {
            log.info("[Scheduler] Inventory OK — no products below threshold {}", lowStockThreshold);
            return;
        }
        log.warn("[Scheduler] {} product(s) below low-stock threshold {}:", lowStock.size(), lowStockThreshold);
        lowStock.forEach(p ->
                log.warn("  -> id={} name='{}' stock={}", p.getId(), p.getName(), p.getStock()));
        // TODO: publish alert event or call notification service
    }
}

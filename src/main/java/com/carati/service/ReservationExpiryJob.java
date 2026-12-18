package com.carati.service;

import com.carati.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * MULTITHREADING: a background job, like the Node.js worker's reservation-expiry.job.ts.
 * @Scheduled runs it every minute (carati.expiry-check-ms) on Spring's scheduler thread, separately
 * from the threads that serve web pages. It releases reservations nobody confirmed within 30 minutes.
 */
@Component
public class ReservationExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryJob.class);

    private final OrderRepository orderRepository;
    private final OrderService orderService;

    public ReservationExpiryJob(OrderRepository orderRepository, OrderService orderService) {
        this.orderRepository = orderRepository;
        this.orderService = orderService;
    }

    @Scheduled(fixedDelayString = "${carati.expiry-check-ms}", initialDelay = 10_000)
    public void run() {
        releaseExpiredReservations();
    }

    /** Releases every overdue reservation and returns how many. (Tests call this directly.) */
    public int releaseExpiredReservations() {
        List<Long> due = orderRepository.findExpiredPendingIds(LocalDateTime.now());
        int expired = 0;
        for (Long id : due) {
            try {
                if (orderService.expireIfDue(id)) expired++;
            } catch (Exception e) {
                // One bad order must not stop the others.
                log.warn("Could not expire order {}: {}", id, e.getMessage());
            }
        }
        if (expired > 0) {
            log.info("Expiry job on thread {} released {} reservation(s)", Thread.currentThread().getName(), expired);
        }
        return expired;
    }
}

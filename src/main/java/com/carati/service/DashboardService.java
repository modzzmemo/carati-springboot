package com.carati.service;

import com.carati.model.OrderStatus;
import com.carati.model.PieceStatus;
import com.carati.repository.ContactMessageRepository;
import com.carati.repository.CustomerRepository;
import com.carati.repository.OrderRepository;
import com.carati.repository.PieceRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;

/**
 * MULTITHREADING: the admin dashboard needs seven numbers from the database. Instead of asking for
 * them one after another, each is asked for on its own thread from the "statsExecutor" pool with
 * CompletableFuture, and the page waits for all of them together (CompletableFuture.allOf).
 * Each query is read-only and independent, so running them in parallel is safe.
 */
@Service
public class DashboardService {

    public record Stats(long availablePieces, long reservedPieces, long soldPieces, long pendingOrders,
                        BigDecimal confirmedSales, long customers, long unreadMessages, long elapsedMillis) {
    }

    private final PieceRepository pieceRepository;
    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ContactMessageRepository messageRepository;
    private final TaskExecutor statsExecutor;

    public DashboardService(PieceRepository pieceRepository, OrderRepository orderRepository,
                            CustomerRepository customerRepository, ContactMessageRepository messageRepository,
                            @Qualifier("statsExecutor") TaskExecutor statsExecutor) {
        this.pieceRepository = pieceRepository;
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.messageRepository = messageRepository;
        this.statsExecutor = statsExecutor;
    }

    public Stats load() {
        long start = System.currentTimeMillis();
        CompletableFuture<Long> available = CompletableFuture.supplyAsync(
                () -> pieceRepository.countByStatusAndDeletedAtIsNull(PieceStatus.AVAILABLE), statsExecutor);
        CompletableFuture<Long> reserved = CompletableFuture.supplyAsync(
                () -> pieceRepository.countByStatusAndDeletedAtIsNull(PieceStatus.RESERVED), statsExecutor);
        CompletableFuture<Long> sold = CompletableFuture.supplyAsync(
                () -> pieceRepository.countByStatusAndDeletedAtIsNull(PieceStatus.SOLD), statsExecutor);
        CompletableFuture<Long> pending = CompletableFuture.supplyAsync(
                () -> orderRepository.countByStatus(OrderStatus.PENDING), statsExecutor);
        CompletableFuture<BigDecimal> sales = CompletableFuture.supplyAsync(
                orderRepository::totalConfirmedSales, statsExecutor);
        CompletableFuture<Long> customers = CompletableFuture.supplyAsync(
                customerRepository::count, statsExecutor);
        CompletableFuture<Long> unread = CompletableFuture.supplyAsync(
                messageRepository::countByHandledFalse, statsExecutor);

        // Wait until every query has finished.
        CompletableFuture.allOf(available, reserved, sold, pending, sales, customers, unread).join();

        return new Stats(available.join(), reserved.join(), sold.join(), pending.join(), sales.join(),
                customers.join(), unread.join(), System.currentTimeMillis() - start);
    }
}

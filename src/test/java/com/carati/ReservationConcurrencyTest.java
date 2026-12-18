package com.carati;

import com.carati.model.*;
import com.carati.repository.CategoryRepository;
import com.carati.repository.CustomerRepository;
import com.carati.repository.OrderRepository;
import com.carati.repository.PieceRepository;
import com.carati.service.OrderService;
import com.carati.service.ReservationExpiryJob;
import com.carati.service.ReservationService;
import com.carati.service.ShopException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests against the real Spring application and an in-memory H2 database.
 * The first test is the multithreading proof: ten shoppers press "Reserve" on the same
 * one-of-a-kind piece at the same moment, and exactly one of them gets it.
 */
@SpringBootTest
@ActiveProfiles("test")
class ReservationConcurrencyTest {

    @Autowired ReservationService reservationService;
    @Autowired OrderService orderService;
    @Autowired ReservationExpiryJob expiryJob;
    @Autowired PieceRepository pieceRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired CustomerRepository customerRepository;
    @Autowired JdbcTemplate jdbc;

    private static final AtomicInteger SERIAL = new AtomicInteger();

    private Piece newPiece() {
        Category rings = categoryRepository.findByNameIgnoreCase("Rings").orElseThrow();
        return pieceRepository.save(new Piece("TEST-" + SERIAL.incrementAndGet() + "-" + System.nanoTime(),
                "Test ring", rings, 18, new BigDecimal("3.200"), new BigDecimal("220.00"), BigDecimal.ZERO));
    }

    @Test
    void tenShoppersOnePieceExactlyOneWins() throws Exception {
        Long pieceId = newPiece().getId();
        int shoppers = 10;
        ExecutorService pool = Executors.newFixedThreadPool(shoppers);
        CountDownLatch startTogether = new CountDownLatch(1);
        AtomicInteger winners = new AtomicInteger();
        AtomicInteger refused = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < shoppers; i++) {
            String phone = "0100000001" + i;   // a different customer each time
            futures.add(pool.submit(() -> {
                startTogether.await();         // every thread waits here, then all go at once
                try {
                    reservationService.reserve(List.of(pieceId), "Shopper", phone, null);
                    winners.incrementAndGet();
                } catch (ShopException | OptimisticLockingFailureException e) {
                    refused.incrementAndGet();
                }
                return null;
            }));
        }
        startTogether.countDown();
        for (Future<?> f : futures) f.get(30, TimeUnit.SECONDS);
        pool.shutdown();

        assertEquals(1, winners.get(), "exactly one shopper reserves the piece");
        assertEquals(shoppers - 1, refused.get(), "everyone else gets a clear refusal");
        assertEquals(PieceStatus.RESERVED, pieceRepository.findById(pieceId).orElseThrow().getStatus());
        Long ordersWithPiece = jdbc.queryForObject(
                "select count(*) from order_items where piece_id = ?", Long.class, pieceId);
        assertEquals(1L, ordersWithPiece, "only one order holds the piece");
    }

    @Test
    void confirmSellsThePieceAndAddsToCustomerSpend() {
        Piece piece = newPiece();
        ShopOrder order = reservationService.reserve(List.of(piece.getId()), "Mona", "01012345678", "mona@example.com");
        assertEquals(new BigDecimal("16704.00"), order.getTotal());

        orderService.confirm(order.getId(), "owner@carati.local");

        assertEquals(PieceStatus.SOLD, pieceRepository.findById(piece.getId()).orElseThrow().getStatus());
        assertEquals(OrderStatus.CONFIRMED, orderRepository.findById(order.getId()).orElseThrow().getStatus());
        Customer customer = customerRepository.findByPhone("+201012345678").orElseThrow();
        assertTrue(customer.getTotalSpend().compareTo(new BigDecimal("16704.00")) >= 0);
        assertThrows(ShopException.class, () -> orderService.cancel(order.getId(), "owner@carati.local"),
                "a confirmed order cannot be cancelled");
    }

    @Test
    void expiryJobReleasesOverdueReservations() {
        Piece piece = newPiece();
        ShopOrder order = reservationService.reserve(List.of(piece.getId()), "Late", "01099999999", null);
        // Pretend 31 minutes have passed.
        jdbc.update("update orders set reserved_until = dateadd('MINUTE', -1, current_timestamp) where id = ?", order.getId());

        int released = expiryJob.releaseExpiredReservations();

        assertTrue(released >= 1);
        assertEquals(OrderStatus.EXPIRED, orderRepository.findById(order.getId()).orElseThrow().getStatus());
        assertEquals(PieceStatus.AVAILABLE, pieceRepository.findById(piece.getId()).orElseThrow().getStatus());
    }

    @Test
    void basketRulesAreEnforced() {
        assertThrows(ShopException.class, () -> reservationService.reserve(List.of(), "A", "01012345678", null));
        List<Long> six = new ArrayList<>();
        for (int i = 0; i < 6; i++) six.add(newPiece().getId());
        assertThrows(ShopException.class, () -> reservationService.reserve(six, "A", "01012345678", null));
    }
}

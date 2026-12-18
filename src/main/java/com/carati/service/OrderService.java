package com.carati.service;

import com.carati.model.*;
import com.carati.repository.OrderRepository;
import com.carati.repository.PieceRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * What happens to a reservation after it is made:
 *   confirm  (staff)          PENDING -> CONFIRMED, pieces SOLD, customer's total spend goes up
 *   cancel   (staff)          PENDING -> CANCELLED, pieces AVAILABLE again
 *   expire   (background job) PENDING -> EXPIRED,   pieces AVAILABLE again
 * Each one locks the order row first, so staff and the background job can never both change it.
 */
@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final PieceRepository pieceRepository;
    private final ApplicationEventPublisher events;
    private final ActivityService activity;

    public OrderService(OrderRepository orderRepository, PieceRepository pieceRepository,
                        ApplicationEventPublisher events, ActivityService activity) {
        this.orderRepository = orderRepository;
        this.pieceRepository = pieceRepository;
        this.events = events;
        this.activity = activity;
    }

    @Transactional(readOnly = true)
    public List<ShopOrder> list(OrderStatus status) {
        return status == null ? orderRepository.findAllByOrderByCreatedAtDesc()
                : orderRepository.findByStatusOrderByCreatedAtDesc(status);
    }

    @Transactional(readOnly = true)
    public Optional<ShopOrder> find(Long id) {
        return orderRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<ShopOrder> findByCode(String code) {
        return code == null ? Optional.empty() : orderRepository.findByLookupCode(code.trim().toUpperCase());
    }

    @Transactional
    public ShopOrder confirm(Long orderId, String staffEmail) {
        ShopOrder order = lockPending(orderId);
        if (order.getReservedUntil().isBefore(LocalDateTime.now())) {
            throw new ShopException("This reservation's time is over; it will be released as expired");
        }
        for (Piece piece : lockPieces(order)) {
            piece.setStatus(PieceStatus.SOLD);
        }
        if (order.getCustomer() != null) {
            Customer customer = order.getCustomer();
            customer.setTotalSpend(customer.getTotalSpend().add(order.getTotal()));
        }
        close(order, OrderStatus.CONFIRMED, staffEmail);
        events.publishEvent(OrderEvent.of(OrderEvent.Type.CONFIRMED, order));
        return order;
    }

    @Transactional
    public ShopOrder cancel(Long orderId, String staffEmail) {
        ShopOrder order = lockPending(orderId);
        release(order);
        close(order, OrderStatus.CANCELLED, staffEmail);
        events.publishEvent(OrderEvent.of(OrderEvent.Type.CANCELLED, order));
        return order;
    }

    /**
     * Called by ReservationExpiryJob for each overdue reservation, each in its own transaction.
     * It checks again under the lock, because staff may have confirmed it a moment ago.
     */
    @Transactional
    public boolean expireIfDue(Long orderId) {
        Optional<ShopOrder> found = orderRepository.findForUpdate(orderId);
        if (found.isEmpty()) return false;
        ShopOrder order = found.get();
        if (!order.isPending() || !order.getReservedUntil().isBefore(LocalDateTime.now())) {
            return false;
        }
        release(order);
        close(order, OrderStatus.EXPIRED, null);
        activity.record(ActivityLog.Role.SYSTEM, null, "Expiry job", "ORDER_EXPIRED",
                "Reservation " + order.getLookupCode() + " expired; its pieces are available again");
        events.publishEvent(OrderEvent.of(OrderEvent.Type.EXPIRED, order));
        return true;
    }

    private ShopOrder lockPending(Long orderId) {
        ShopOrder order = orderRepository.findForUpdate(orderId)
                .orElseThrow(() -> new ShopException("Order not found"));
        if (!order.isPending()) {
            throw new ShopException("This order is already " + order.getStatus().name().toLowerCase());
        }
        return order;
    }

    private List<Piece> lockPieces(ShopOrder order) {
        List<Long> ids = order.getItems().stream().map(i -> i.getPiece().getId()).toList();
        return pieceRepository.findAllForUpdate(ids);
    }

    private void release(ShopOrder order) {
        for (Piece piece : lockPieces(order)) {
            if (piece.getStatus() == PieceStatus.RESERVED) {
                piece.setStatus(PieceStatus.AVAILABLE);
            }
        }
    }

    private void close(ShopOrder order, OrderStatus status, String staffEmail) {
        order.setStatus(status);
        order.setClosedAt(LocalDateTime.now());
        order.setClosedBy(staffEmail);
    }
}

package com.carati.service;

import com.carati.model.OrderItem;
import com.carati.model.ShopOrder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * "Something happened to an order", published by the services and picked up by EmailNotifier.
 * It is a plain record (not the JPA entity) because it is read on another thread, after the
 * database transaction has finished.
 */
public record OrderEvent(Type type, String lookupCode, String name, String email,
                         BigDecimal total, List<String> lines, LocalDateTime reservedUntil) {

    public enum Type { PLACED, CONFIRMED, CANCELLED, EXPIRED }

    public static OrderEvent of(Type type, ShopOrder order) {
        List<String> lines = order.getItems().stream()
                .map(OrderEvent::describe)
                .toList();
        return new OrderEvent(type, order.getLookupCode(), order.getContactName(), order.getContactEmail(),
                order.getTotal(), lines, order.getReservedUntil());
    }

    private static String describe(OrderItem item) {
        return item.getTitleAtPurchase() + " (" + item.getKaratAtPurchase() + "K) - EGP " + item.getPriceAtPurchase();
    }
}

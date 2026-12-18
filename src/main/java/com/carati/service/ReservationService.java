package com.carati.service;

import com.carati.model.*;
import com.carati.repository.CustomerRepository;
import com.carati.repository.OrderRepository;
import com.carati.repository.PieceRepository;
import com.carati.validation.PhoneNumbers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Checkout: turns a basket into a reservation that holds the pieces for 30 minutes.
 *
 * The hard part (as in the Node.js version) is two shoppers reserving the same one-of-a-kind piece
 * at the same moment. Everything below runs in ONE database transaction (@Transactional):
 *   1. lock the pieces' rows (SELECT ... FOR UPDATE, in id order),
 *   2. check each piece is still available,
 *   3. freeze the prices and mark the pieces RESERVED,
 *   4. save the order.
 * The second shopper's step 1 waits for the first shopper's transaction to finish, then sees
 * the piece is RESERVED and gets a clear message. Nothing half-made is ever saved.
 * ReservationConcurrencyTest proves it: 10 threads, one piece, exactly one winner.
 */
@Service
public class ReservationService {

    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PieceRepository pieceRepository;
    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final PricingService pricingService;
    private final ApplicationEventPublisher events;
    private final ActivityService activity;
    private final int basketLimit;
    private final int reservationMinutes;

    public ReservationService(PieceRepository pieceRepository, OrderRepository orderRepository,
                              CustomerRepository customerRepository, PricingService pricingService,
                              ApplicationEventPublisher events, ActivityService activity,
                              @Value("${carati.basket-limit}") int basketLimit,
                              @Value("${carati.reservation-minutes}") int reservationMinutes) {
        this.pieceRepository = pieceRepository;
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.pricingService = pricingService;
        this.events = events;
        this.activity = activity;
        this.basketLimit = basketLimit;
        this.reservationMinutes = reservationMinutes;
    }

    /** A guest reservation: the customer is found (or created) by phone number. */
    @Transactional
    public ShopOrder reserve(Collection<Long> requestedIds, String name, String rawPhone, String rawEmail) {
        return reserve(requestedIds, name, rawPhone, rawEmail, null);
    }

    /**
     * @param accountId the signed-in customer's id, or null for a guest. When it is given, the order is
     *                  saved under that account, so it appears in the customer's history.
     */
    @Transactional
    public ShopOrder reserve(Collection<Long> requestedIds, String name, String rawPhone, String rawEmail,
                             Long accountId) {
        Set<Long> pieceIds = new LinkedHashSet<>(requestedIds);
        if (pieceIds.isEmpty()) {
            throw new ShopException("Your basket is empty");
        }
        if (pieceIds.size() > basketLimit) {
            throw new ShopException("A reservation can hold at most " + basketLimit + " pieces");
        }
        String phone = PhoneNumbers.normalize(rawPhone)
                .orElseThrow(() -> new ShopException("phone", "Enter a valid mobile number"));
        String email = (rawEmail == null || rawEmail.isBlank()) ? null : rawEmail.trim().toLowerCase();
        String cleanName = name.trim();

        // 1. Lock the rows. Another checkout for the same piece waits here.
        List<Piece> pieces = pieceRepository.findAllForUpdate(pieceIds);
        if (pieces.size() != pieceIds.size()) {
            throw new ShopException("One of the pieces in your basket no longer exists");
        }
        // 2. Check them now that nobody else can change them.
        for (Piece piece : pieces) {
            if (!piece.isBuyable()) {
                throw new ShopException("Sorry, \"" + piece.getTitle() + "\" was just reserved by someone else. "
                        + "Please remove it from your basket.");
            }
        }

        // The same phone number is the same customer. Their details on the order are kept as typed.
        Customer customer = accountId != null
                ? customerRepository.findById(accountId).orElseThrow(() -> new ShopException("Please sign in again"))
                : customerRepository.findByPhone(phone)
                    .orElseGet(() -> customerRepository.save(new Customer(cleanName, phone, email)));
        if (customer.getEmail() == null && email != null) {
            customer.setEmail(email);
        }

        // 3. Freeze each price and hold each piece.
        ShopOrder order = new ShopOrder(newLookupCode(), cleanName, phone, email,
                LocalDateTime.now().plusMinutes(reservationMinutes));
        order.setCustomer(customer);
        Map<Integer, BigDecimal> rates = pricingService.currentRates();
        for (Piece piece : pieces) {
            BigDecimal rate = rates.get(piece.getKarat());
            order.addItem(new OrderItem(piece, rate, pricingService.priceOf(piece, rates)));
            piece.setStatus(PieceStatus.RESERVED);
        }

        // 4. Save. The email is sent after the commit, on another thread (EmailNotifier).
        orderRepository.save(order);
        activity.customer(customer.getId(), cleanName, "RESERVED", "Reserved " + pieces.size() + " piece(s), code "
                + order.getLookupCode() + ", total EGP " + order.getTotal().toPlainString());
        events.publishEvent(OrderEvent.of(OrderEvent.Type.PLACED, order));
        return order;
    }

    private String newLookupCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(10);
            for (int i = 0; i < 10; i++) {
                sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
            }
            code = sb.toString();
        } while (orderRepository.existsByLookupCode(code));
        return code;
    }
}

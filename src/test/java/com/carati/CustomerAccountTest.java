package com.carati;

import com.carati.model.*;
import com.carati.repository.CategoryRepository;
import com.carati.repository.OrderRepository;
import com.carati.repository.PieceRepository;
import com.carati.service.ActivityService;
import com.carati.service.CustomerAccountService;
import com.carati.service.ReservationService;
import com.carati.service.ShopException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The CUSTOMER role: register, sign in, and the history of what the customer did. */
@SpringBootTest
@ActiveProfiles("test")
class CustomerAccountTest {

    @Autowired CustomerAccountService accounts;
    @Autowired ActivityService activity;
    @Autowired ReservationService reservationService;
    @Autowired OrderRepository orderRepository;
    @Autowired PieceRepository pieceRepository;
    @Autowired CategoryRepository categoryRepository;

    @Test
    void registerThenSignInAndTheHistoryRecordsBoth() {
        Customer created = accounts.register("Salma Adel", "Salma@Example.com", "01011112222", "Secret123");
        assertTrue(created.isRegistered());
        assertNotEquals("Secret123", created.getPasswordHash(), "only a hash is stored");

        Customer signedIn = accounts.login("salma@example.com", "Secret123");
        assertEquals(created.getId(), signedIn.getId());

        List<String> actions = activity.forCustomer(created.getId()).stream().map(ActivityLog::getAction).toList();
        assertTrue(actions.containsAll(List.of("REGISTERED", "SIGNED_IN")), actions.toString());
    }

    @Test
    void wrongPasswordAndDuplicateEmailAreRefused() {
        accounts.register("Omar Hany", "omar.hany@example.com", "01022223333", "Secret123");

        ShopException wrong = assertThrows(ShopException.class, () -> accounts.login("omar.hany@example.com", "Nope12345"));
        assertTrue(wrong.getMessage().startsWith("Wrong email or password"));

        ShopException taken = assertThrows(ShopException.class,
                () -> accounts.register("Someone Else", "OMAR.HANY@example.com", "01033334444", "Secret123"));
        assertEquals("email", taken.getField());
    }

    @Test
    void aSignedInCustomersReservationIsSavedInTheirHistory() {
        Customer me = accounts.register("Laila Samir", "laila@example.com", "01044445555", "Secret123");
        Category category = categoryRepository.save(new Category("History test " + System.nanoTime()));
        Piece piece = pieceRepository.save(new Piece("CRT-H-" + System.nanoTime() % 100000, "History ring", category, 18,
                new BigDecimal("3.000"), new BigDecimal("400.00"), BigDecimal.ZERO));
        piece.setPublication(Publication.PUBLISHED);
        pieceRepository.save(piece);

        ShopOrder order = reservationService.reserve(List.of(piece.getId()), "Laila Samir", "01044445555",
                "laila@example.com", me.getId());

        assertEquals(me.getId(), order.getCustomer().getId());
        assertEquals(1, orderRepository.findByCustomerIdOrderByCreatedAtDesc(me.getId()).size());
        assertTrue(activity.forCustomer(me.getId()).stream().anyMatch(a -> a.getAction().equals("RESERVED")));
    }
}

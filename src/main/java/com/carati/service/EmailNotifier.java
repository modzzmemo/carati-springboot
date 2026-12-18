package com.carati.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.format.DateTimeFormatter;

/**
 * MULTITHREADING + SMTP: writes the emails.
 *
 * @TransactionalEventListener(AFTER_COMMIT) - runs only once the order is really saved in the database
 *                                             (no "your reservation is confirmed" email for an order that rolled back).
 * @Async("mailExecutor")                    - runs on a background thread from AsyncConfig, so the
 *                                             shopper's page returns at once instead of waiting for SMTP.
 */
@Component
public class EmailNotifier {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private final MailGateway mail;
    private final String shopAddress;

    public EmailNotifier(MailGateway mail, @Value("${carati.mail.shop-address}") String shopAddress) {
        this.mail = mail;
        this.shopAddress = shopAddress;
    }

    @Async("mailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderEvent(OrderEvent event) {
        String items = String.join("\n  - ", event.lines());
        String subject;
        String body;
        switch (event.type()) {
            case PLACED -> {
                subject = "Carati - your pieces are reserved (" + event.lookupCode() + ")";
                body = """
                        Dear %s,

                        Your pieces are reserved until %s at exactly these prices:
                          - %s

                        Total: EGP %s
                        Your private collection code: %s

                        Pay in the shop, by InstaPay or by mobile wallet; our team confirms your purchase
                        after verifying the payment. Show your code when you collect.

                        Carati""".formatted(event.name(), event.reservedUntil().format(TIME), items,
                        event.total(), event.lookupCode());
            }
            case CONFIRMED -> {
                subject = "Carati - your purchase is confirmed (" + event.lookupCode() + ")";
                body = """
                        Dear %s,

                        Thank you. Your purchase is confirmed:
                          - %s

                        Total paid: EGP %s
                        Collect in the shop with your code: %s

                        Carati""".formatted(event.name(), items, event.total(), event.lookupCode());
            }
            case CANCELLED -> {
                subject = "Carati - your reservation was cancelled (" + event.lookupCode() + ")";
                body = """
                        Dear %s,

                        Your reservation %s has been cancelled and the pieces have been released.
                        If this is unexpected, please contact us.

                        Carati""".formatted(event.name(), event.lookupCode());
            }
            default -> {
                subject = "Carati - your reservation has expired (" + event.lookupCode() + ")";
                body = """
                        Dear %s,

                        Your reservation %s was not confirmed within its time and has expired.
                        The pieces may still be available in our shop.

                        Carati""".formatted(event.name(), event.lookupCode());
            }
        }
        mail.send(event.email(), subject, body);
    }

    @Async("mailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onContactMessage(ContactMessageEvent event) {
        mail.send(shopAddress, "Carati contact: " + event.subject(), """
                From: %s <%s>

                %s""".formatted(event.name(), event.email(), event.message()));
    }
}

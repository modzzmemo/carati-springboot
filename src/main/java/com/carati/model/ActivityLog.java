package com.carati.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * One line of the operations history: who did what, and when.
 * Every sign-in, sign-out, reservation, payment confirmation, price change and profile change
 * writes one row. Customers see their own rows on "My account", staff see theirs on their profile,
 * and the owner sees everything on the Activity page.
 */
@Entity
@Table(name = "activity_log", indexes = @Index(name = "idx_activity_actor", columnList = "actorRole, actorId"))
public class ActivityLog {

    /** Who did it. */
    public enum Role { CUSTOMER, STAFF, SYSTEM }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Role actorRole;

    /** The customer's or staff member's id (empty for the system). */
    private Long actorId;

    /** A name or email, kept as it was at the time. */
    @Column(nullable = false, length = 160)
    private String actorName;

    /** A short code, for example SIGNED_IN, RESERVED, ORDER_CONFIRMED. */
    @Column(nullable = false, length = 40)
    private String action;

    @Column(length = 300)
    private String details;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected ActivityLog() {
    }

    public ActivityLog(Role actorRole, Long actorId, String actorName, String action, String details) {
        this.actorRole = actorRole;
        this.actorId = actorId;
        this.actorName = actorName;
        this.action = action;
        this.details = details == null || details.length() <= 300 ? details : details.substring(0, 300);
    }

    /** "ORDER_CONFIRMED" becomes "Order confirmed", for the pages. */
    public String getActionLabel() {
        String words = action.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    public Long getId() { return id; }
    public Role getActorRole() { return actorRole; }
    public Long getActorId() { return actorId; }
    public String getActorName() { return actorName; }
    public String getAction() { return action; }
    public String getDetails() { return details; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

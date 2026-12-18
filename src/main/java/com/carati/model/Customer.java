package com.carati.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A customer, found by phone number. Created the first time someone reserves with that phone,
 * or when they register. A customer with a password has an ACCOUNT and can sign in (role CUSTOMER);
 * one without a password only reserved as a guest.
 */
@Entity
@Table(name = "customers")
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    /** In international form, for example +201001234567. */
    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    private String email;

    /** The total of all confirmed purchases. */
    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal totalSpend = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // ---- Account (all empty for a guest) ----
    // These columns may be empty, so Hibernate can add them to a database that already has customers.

    /** PBKDF2 hash of the password (see PasswordHasher). Never the password itself. */
    @Column(length = 200)
    private String passwordHash;

    private LocalDateTime registeredAt;

    /** After 5 wrong passwords in a row the account is locked for 15 minutes, as for staff. */
    private Integer failedLoginAttempts;

    private LocalDateTime lockedUntil;

    protected Customer() {
    }

    public Customer(String name, String phone, String email) {
        this.name = name;
        this.phone = phone;
        this.email = email;
    }

    /** The code on the customer's card, as in the Node.js version: CUS-000001. */
    public String getCode() {
        return id == null ? "" : String.format("CUS-%06d", id);
    }

    /** Loyalty tier from the total spend, the same four tiers as the Node.js version. */
    public String getVipTier() {
        if (totalSpend.compareTo(new BigDecimal("500000")) >= 0) return "platinum";
        if (totalSpend.compareTo(new BigDecimal("200000")) >= 0) return "gold";
        if (totalSpend.compareTo(new BigDecimal("50000")) >= 0) return "silver";
        return "standard";
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public BigDecimal getTotalSpend() { return totalSpend; }
    public void setTotalSpend(BigDecimal totalSpend) { this.totalSpend = totalSpend; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(LocalDateTime registeredAt) { this.registeredAt = registeredAt; }
    public int getFailedLoginAttempts() { return failedLoginAttempts == null ? 0 : failedLoginAttempts; }
    public void setFailedLoginAttempts(int failedLoginAttempts) { this.failedLoginAttempts = failedLoginAttempts; }
    public LocalDateTime getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(LocalDateTime lockedUntil) { this.lockedUntil = lockedUntil; }

    /** True when this customer registered and can sign in. */
    public boolean isRegistered() { return passwordHash != null; }
}

package com.carati.service;

import com.carati.model.Customer;
import com.carati.repository.CustomerRepository;
import com.carati.validation.PhoneNumbers;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Customer accounts: register, sign in, edit the profile, change the password.
 * Sign-in works like the staff sign-in (StaffAuthService): 5 wrong passwords lock the account
 * for 15 minutes, and every failure gets the same message.
 */
@Service
public class CustomerAccountService {

    private static final int MAX_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;
    private static final String FAILED = "Wrong email or password, or the account is locked for a while";

    private final CustomerRepository repository;
    private final ActivityService activity;

    public CustomerAccountService(CustomerRepository repository, ActivityService activity) {
        this.repository = repository;
        this.activity = activity;
    }

    /**
     * Creates the account. Someone who already reserved as a guest with this phone number keeps their
     * old reservations, but only if they register with the same email they gave then
     * (otherwise anyone who knows the number could read that history).
     */
    @Transactional
    public Customer register(String name, String rawEmail, String rawPhone, String password) {
        String email = rawEmail.trim().toLowerCase();
        String phone = PhoneNumbers.normalize(rawPhone)
                .orElseThrow(() -> new ShopException("phone", "Enter a valid mobile number"));
        if (repository.findFirstByEmailIgnoreCaseAndPasswordHashIsNotNull(email).isPresent()) {
            throw new ShopException("email", "An account with this email already exists. Please sign in.");
        }
        Customer customer = repository.findByPhone(phone).orElse(null);
        if (customer != null) {
            if (customer.isRegistered()) {
                throw new ShopException("phone", "An account with this mobile number already exists. Please sign in.");
            }
            if (customer.getEmail() == null || !customer.getEmail().equalsIgnoreCase(email)) {
                throw new ShopException("phone", "This number was used for a reservation with another email. "
                        + "Register with that email, or contact the boutique.");
            }
            customer.setName(name.trim());
        } else {
            customer = repository.save(new Customer(name.trim(), phone, email));
        }
        customer.setPasswordHash(PasswordHasher.hash(password));
        customer.setRegisteredAt(LocalDateTime.now());
        activity.customer(customer.getId(), customer.getName(), "REGISTERED", "Created an account with " + email);
        return customer;
    }

    @Transactional(noRollbackFor = ShopException.class)
    public Customer login(String rawEmail, String password) {
        Customer customer = repository.findFirstByEmailIgnoreCaseAndPasswordHashIsNotNull(rawEmail.trim()).orElse(null);
        if (customer == null) {
            PasswordHasher.hash(password);   // take the same time as a real check
            throw new ShopException(FAILED);
        }
        if (customer.getLockedUntil() != null && customer.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new ShopException(FAILED);
        }
        if (!PasswordHasher.matches(password, customer.getPasswordHash())) {
            int attempts = customer.getFailedLoginAttempts() + 1;
            customer.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_ATTEMPTS) {
                customer.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
                customer.setFailedLoginAttempts(0);
                activity.customer(customer.getId(), customer.getName(), "ACCOUNT_LOCKED",
                        "5 wrong passwords: locked for " + LOCK_MINUTES + " minutes");
            }
            throw new ShopException(FAILED);
        }
        customer.setFailedLoginAttempts(0);
        customer.setLockedUntil(null);
        activity.customer(customer.getId(), customer.getName(), "SIGNED_IN", null);
        return customer;
    }

    @Transactional(readOnly = true)
    public Customer get(Long id) {
        return repository.findById(id).orElseThrow(() -> new ShopException("Account not found"));
    }

    @Transactional
    public Customer updateProfile(Long id, String name, String rawEmail, String rawPhone) {
        Customer customer = get(id);
        String email = rawEmail.trim().toLowerCase();
        String phone = PhoneNumbers.normalize(rawPhone)
                .orElseThrow(() -> new ShopException("phone", "Enter a valid mobile number"));
        if (repository.existsByEmailIgnoreCaseAndPasswordHashIsNotNullAndIdNot(email, id)) {
            throw new ShopException("email", "Another account already uses this email");
        }
        repository.findByPhone(phone).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
            throw new ShopException("phone", "Another customer already uses this mobile number");
        });
        customer.setName(name.trim());
        customer.setEmail(email);
        customer.setPhone(phone);
        activity.customer(id, customer.getName(), "PROFILE_UPDATED", "Name, email or mobile number changed");
        return customer;
    }

    @Transactional
    public void changePassword(Long id, String currentPassword, String newPassword) {
        Customer customer = get(id);
        if (!PasswordHasher.matches(currentPassword, customer.getPasswordHash())) {
            throw new ShopException("currentPassword", "Your current password is not correct");
        }
        customer.setPasswordHash(PasswordHasher.hash(newPassword));
        activity.customer(id, customer.getName(), "PASSWORD_CHANGED", null);
    }
}

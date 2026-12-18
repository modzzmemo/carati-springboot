package com.carati.service;

import com.carati.model.StaffUser;
import com.carati.repository.StaffUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Staff sign-in. As in the Node.js version: 5 wrong passwords lock the account for 15 minutes,
 * and an unknown email, a wrong password and a locked account all get the same answer,
 * so nobody can find out which emails have accounts.
 */
@Service
public class StaffAuthService {

    private static final int MAX_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;
    private static final String FAILED = "Wrong email or password, or the account is locked for a while";

    private final StaffUserRepository repository;

    public StaffAuthService(StaffUserRepository repository) {
        this.repository = repository;
    }

    @Transactional(noRollbackFor = ShopException.class)
    public StaffUser login(String email, String password) {
        StaffUser user = repository.findByEmailIgnoreCase(email.trim()).orElse(null);
        if (user == null) {
            PasswordHasher.hash(password);   // take the same time as a real check
            throw new ShopException(FAILED);
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new ShopException(FAILED);
        }
        if (!PasswordHasher.matches(password, user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= MAX_ATTEMPTS) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(LOCK_MINUTES));
                user.setFailedLoginAttempts(0);
            }
            throw new ShopException(FAILED);
        }
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        return user;
    }

    @Transactional(readOnly = true)
    public StaffUser get(Long id) {
        return repository.findById(id).orElseThrow(() -> new ShopException("Staff account not found"));
    }

    @Transactional
    public void changePassword(Long id, String currentPassword, String newPassword) {
        StaffUser user = get(id);
        if (!PasswordHasher.matches(currentPassword, user.getPasswordHash())) {
            throw new ShopException("currentPassword", "Your current password is not correct");
        }
        user.setPasswordHash(PasswordHasher.hash(newPassword));
    }
}

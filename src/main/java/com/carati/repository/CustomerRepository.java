package com.carati.repository;

import com.carati.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByPhone(String phone);

    /** The customer ACCOUNT with this email (guests without a password are ignored). */
    Optional<Customer> findFirstByEmailIgnoreCaseAndPasswordHashIsNotNull(String email);

    boolean existsByEmailIgnoreCaseAndPasswordHashIsNotNullAndIdNot(String email, Long id);

    List<Customer> findAllByOrderByTotalSpendDescNameAsc();
}

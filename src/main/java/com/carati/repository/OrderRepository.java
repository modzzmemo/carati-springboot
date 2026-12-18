package com.carati.repository;

import com.carati.model.OrderStatus;
import com.carati.model.ShopOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<ShopOrder, Long> {

    Optional<ShopOrder> findByLookupCode(String lookupCode);

    boolean existsByLookupCode(String lookupCode);

    List<ShopOrder> findAllByOrderByCreatedAtDesc();

    List<ShopOrder> findByStatusOrderByCreatedAtDesc(OrderStatus status);

    List<ShopOrder> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<ShopOrder> findTop5ByOrderByCreatedAtDesc();

    /** The orders one staff member confirmed or cancelled: their transaction history. */
    List<ShopOrder> findByClosedByOrderByClosedAtDesc(String staffEmail);

    long countByStatus(OrderStatus status);

    @Query("select coalesce(sum(o.total), 0) from ShopOrder o where o.status = com.carati.model.OrderStatus.CONFIRMED")
    BigDecimal totalConfirmedSales();

    /** Ids of pending reservations whose 30 minutes are over, oldest first. */
    @Query("select o.id from ShopOrder o where o.status = com.carati.model.OrderStatus.PENDING and o.reservedUntil < :now order by o.reservedUntil asc")
    List<Long> findExpiredPendingIds(@Param("now") LocalDateTime now);

    /** Loads one order and locks its row, so staff confirming and the expiry job cannot both change it. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from ShopOrder o where o.id = :id")
    Optional<ShopOrder> findForUpdate(@Param("id") Long id);
}

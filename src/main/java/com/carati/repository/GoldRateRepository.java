package com.carati.repository;

import com.carati.model.GoldRate;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GoldRateRepository extends JpaRepository<GoldRate, Integer> {

    List<GoldRate> findAllByOrderByKaratAsc();

    /** Reads the rate and locks its row until the transaction ends, so two staff cannot change it at once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from GoldRate g where g.karat = :karat")
    Optional<GoldRate> findForUpdate(@Param("karat") Integer karat);
}

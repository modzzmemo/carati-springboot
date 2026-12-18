package com.carati.repository;

import com.carati.model.Category;
import com.carati.model.Piece;
import com.carati.model.PieceStatus;
import com.carati.model.Publication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PieceRepository extends JpaRepository<Piece, Long> {

    Optional<Piece> findBySerialNumber(String serialNumber);

    boolean existsBySerialNumber(String serialNumber);

    long countByCategory(Category category);

    long countByStatusAndDeletedAtIsNull(PieceStatus status);

    /** The pieces the shop shows: published, not deleted, not sold. Filters are optional (null = any). */
    @Query("""
            select p from Piece p
            where p.deletedAt is null
              and p.publication = :publication
              and p.status <> com.carati.model.PieceStatus.SOLD
              and (:categoryId is null or p.category.id = :categoryId)
              and (:karat is null or p.karat = :karat)
              and (:q is null or lower(p.title) like lower(concat('%', :q, '%')))
            order by p.createdAt desc, p.id desc
            """)
    List<Piece> searchCatalogue(@Param("publication") Publication publication,
                                @Param("categoryId") Long categoryId,
                                @Param("karat") Integer karat,
                                @Param("q") String q);

    /** Every piece that is not deleted, for the admin list. */
    List<Piece> findByDeletedAtIsNullOrderByCreatedAtDescIdDesc();

    /**
     * Loads the pieces AND locks their rows (SELECT ... FOR UPDATE) until the transaction ends.
     * A second shopper trying to reserve the same piece waits here until the first one has finished,
     * then sees it is already reserved. Locking in id order means two baskets can never deadlock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Piece p where p.id in :ids order by p.id asc")
    List<Piece> findAllForUpdate(@Param("ids") Collection<Long> ids);
}

package com.inventory.system.repository;

import com.inventory.system.entity.FinishedGood;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface FinishedGoodRepository extends JpaRepository<FinishedGood, Long> {

    Optional<FinishedGood> findBySku(String sku);

    boolean existsBySku(String sku);

    /**
     * Retrieves a finished good and locks it pessimistically (SELECT ... FOR UPDATE)
     * to prevent race conditions during inventory deductions.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM FinishedGood f WHERE f.id = :id")
    Optional<FinishedGood> findByIdForUpdate(@Param("id") Long id);
}

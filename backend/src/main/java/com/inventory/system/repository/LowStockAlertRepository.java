package com.inventory.system.repository;

import com.inventory.system.entity.LowStockAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface LowStockAlertRepository extends JpaRepository<LowStockAlert, Long> {

    List<LowStockAlert> findByResolvedFalseOrderByAlertTimeDesc();

    List<LowStockAlert> findAllByOrderByAlertTimeDesc();

    Optional<LowStockAlert> findByFinishedGoodIdAndResolvedFalse(Long finishedGoodId);
}

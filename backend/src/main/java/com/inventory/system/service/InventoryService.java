package com.inventory.system.service;

import com.inventory.system.entity.FinishedGood;
import com.inventory.system.entity.LowStockAlert;
import com.inventory.system.exception.ResourceNotFoundException;
import com.inventory.system.repository.FinishedGoodRepository;
import com.inventory.system.repository.LowStockAlertRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final FinishedGoodRepository finishedGoodRepository;
    private final LowStockAlertRepository alertRepository;

    public InventoryService(FinishedGoodRepository finishedGoodRepository,
                            LowStockAlertRepository alertRepository) {
        this.finishedGoodRepository = finishedGoodRepository;
        this.alertRepository = alertRepository;
    }

    @Transactional(readOnly = true)
    public List<FinishedGood> getAllFinishedGoods() {
        return finishedGoodRepository.findAll();
    }

    @Transactional(readOnly = true)
    public FinishedGood getFinishedGoodById(Long id) {
        return finishedGoodRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Finished Good with ID " + id + " not found"));
    }

    @Transactional
    public FinishedGood createFinishedGood(FinishedGood fg) {
        if (finishedGoodRepository.existsBySku(fg.getSku())) {
            throw new IllegalArgumentException("Finished Good with SKU '" + fg.getSku() + "' already exists");
        }
        log.info("Creating new finished good: {} (SKU: {})", fg.getName(), fg.getSku());
        return finishedGoodRepository.save(fg);
    }

    /**
     * Increases the stock quantity of a finished good.
     * If the new stock exceeds the low-stock threshold, any active low-stock alert is automatically resolved.
     */
    @Transactional
    public FinishedGood restockFinishedGood(Long id, Integer quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Restock quantity must be greater than zero");
        }

        FinishedGood fg = finishedGoodRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Finished Good with ID " + id + " not found"));

        int oldStock = fg.getStockQuantity();
        int newStock = oldStock + quantity;
        fg.setStockQuantity(newStock);
        
        log.info("Restocking finished good: {} (SKU: {}). Old Stock: {}, Restock Qty: {}, New Stock: {}", 
                fg.getName(), fg.getSku(), oldStock, quantity, newStock);

        FinishedGood savedFg = finishedGoodRepository.save(fg);

        // Auto-resolve low-stock alert if the stock is now above the threshold
        if (newStock > fg.getLowStockThreshold()) {
            Optional<LowStockAlert> activeAlert = alertRepository.findByFinishedGoodIdAndResolvedFalse(id);
            if (activeAlert.isPresent()) {
                LowStockAlert alert = activeAlert.get();
                alert.setResolved(true);
                alert.setCurrentStock(newStock);
                alertRepository.save(alert);
                log.info("Automatically resolved LowStockAlert ID: {} for item: {} due to restock", 
                        alert.getId(), fg.getName());
            }
        }

        return savedFg;
    }

    @Transactional
    public void deleteFinishedGood(Long id) {
        if (!finishedGoodRepository.existsById(id)) {
            throw new ResourceNotFoundException("Finished Good with ID " + id + " not found");
        }
        log.info("Deleting finished good ID: {}", id);
        finishedGoodRepository.deleteById(id);
    }
}

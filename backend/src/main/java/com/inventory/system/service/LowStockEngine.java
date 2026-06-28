package com.inventory.system.service;

import com.inventory.system.entity.FinishedGood;
import com.inventory.system.entity.LowStockAlert;
import com.inventory.system.entity.SalesOrderItem;
import com.inventory.system.event.SalesCompletedEvent;
import com.inventory.system.repository.LowStockAlertRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import java.util.Optional;

@Service
public class LowStockEngine {

    private static final Logger log = LoggerFactory.getLogger(LowStockEngine.class);

    private final LowStockAlertRepository alertRepository;
    private final NotificationService notificationService;

    public LowStockEngine(LowStockAlertRepository alertRepository,
                          NotificationService notificationService) {
        this.alertRepository = alertRepository;
        this.notificationService = notificationService;
    }

    /**
     * Listens for SalesCompletedEvent AFTER the transaction commits successfully.
     * This ensures we only trigger alerts for actual completed sales.
     * Starts a new transaction to write alert records.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleSalesCompleted(SalesCompletedEvent event) {
        log.info("LowStockEngine checking inventory post-commit for Sales Order ID: {}", 
                event.getSalesOrder().getId());

        for (SalesOrderItem item : event.getSalesOrder().getItems()) {
            FinishedGood fg = item.getFinishedGood();
            int currentStock = fg.getStockQuantity();
            int threshold = fg.getLowStockThreshold();

            log.debug("Checking item: {} (SKU: {}). Current Stock: {}, Threshold: {}", 
                    fg.getName(), fg.getSku(), currentStock, threshold);

            if (currentStock <= threshold) {
                log.warn("Stock breached threshold for '{}' (SKU: {}). Stock: {}, Threshold: {}",
                        fg.getName(), fg.getSku(), currentStock, threshold);

                // Check if there is already an active (unresolved) alert for this item
                Optional<LowStockAlert> existingAlert = alertRepository
                        .findByFinishedGoodIdAndResolvedFalse(fg.getId());

                if (existingAlert.isEmpty()) {
                    // Create and save a new persistent alert
                    LowStockAlert alert = new LowStockAlert(fg, currentStock, threshold);
                    LowStockAlert savedAlert = alertRepository.save(alert);
                    log.info("Created new LowStockAlert with ID: {}", savedAlert.getId());

                    // Broadcast the alert to all connected managers in real-time
                    notificationService.broadcastAlert(savedAlert);
                } else {
                    // Update the current stock level on the existing active alert and broadcast
                    LowStockAlert alert = existingAlert.get();
                    alert.setCurrentStock(currentStock);
                    LowStockAlert savedAlert = alertRepository.save(alert);
                    log.info("Updated existing LowStockAlert ID: {} with new stock: {}", alert.getId(), currentStock);
                    
                    // Broadcast updated alert details
                    notificationService.broadcastAlert(savedAlert);
                }
            }
        }
    }
}

package com.inventory.system.service;

import com.inventory.system.dto.OrderItemRequest;
import com.inventory.system.dto.OrderRequest;
import com.inventory.system.entity.FinishedGood;
import com.inventory.system.entity.SalesOrder;
import com.inventory.system.entity.SalesOrderItem;
import com.inventory.system.event.SalesCompletedEvent;
import com.inventory.system.exception.InsufficientStockException;
import com.inventory.system.exception.ResourceNotFoundException;
import com.inventory.system.repository.FinishedGoodRepository;
import com.inventory.system.repository.SalesOrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SalesService {

    private final SalesOrderRepository salesOrderRepository;
    private final FinishedGoodRepository finishedGoodRepository;
    private final ApplicationEventPublisher eventPublisher;

    public SalesService(SalesOrderRepository salesOrderRepository,
                        FinishedGoodRepository finishedGoodRepository,
                        ApplicationEventPublisher eventPublisher) {
        this.salesOrderRepository = salesOrderRepository;
        this.finishedGoodRepository = finishedGoodRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional(readOnly = true)
    public List<SalesOrder> getAllSalesOrders() {
        return salesOrderRepository.findAll();
    }

    /**
     * Creates a sales order, deducts stock, and publishes a completion event.
     * Implements Pessimistic Locking with Deadlock Prevention by sorting item IDs.
     */
    @Transactional
    public SalesOrder createSalesOrder(OrderRequest request) {
        // 1. Extract and sort unique IDs to prevent deadlocks under high concurrency
        List<Long> sortedIds = request.getItems().stream()
                .map(OrderItemRequest::getFinishedGoodId)
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        // 2. Lock and retrieve finished goods in the deterministic sorted order
        Map<Long, FinishedGood> lockedFinishedGoods = new HashMap<>();
        for (Long id : sortedIds) {
            FinishedGood fg = finishedGoodRepository.findByIdForUpdate(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Finished Good with ID " + id + " not found"));
            lockedFinishedGoods.put(id, fg);
        }

        // 3. Create the SalesOrder entity
        SalesOrder salesOrder = new SalesOrder();
        salesOrder.setCustomerName(request.getCustomerName());

        BigDecimal totalAmount = BigDecimal.ZERO;

        // 4. Process each line item, validating stock and updating quantities
        for (OrderItemRequest itemReq : request.getItems()) {
            FinishedGood fg = lockedFinishedGoods.get(itemReq.getFinishedGoodId());
            
            // Validate stock availability
            if (fg.getStockQuantity() < itemReq.getQuantity()) {
                throw new InsufficientStockException(
                    String.format("Insufficient stock for item '%s' (SKU: %s). Requested: %d, Available: %d",
                        fg.getName(), fg.getSku(), itemReq.getQuantity(), fg.getStockQuantity())
                );
            }

            // Deduct stock (database constraint checks chk_stock_non_negative as secondary defense)
            fg.setStockQuantity(fg.getStockQuantity() - itemReq.getQuantity());
            finishedGoodRepository.save(fg);

            // Create SalesOrderItem
            SalesOrderItem orderItem = new SalesOrderItem(fg, itemReq.getQuantity(), fg.getPrice());
            salesOrder.addItem(orderItem);

            // Accumulate total amount
            BigDecimal itemTotal = fg.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            totalAmount = totalAmount.add(itemTotal);
        }

        salesOrder.setTotalAmount(totalAmount);

        // 5. Save the Sales Order (cascades and saves line items)
        SalesOrder savedOrder = salesOrderRepository.save(salesOrder);

        // 6. Publish SalesCompletedEvent to trigger asynchronous post-commit checks (low stock alerts)
        eventPublisher.publishEvent(new SalesCompletedEvent(this, savedOrder));

        return savedOrder;
    }
}

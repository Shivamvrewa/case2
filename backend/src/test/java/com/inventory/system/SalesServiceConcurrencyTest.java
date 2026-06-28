package com.inventory.system;

import com.inventory.system.dto.OrderItemRequest;
import com.inventory.system.dto.OrderRequest;
import com.inventory.system.entity.FinishedGood;
import com.inventory.system.repository.FinishedGoodRepository;
import com.inventory.system.repository.SalesOrderRepository;
import com.inventory.system.service.SalesService;
import org.junit.jupiter.api.AfterEach;
import com.inventory.system.repository.LowStockAlertRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class SalesServiceConcurrencyTest {

    @Autowired
    private SalesService salesService;

    @Autowired
    private FinishedGoodRepository finishedGoodRepository;

    @Autowired
    private SalesOrderRepository salesOrderRepository;

    @Autowired
    private LowStockAlertRepository alertRepository;

    private FinishedGood testItem;

    @BeforeEach
    void setUp() {
        // Clean up any stale test data from previous runs to guarantee a clean slate
        salesOrderRepository.deleteAll();
        alertRepository.deleteAll();
        finishedGoodRepository.deleteAll();

        // Create a test finished good with a stock of 5
        FinishedGood fg = new FinishedGood();
        fg.setSku("CONC-TEST-001");
        fg.setName("Concurrency Test Item");
        fg.setDescription("Item to test concurrent purchases");
        fg.setStockQuantity(5); // Only 5 available
        fg.setLowStockThreshold(2);
        fg.setPrice(BigDecimal.valueOf(10.00));
        testItem = finishedGoodRepository.save(fg);
    }

    @AfterEach
    void tearDown() {
        // Clean up test data
        salesOrderRepository.deleteAll();
        alertRepository.deleteAll();
        finishedGoodRepository.deleteAll();
    }

    @Test
    void testConcurrentSalesOrderStockDeduction() throws InterruptedException {
        int numberOfThreads = 10;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numberOfThreads);

        AtomicInteger successfulSales = new AtomicInteger(0);
        AtomicInteger failedSales = new AtomicInteger(0);

        // We have 10 threads, each attempting to buy 1 item. Only 5 items exist.
        // Therefore, exactly 5 threads should succeed, and 5 should fail due to insufficient stock.
        for (int i = 0; i < numberOfThreads; i++) {
            final String customerName = "Concurrent Customer " + i;
            executorService.submit(() -> {
                try {
                    // Wait for the signal to start simultaneously
                    latch.await();
                    
                    OrderRequest orderRequest = new OrderRequest();
                    orderRequest.setCustomerName(customerName);
                    
                    OrderItemRequest itemRequest = new OrderItemRequest(testItem.getId(), 1);
                    orderRequest.setItems(Collections.singletonList(itemRequest));

                    salesService.createSalesOrder(orderRequest);
                    successfulSales.incrementAndGet();
                } catch (Exception e) {
                    failedSales.incrementAndGet();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        // Release all threads at once to simulate concurrent burst
        latch.countDown();
        
        // Wait for all threads to finish
        boolean completed = doneLatch.await(5, java.util.concurrent.TimeUnit.SECONDS);
        assertTrue(completed, "Concurrency test timed out");

        // Verify the results
        FinishedGood updatedItem = finishedGoodRepository.findById(testItem.getId()).orElseThrow();

        // 1. Assertions on success and failure counts
        assertEquals(5, successfulSales.get(), "Exactly 5 sales should succeed");
        assertEquals(5, failedSales.get(), "Exactly 5 sales should fail");

        // 2. Stock must be exactly 0 (no negative stock, no overselling)
        assertEquals(0, updatedItem.getStockQuantity(), "Stock quantity must be exactly 0");

        executorService.shutdown();
    }
}

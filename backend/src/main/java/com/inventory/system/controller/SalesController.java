package com.inventory.system.controller;

import com.inventory.system.dto.OrderRequest;
import com.inventory.system.entity.SalesOrder;
import com.inventory.system.service.SalesService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/sales")
@CrossOrigin(origins = "http://localhost:4200")
public class SalesController {

    private final SalesService salesService;

    public SalesController(SalesService salesService) {
        this.salesService = salesService;
    }

    @GetMapping
    public ResponseEntity<List<SalesOrder>> getAllSalesOrders() {
        return ResponseEntity.ok(salesService.getAllSalesOrders());
    }

    @PostMapping
    public ResponseEntity<SalesOrder> createSalesOrder(@Valid @RequestBody OrderRequest request) {
        SalesOrder salesOrder = salesService.createSalesOrder(request);
        return new ResponseEntity<>(salesOrder, HttpStatus.CREATED);
    }
}

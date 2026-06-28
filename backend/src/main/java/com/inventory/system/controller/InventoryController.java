package com.inventory.system.controller;

import com.inventory.system.entity.FinishedGood;
import com.inventory.system.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@CrossOrigin(origins = "http://localhost:4200")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public ResponseEntity<List<FinishedGood>> getAllFinishedGoods() {
        return ResponseEntity.ok(inventoryService.getAllFinishedGoods());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FinishedGood> getFinishedGoodById(@PathVariable Long id) {
        return ResponseEntity.ok(inventoryService.getFinishedGoodById(id));
    }

    @PostMapping
    public ResponseEntity<FinishedGood> createFinishedGood(@Valid @RequestBody FinishedGood finishedGood) {
        FinishedGood created = inventoryService.createFinishedGood(finishedGood);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PostMapping("/{id}/restock")
    public ResponseEntity<FinishedGood> restockFinishedGood(
            @PathVariable Long id,
            @RequestParam Integer quantity) {
        FinishedGood updated = inventoryService.restockFinishedGood(id, quantity);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFinishedGood(@PathVariable Long id) {
        inventoryService.deleteFinishedGood(id);
        return ResponseEntity.noContent().build();
    }
}

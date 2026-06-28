package com.inventory.system.controller;

import com.inventory.system.entity.LowStockAlert;
import com.inventory.system.exception.ResourceNotFoundException;
import com.inventory.system.repository.LowStockAlertRepository;
import com.inventory.system.service.NotificationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@CrossOrigin(origins = "http://localhost:4200")
public class AlertController {

    private final LowStockAlertRepository alertRepository;
    private final NotificationService notificationService;

    public AlertController(LowStockAlertRepository alertRepository,
                           NotificationService notificationService) {
        this.alertRepository = alertRepository;
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<LowStockAlert>> getAllAlerts(@RequestParam(required = false, defaultValue = "false") boolean all) {
        if (all) {
            return ResponseEntity.ok(alertRepository.findAllByOrderByAlertTimeDesc());
        } else {
            return ResponseEntity.ok(alertRepository.findByResolvedFalseOrderByAlertTimeDesc());
        }
    }

    @PostMapping("/{id}/resolve")
    @Transactional
    public ResponseEntity<LowStockAlert> resolveAlert(@PathVariable Long id) {
        LowStockAlert alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Low Stock Alert with ID " + id + " not found"));
        alert.setResolved(true);
        LowStockAlert saved = alertRepository.save(alert);
        return ResponseEntity.ok(saved);
    }

    /**
     * Exposes a Server-Sent Events (SSE) stream endpoint for real-time low-stock alerts.
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamAlerts() {
        return notificationService.subscribe();
    }
}

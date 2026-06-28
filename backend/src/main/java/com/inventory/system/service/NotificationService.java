package com.inventory.system.service;

import com.inventory.system.entity.LowStockAlert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    
    // Concurrent-safe list to hold active SSE connections
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    /**
     * Registers a new client connection for real-time alerts.
     */
    public SseEmitter subscribe() {
        // Create emitter with 30-minute timeout (1,800,000 ms)
        SseEmitter emitter = new SseEmitter(1800000L);
        
        this.emitters.add(emitter);
        log.info("New client subscribed for SSE alerts. Active clients: {}", emitters.size());

        // Setup emitter callbacks to handle termination
        emitter.onCompletion(() -> {
            this.emitters.remove(emitter);
            log.info("Client SSE connection completed. Active clients: {}", emitters.size());
        });

        emitter.onTimeout(() -> {
            emitter.complete();
            this.emitters.remove(emitter);
            log.info("Client SSE connection timed out. Active clients: {}", emitters.size());
        });

        emitter.onError((ex) -> {
            emitter.complete();
            this.emitters.remove(emitter);
            log.error("Client SSE connection error. Active clients: {}", emitters.size(), ex);
        });

        // Send an initial connection success event to the client
        try {
            emitter.send(SseEmitter.event()
                    .name("INIT")
                    .data("Connected successfully. Waiting for low stock events..."));
        } catch (IOException e) {
            emitter.complete();
            this.emitters.remove(emitter);
        }

        return emitter;
    }

    /**
     * Broadcasts a low-stock alert to all connected clients asynchronously.
     */
    @Async
    public void broadcastAlert(LowStockAlert alert) {
        log.info("Broadcasting low-stock alert for SKU: {} to {} active clients", 
                alert.getFinishedGood().getSku(), emitters.size());
        
        List<SseEmitter> deadEmitters = new CopyOnWriteArrayList<>();
        
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("LOW_STOCK_ALERT")
                        .data(alert));
            } catch (IOException e) {
                // Connection is broken, mark for cleanup
                deadEmitters.add(emitter);
            }
        }
        
        if (!deadEmitters.isEmpty()) {
            emitters.removeAll(deadEmitters);
            log.info("Removed {} disconnected SSE clients. Active clients: {}", deadEmitters.size(), emitters.size());
        }
    }
}

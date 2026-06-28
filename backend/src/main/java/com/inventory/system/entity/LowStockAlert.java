package com.inventory.system.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Entity
@Table(name = "low_stock_alerts")
public class LowStockAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "finished_good_id", nullable = false)
    private FinishedGood finishedGood;

    @NotNull
    @Column(name = "current_stock", nullable = false)
    private Integer currentStock;

    @NotNull
    @Column(nullable = false)
    private Integer threshold;

    @NotNull
    @Column(name = "alert_time", nullable = false)
    private LocalDateTime alertTime;

    @NotNull
    @Column(nullable = false)
    private Boolean resolved;

    public LowStockAlert() {
        this.alertTime = LocalDateTime.now();
        this.resolved = false;
    }

    public LowStockAlert(FinishedGood finishedGood, Integer currentStock, Integer threshold) {
        this.finishedGood = finishedGood;
        this.currentStock = currentStock;
        this.threshold = threshold;
        this.alertTime = LocalDateTime.now();
        this.resolved = false;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public FinishedGood getFinishedGood() {
        return finishedGood;
    }

    public void setFinishedGood(FinishedGood finishedGood) {
        this.finishedGood = finishedGood;
    }

    public Integer getCurrentStock() {
        return currentStock;
    }

    public void setCurrentStock(Integer currentStock) {
        this.currentStock = currentStock;
    }

    public Integer getThreshold() {
        return threshold;
    }

    public void setThreshold(Integer threshold) {
        this.threshold = threshold;
    }

    public LocalDateTime getAlertTime() {
        return alertTime;
    }

    public void setAlertTime(LocalDateTime alertTime) {
        this.alertTime = alertTime;
    }

    public Boolean getResolved() {
        return resolved;
    }

    public void setResolved(Boolean resolved) {
        this.resolved = resolved;
    }
}

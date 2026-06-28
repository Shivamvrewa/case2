package com.inventory.system.event;

import com.inventory.system.entity.SalesOrder;
import org.springframework.context.ApplicationEvent;

public class SalesCompletedEvent extends ApplicationEvent {
    
    private final SalesOrder salesOrder;

    public SalesCompletedEvent(Object source, SalesOrder salesOrder) {
        super(source);
        this.salesOrder = salesOrder;
    }

    public SalesOrder getSalesOrder() {
        return salesOrder;
    }
}

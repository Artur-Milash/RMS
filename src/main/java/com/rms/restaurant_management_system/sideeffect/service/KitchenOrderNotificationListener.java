package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.sideeffect.event.KitchenOrderNotificationRequested;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class KitchenOrderNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(KitchenOrderNotificationListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notifyKitchen(KitchenOrderNotificationRequested event) {
        log.info(
                "Kitchen order notification (prototype; no delivery provider configured): orderId={}, table={}, items={}",
                event.orderId(),
                event.tableNumber(),
                event.items()
        );
    }
}

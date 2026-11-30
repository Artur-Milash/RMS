package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.sideeffect.event.KitchenOrderNotificationRequested;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class KitchenOrderNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(KitchenOrderNotificationListener.class);

    private final AsyncSideEffectService asyncSideEffectService;
    private final AsyncSideEffectObserver asyncSideEffectObserver;

    public KitchenOrderNotificationListener(
            AsyncSideEffectService asyncSideEffectService,
            AsyncSideEffectObserver asyncSideEffectObserver) {
        this.asyncSideEffectService = asyncSideEffectService;
        this.asyncSideEffectObserver = asyncSideEffectObserver;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notifyKitchen(KitchenOrderNotificationRequested event) {
        try {
            asyncSideEffectObserver.observe(
                    "kitchen notification for order " + event.orderId(),
                    asyncSideEffectService.notifyKitchen(event)
            );
        } catch (TaskRejectedException exception) {
            log.error("Kitchen notification for order {} was rejected and will not be retried",
                    event.orderId(), exception);
        }
    }
}

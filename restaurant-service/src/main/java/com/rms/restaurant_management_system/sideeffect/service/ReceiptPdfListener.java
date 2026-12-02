package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.sideeffect.event.ReceiptPdfRequested;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ReceiptPdfListener {

    private static final Logger log = LoggerFactory.getLogger(ReceiptPdfListener.class);

    private final AsyncSideEffectService asyncSideEffectService;
    private final AsyncSideEffectObserver asyncSideEffectObserver;

    public ReceiptPdfListener(
            AsyncSideEffectService asyncSideEffectService,
            AsyncSideEffectObserver asyncSideEffectObserver) {
        this.asyncSideEffectService = asyncSideEffectService;
        this.asyncSideEffectObserver = asyncSideEffectObserver;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void generateReceipt(ReceiptPdfRequested event) {
        try {
            asyncSideEffectObserver.observe(
                    "receipt PDF generation for bill " + event.billId(),
                    asyncSideEffectService.generateReceipt(event)
            );
        } catch (TaskRejectedException exception) {
            log.error("Receipt PDF generation for bill {} was rejected and will not be retried",
                    event.billId(), exception);
        }
    }
}

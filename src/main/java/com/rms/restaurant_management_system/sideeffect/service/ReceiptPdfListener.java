package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.sideeffect.event.ReceiptPdfRequested;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.io.UncheckedIOException;
import java.nio.file.Path;

@Component
public class ReceiptPdfListener {

    private static final Logger log = LoggerFactory.getLogger(ReceiptPdfListener.class);

    private final ReceiptPdfService receiptPdfService;

    public ReceiptPdfListener(ReceiptPdfService receiptPdfService) {
        this.receiptPdfService = receiptPdfService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void generateReceipt(ReceiptPdfRequested event) {
        try {
            Path receiptPath = receiptPdfService.generate(event);
            log.info("Generated receipt PDF for bill {} at {}", event.billId(), receiptPath);
        } catch (UncheckedIOException exception) {
            log.error("Receipt PDF generation failed for bill {}", event.billId(), exception);
        }
    }
}

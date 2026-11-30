package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.sideeffect.event.KitchenOrderNotificationRequested;
import com.rms.restaurant_management_system.sideeffect.event.ReceiptPdfRequested;
import com.rms.restaurant_management_system.sideeffect.event.ReservationConfirmationRequested;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

@Service
public class AsyncSideEffectService {

    private static final Logger log = LoggerFactory.getLogger(AsyncSideEffectService.class);

    private final ReceiptPdfService receiptPdfService;

    public AsyncSideEffectService(ReceiptPdfService receiptPdfService) {
        this.receiptPdfService = receiptPdfService;
    }

    @Async("sideEffectExecutor")
    public CompletableFuture<String> sendReservationConfirmation(ReservationConfirmationRequested event) {
        String result = "Reservation confirmation prepared for reservation " + event.reservationId();
        log.info(
                "Reservation confirmation prepared (prototype; no delivery provider configured): reservationId={}, table={}, time={}",
                event.reservationId(),
                event.tableNumber(),
                event.reservationTime()
        );
        return CompletableFuture.completedFuture(result);
    }

    @Async("sideEffectExecutor")
    public CompletableFuture<String> notifyKitchen(KitchenOrderNotificationRequested event) {
        String result = "Kitchen notification prepared for order " + event.orderId();
        log.info(
                "Kitchen order notification (prototype; no delivery provider configured): orderId={}, table={}, items={}",
                event.orderId(),
                event.tableNumber(),
                event.items()
        );
        return CompletableFuture.completedFuture(result);
    }

    @Async("sideEffectExecutor")
    public CompletableFuture<Path> generateReceipt(ReceiptPdfRequested event) {
        return CompletableFuture.completedFuture(receiptPdfService.generate(event));
    }
}

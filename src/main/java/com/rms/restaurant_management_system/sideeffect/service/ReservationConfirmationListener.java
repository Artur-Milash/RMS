package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.sideeffect.event.ReservationConfirmationRequested;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ReservationConfirmationListener {

    private static final Logger log = LoggerFactory.getLogger(ReservationConfirmationListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendConfirmation(ReservationConfirmationRequested event) {
        log.info(
                "Reservation confirmation prepared (prototype; no delivery provider configured): reservationId={}, table={}, time={}",
                event.reservationId(),
                event.tableNumber(),
                event.reservationTime()
        );
    }
}

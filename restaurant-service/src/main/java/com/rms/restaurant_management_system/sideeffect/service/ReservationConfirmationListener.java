package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.sideeffect.event.ReservationConfirmationRequested;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ReservationConfirmationListener {

    private static final Logger log = LoggerFactory.getLogger(ReservationConfirmationListener.class);

    private final AsyncSideEffectService asyncSideEffectService;
    private final AsyncSideEffectObserver asyncSideEffectObserver;

    public ReservationConfirmationListener(
            AsyncSideEffectService asyncSideEffectService,
            AsyncSideEffectObserver asyncSideEffectObserver) {
        this.asyncSideEffectService = asyncSideEffectService;
        this.asyncSideEffectObserver = asyncSideEffectObserver;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendConfirmation(ReservationConfirmationRequested event) {
        try {
            asyncSideEffectObserver.observe(
                    "reservation confirmation for reservation " + event.reservationId(),
                    asyncSideEffectService.sendReservationConfirmation(event)
            );
        } catch (TaskRejectedException exception) {
            log.error("Reservation confirmation {} was rejected and will not be retried",
                    event.reservationId(), exception);
        }
    }
}

package com.rms.restaurant_management_system.scheduling.job;

import com.rms.restaurant_management_system.reservation.service.ReservationCleanupService;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.quartz.QuartzJobBean;

@DisallowConcurrentExecution
public class ReservationCleanupJob extends QuartzJobBean {

    private static final Logger log = LoggerFactory.getLogger(ReservationCleanupJob.class);

    private final ReservationCleanupService reservationCleanupService;

    public ReservationCleanupJob(ReservationCleanupService reservationCleanupService) {
        this.reservationCleanupService = reservationCleanupService;
    }

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        String graceValue = context.getMergedJobDataMap().getString("cutoffGraceHours");
        if (graceValue == null || graceValue.isBlank()) {
            throw new JobExecutionException("Missing JobDataMap parameter: cutoffGraceHours");
        }

        int cutoffGraceHours;
        try {
            cutoffGraceHours = Integer.parseInt(graceValue);
        } catch (NumberFormatException exception) {
            throw new JobExecutionException("Invalid cutoffGraceHours parameter", exception);
        }

        try {
            int cancelled = reservationCleanupService.cleanupExpiredReservations(cutoffGraceHours);
            log.info("Reservation cleanup cancelled {} expired reservations", cancelled);
        } catch (RuntimeException exception) {
            log.error("Reservation cleanup failed; the next scheduled run will be used", exception);
            throw new JobExecutionException(exception, false);
        }
    }
}

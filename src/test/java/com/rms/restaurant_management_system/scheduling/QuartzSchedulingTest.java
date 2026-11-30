package com.rms.restaurant_management_system.scheduling;

import com.rms.restaurant_management_system.reservation.model.Reservation;
import com.rms.restaurant_management_system.reservation.model.ReservationStatus;
import com.rms.restaurant_management_system.reservation.repo.ReservationRepository;
import com.rms.restaurant_management_system.reservation.service.ReservationCleanupService;
import com.rms.restaurant_management_system.scheduling.config.QuartzSchedulingConfig;
import com.rms.restaurant_management_system.scheduling.job.ReservationCleanupJob;
import com.rms.restaurant_management_system.scheduling.job.SalesReportJob;
import com.rms.restaurant_management_system.scheduling.service.SalesReportService;
import org.junit.jupiter.api.Test;
import org.quartz.CronTrigger;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.Scheduler;
import org.quartz.SchedulerContext;
import org.quartz.Trigger;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuartzSchedulingTest {

    @Test
    void declaresNamedJobDetailsAndTriggers() {
        QuartzSchedulingConfig config = new QuartzSchedulingConfig("Europe/Kyiv");

        JobDetail cleanupDetail = config.reservationCleanupJobDetail();
        Trigger cleanupTrigger = config.reservationCleanupTrigger(cleanupDetail);
        JobDetail salesDetail = config.salesReportJobDetail();
        Trigger dailyTrigger = config.salesReportDailyTrigger(salesDetail);
        Trigger monthlyTrigger = config.salesReportMonthlyTrigger(salesDetail);

        assertEquals("reservation-cleanup", cleanupDetail.getKey().getName());
        assertEquals("restaurant", cleanupDetail.getKey().getGroup());
        assertEquals("reservation-cleanup", cleanupTrigger.getJobKey().getName());
        assertEquals("reservation-cleanup-daily", cleanupTrigger.getKey().getName());
        assertEquals("sales-report", dailyTrigger.getJobKey().getName());
        assertEquals("sales-report", monthlyTrigger.getJobKey().getName());
        assertEquals("sales-report-daily", dailyTrigger.getKey().getName());
        assertEquals("sales-report-monthly", monthlyTrigger.getKey().getName());
    }

    @Test
    void triggerDataOverridesJobDetailDataAndRetainsOtherDefaults() {
        QuartzSchedulingConfig config = new QuartzSchedulingConfig("Europe/Kyiv");
        JobDetail salesDetail = config.salesReportJobDetail();
        Trigger dailyTrigger = config.salesReportDailyTrigger(salesDetail);

        JobDataMap merged = new JobDataMap();
        merged.putAll(salesDetail.getJobDataMap());
        merged.putAll(dailyTrigger.getJobDataMap());

        assertEquals("DAILY", merged.getString("period"));
        assertEquals("reports", merged.getString("directory"));
        assertEquals("Europe/Kyiv", merged.getString("timezoneId"));
    }

    @Test
    void unknownTimezoneFallsBackToGmt() {
        QuartzSchedulingConfig config = new QuartzSchedulingConfig("Unknown/Zone");
        JobDetail salesDetail = config.salesReportJobDetail();
        CronTrigger trigger = (CronTrigger) config.salesReportDailyTrigger(salesDetail);

        assertEquals("GMT", salesDetail.getJobDataMap().getString("timezoneId"));
        assertEquals("GMT", trigger.getTimeZone().getID());
    }

    @Test
    void cronTriggersDefineMisfireInstructionsAndTimezone() {
        QuartzSchedulingConfig config = new QuartzSchedulingConfig("Europe/Kyiv");
        JobDetail salesDetail = config.salesReportJobDetail();
        CronTrigger daily = (CronTrigger) config.salesReportDailyTrigger(salesDetail);
        CronTrigger monthly = (CronTrigger) config.salesReportMonthlyTrigger(salesDetail);

        assertEquals("Europe/Kyiv", daily.getTimeZone().getID());
        assertEquals("Europe/Kyiv", monthly.getTimeZone().getID());
        assertEquals(CronTrigger.MISFIRE_INSTRUCTION_DO_NOTHING, daily.getMisfireInstruction());
        assertEquals(CronTrigger.MISFIRE_INSTRUCTION_FIRE_ONCE_NOW, monthly.getMisfireInstruction());
    }

    @Test
    void cleanupJobRejectsMissingParameter() throws Exception {
        ReservationCleanupService service = mock(ReservationCleanupService.class);
        ReservationCleanupJob job = new ReservationCleanupJob(service);
        JobExecutionContext context = mock(JobExecutionContext.class);
        configureSchedulerContext(context);
        when(context.getMergedJobDataMap()).thenReturn(new JobDataMap());

        assertThrows(JobExecutionException.class, () -> job.execute(context));
        verify(service, never()).cleanupExpiredReservations(any(Integer.class));
    }

    @Test
    void cleanupJobMakesOneServiceCall() throws Exception {
        ReservationCleanupService service = mock(ReservationCleanupService.class);
        ReservationCleanupJob job = new ReservationCleanupJob(service);
        JobExecutionContext context = mock(JobExecutionContext.class);
        configureSchedulerContext(context);
        JobDataMap data = new JobDataMap();
        data.put("cutoffGraceHours", "24");
        when(context.getMergedJobDataMap()).thenReturn(data);
        when(service.cleanupExpiredReservations(24)).thenReturn(3);

        job.execute(context);

        verify(service).cleanupExpiredReservations(24);
    }

    @Test
    void cleanupFailureWaitsForNextSchedule() throws Exception {
        ReservationCleanupService service = mock(ReservationCleanupService.class);
        ReservationCleanupJob job = new ReservationCleanupJob(service);
        JobExecutionContext context = mock(JobExecutionContext.class);
        configureSchedulerContext(context);
        JobDataMap data = new JobDataMap();
        data.put("cutoffGraceHours", "24");
        when(context.getMergedJobDataMap()).thenReturn(data);
        when(service.cleanupExpiredReservations(24)).thenThrow(new IllegalStateException("database unavailable"));

        JobExecutionException exception = assertThrows(JobExecutionException.class, () -> job.execute(context));

        assertTrue(!exception.refireImmediately());
    }

    @Test
    void repeatedCleanupChangesNothingOnSecondRun() {
        ReservationRepository repository = mock(ReservationRepository.class);
        ReservationCleanupService service = new ReservationCleanupService(repository);
        Reservation reservation = Reservation.builder()
                .reservationTime(LocalDateTime.now().minusDays(2))
                .status(ReservationStatus.PENDING)
                .build();

        when(repository.findByStatusAndReservationTimeBefore(
                org.mockito.ArgumentMatchers.eq(ReservationStatus.PENDING),
                any(LocalDateTime.class)
        )).thenReturn(List.of(reservation), List.of());
        when(repository.findByStatusAndReservationTimeBefore(
                org.mockito.ArgumentMatchers.eq(ReservationStatus.CONFIRMED),
                any(LocalDateTime.class)
        )).thenReturn(List.of());

        assertEquals(1, service.cleanupExpiredReservations(24));
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        assertEquals(0, service.cleanupExpiredReservations(24));
    }

    @Test
    void salesReportJobMakesOneServiceCall() throws Exception {
        SalesReportService service = mock(SalesReportService.class);
        SalesReportJob job = new SalesReportJob(service);
        JobExecutionContext context = mock(JobExecutionContext.class);
        configureSchedulerContext(context);
        JobDataMap data = new JobDataMap();
        data.put("period", "MONTHLY");
        data.put("directory", "reports");
        data.put("timezoneId", "Europe/Kyiv");
        when(context.getMergedJobDataMap()).thenReturn(data);
        when(service.generateReport("MONTHLY", "reports", "Europe/Kyiv"))
                .thenReturn(Path.of("reports/monthly-sales.pdf"));

        job.execute(context);

        verify(service).generateReport("MONTHLY", "reports", "Europe/Kyiv");
    }

    @Test
    void salesReportFailureWaitsForNextSchedule() throws Exception {
        SalesReportService service = mock(SalesReportService.class);
        SalesReportJob job = new SalesReportJob(service);
        JobExecutionContext context = mock(JobExecutionContext.class);
        configureSchedulerContext(context);
        JobDataMap data = new JobDataMap();
        data.put("period", "DAILY");
        data.put("directory", "reports");
        data.put("timezoneId", "Europe/Kyiv");
        when(context.getMergedJobDataMap()).thenReturn(data);
        when(service.generateReport(any(), any(), any()))
                .thenThrow(new IllegalStateException("disk unavailable"));

        JobExecutionException exception = assertThrows(JobExecutionException.class, () -> job.execute(context));

        assertTrue(!exception.refireImmediately());
    }

    private void configureSchedulerContext(JobExecutionContext context) throws Exception {
        Scheduler scheduler = mock(Scheduler.class);
        when(scheduler.getContext()).thenReturn(new SchedulerContext());
        when(context.getScheduler()).thenReturn(scheduler);
    }
}

package com.rms.restaurant_management_system.scheduling.config;

import com.rms.restaurant_management_system.scheduling.job.ReservationCleanupJob;
import com.rms.restaurant_management_system.scheduling.job.SalesReportJob;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.ZoneId;
import java.util.TimeZone;

@Configuration
public class QuartzSchedulingConfig {

    public static final String SCHEDULER_GROUP = "restaurant";
    public static final String CLEANUP_JOB_NAME = "reservation-cleanup";
    public static final String SALES_JOB_NAME = "sales-report";
    public static final String CLEANUP_TRIGGER_NAME = "reservation-cleanup-daily";
    public static final String SALES_DAILY_TRIGGER_NAME = "sales-report-daily";
    public static final String SALES_MONTHLY_TRIGGER_NAME = "sales-report-monthly";

    private final String timezoneId;

    public QuartzSchedulingConfig(
            @Value("${app.scheduling.timezone:Europe/Kyiv}") String timezoneId
    ) {
        this.timezoneId = resolveTimezone(timezoneId);
    }

    @Bean
    public JobDetail reservationCleanupJobDetail() {
        return JobBuilder.newJob(ReservationCleanupJob.class)
                .withIdentity(CLEANUP_JOB_NAME, SCHEDULER_GROUP)
                .withDescription("Cancels expired pending and confirmed reservations")
                .usingJobData("cutoffGraceHours", "24")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger reservationCleanupTrigger(JobDetail reservationCleanupJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(reservationCleanupJobDetail)
                .withIdentity(CLEANUP_TRIGGER_NAME, SCHEDULER_GROUP)
                .withDescription("Runs reservation cleanup daily")
                .usingJobData("cutoffGraceHours", "12")
                .withSchedule(CronScheduleBuilder
                        .dailyAtHourAndMinute(2, 0)
                        .inTimeZone(TimeZone.getTimeZone(timezoneId))
                        .withMisfireHandlingInstructionDoNothing())
                .build();
    }

    @Bean
    public JobDetail salesReportJobDetail() {
        return JobBuilder.newJob(SalesReportJob.class)
                .withIdentity(SALES_JOB_NAME, SCHEDULER_GROUP)
                .withDescription("Generates restaurant sales PDF reports")
                .usingJobData("period", "DAILY")
                .usingJobData("directory", "reports")
                .usingJobData("timezoneId", timezoneId)
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger salesReportDailyTrigger(JobDetail salesReportJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(salesReportJobDetail)
                .withIdentity(SALES_DAILY_TRIGGER_NAME, SCHEDULER_GROUP)
                .withDescription("Generates the previous day's sales report")
                .usingJobData("period", "DAILY")
                .withSchedule(CronScheduleBuilder
                        .dailyAtHourAndMinute(3, 0)
                        .inTimeZone(TimeZone.getTimeZone(timezoneId))
                        .withMisfireHandlingInstructionDoNothing())
                .build();
    }

    @Bean
    public Trigger salesReportMonthlyTrigger(JobDetail salesReportJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(salesReportJobDetail)
                .withIdentity(SALES_MONTHLY_TRIGGER_NAME, SCHEDULER_GROUP)
                .withDescription("Generates the previous month's sales report")
                .usingJobData("period", "MONTHLY")
                .withSchedule(CronScheduleBuilder
                        .cronSchedule("0 30 3 1 * ?")
                        .inTimeZone(TimeZone.getTimeZone(timezoneId))
                        .withMisfireHandlingInstructionFireAndProceed())
                .build();
    }

    private static String resolveTimezone(String timezoneId) {
        if (timezoneId == null || timezoneId.isBlank()) {
            return "GMT";
        }
        try {
            return ZoneId.of(timezoneId).getId();
        } catch (RuntimeException exception) {
            return "GMT";
        }
    }
}

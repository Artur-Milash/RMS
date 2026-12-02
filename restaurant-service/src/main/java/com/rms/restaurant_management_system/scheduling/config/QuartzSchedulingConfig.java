package com.rms.restaurant_management_system.scheduling.config;

import com.rms.restaurant_management_system.scheduling.job.ReservationCleanupJob;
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
    public static final String CLEANUP_TRIGGER_NAME = "reservation-cleanup-daily";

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

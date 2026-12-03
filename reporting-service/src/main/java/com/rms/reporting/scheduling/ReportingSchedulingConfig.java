package com.rms.reporting.scheduling;

import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.ZoneId;
import java.util.TimeZone;

@Configuration
public class ReportingSchedulingConfig {

    public static final String GROUP = "reporting";
    private final String timezoneId;

    public ReportingSchedulingConfig(
            @Value("${app.scheduling.timezone:Europe/Kyiv}") String timezoneId
    ) {
        this.timezoneId = resolveTimezone(timezoneId);
    }

    @Bean
    public JobDetail salesReportJobDetail() {
        return JobBuilder.newJob(SalesReportJob.class)
                .withIdentity("sales-report", GROUP)
                .withDescription("Generates restaurant sales PDF reports")
                .usingJobData("period", "DAILY")
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger salesReportDailyTrigger(
            @Qualifier("salesReportJobDetail") JobDetail salesReportJobDetail
    ) {
        return TriggerBuilder.newTrigger()
                .forJob(salesReportJobDetail)
                .withIdentity("sales-report-daily", GROUP)
                .usingJobData("period", "DAILY")
                .withSchedule(CronScheduleBuilder
                        .dailyAtHourAndMinute(3, 0)
                        .inTimeZone(TimeZone.getTimeZone(timezoneId))
                        .withMisfireHandlingInstructionDoNothing())
                .build();
    }

    @Bean
    public Trigger salesReportMonthlyTrigger(
            @Qualifier("salesReportJobDetail") JobDetail salesReportJobDetail
    ) {
        return TriggerBuilder.newTrigger()
                .forJob(salesReportJobDetail)
                .withIdentity("sales-report-monthly", GROUP)
                .usingJobData("period", "MONTHLY")
                .withSchedule(CronScheduleBuilder
                        .cronSchedule("0 30 3 1 * ?")
                        .inTimeZone(TimeZone.getTimeZone(timezoneId))
                        .withMisfireHandlingInstructionFireAndProceed())
                .build();
    }

    @Bean
    public JobDetail reportCleanupJobDetail() {
        return JobBuilder.newJob(ReportCleanupJob.class)
                .withIdentity("report-cleanup", GROUP)
                .withDescription("Removes generated sales reports older than the retention period")
                .usingJobData("retentionDays", 90)
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger reportCleanupDailyTrigger(
            @Qualifier("reportCleanupJobDetail") JobDetail reportCleanupJobDetail
    ) {
        return TriggerBuilder.newTrigger()
                .forJob(reportCleanupJobDetail)
                .withIdentity("report-cleanup-daily", GROUP)
                .usingJobData("retentionDays", 90)
                .withSchedule(CronScheduleBuilder
                        .dailyAtHourAndMinute(4, 0)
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

package com.rms.reporting.scheduling;

import org.junit.jupiter.api.Test;
import org.quartz.CronTrigger;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Trigger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportingSchedulingConfigTest {

    @Test
    void jobsAndTriggersHaveStableIdentitiesDefaultsAndMisfirePolicies() {
        ReportingSchedulingConfig config = new ReportingSchedulingConfig("not-a-time-zone");
        JobDetail salesJob = config.salesReportJobDetail();
        JobDetail cleanupJob = config.reportCleanupJobDetail();
        Trigger daily = config.salesReportDailyTrigger(salesJob);
        Trigger monthly = config.salesReportMonthlyTrigger(salesJob);
        Trigger cleanup = config.reportCleanupDailyTrigger(cleanupJob);

        assertEquals(new JobKey("sales-report", "reporting"), salesJob.getKey());
        assertEquals(new JobKey("report-cleanup", "reporting"), cleanupJob.getKey());
        assertEquals(salesJob.getKey(), daily.getJobKey());
        assertEquals(salesJob.getKey(), monthly.getJobKey());
        assertEquals(cleanupJob.getKey(), cleanup.getJobKey());
        assertEquals("DAILY", salesJob.getJobDataMap().getString("period"));
        assertEquals(90, cleanupJob.getJobDataMap().getInt("retentionDays"));
        assertEquals("sales-report-daily", daily.getKey().getName());
        assertEquals("sales-report-monthly", monthly.getKey().getName());
        assertEquals("report-cleanup-daily", cleanup.getKey().getName());
        assertEquals("reporting", daily.getKey().getGroup());
        assertEquals("reporting", monthly.getKey().getGroup());
        assertEquals("reporting", cleanup.getKey().getGroup());

        JobDataMap mergedMonthlyData = new JobDataMap(salesJob.getJobDataMap());
        mergedMonthlyData.putAll(monthly.getJobDataMap());
        assertEquals("MONTHLY", mergedMonthlyData.getString("period"));

        assertEquals(CronTrigger.MISFIRE_INSTRUCTION_DO_NOTHING, daily.getMisfireInstruction());
        assertEquals(CronTrigger.MISFIRE_INSTRUCTION_FIRE_ONCE_NOW, monthly.getMisfireInstruction());
        assertEquals(CronTrigger.MISFIRE_INSTRUCTION_DO_NOTHING, cleanup.getMisfireInstruction());
        assertEquals("GMT", assertInstanceOf(CronTrigger.class, daily).getTimeZone().getID());
        assertEquals("GMT", assertInstanceOf(CronTrigger.class, monthly).getTimeZone().getID());
        assertEquals("GMT", assertInstanceOf(CronTrigger.class, cleanup).getTimeZone().getID());
        assertTrue(SalesReportJob.class.isAnnotationPresent(DisallowConcurrentExecution.class));
        assertTrue(ReportCleanupJob.class.isAnnotationPresent(DisallowConcurrentExecution.class));
    }
}

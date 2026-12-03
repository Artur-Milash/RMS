package com.rms.reporting.scheduling;

import com.rms.reporting.service.SalesReportService;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.quartz.QuartzJobBean;

@DisallowConcurrentExecution
public class ReportCleanupJob extends QuartzJobBean {

    private static final Logger log = LoggerFactory.getLogger(ReportCleanupJob.class);
    private final SalesReportService salesReportService;

    public ReportCleanupJob(SalesReportService salesReportService) {
        this.salesReportService = salesReportService;
    }

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        Object retentionValue = context.getMergedJobDataMap().get("retentionDays");
        if (!(retentionValue instanceof Integer retentionDays) || retentionDays <= 0) {
            throw new JobExecutionException("Missing or invalid retentionDays");
        }

        try {
            int deletedReports = salesReportService.deleteExpiredReports(retentionDays);
            log.info("Deleted {} sales reports older than {} days", deletedReports, retentionDays);
        } catch (RuntimeException exception) {
            log.error("Sales report cleanup failed; the next scheduled run will be used", exception);
            throw new JobExecutionException(exception, false);
        }
    }
}

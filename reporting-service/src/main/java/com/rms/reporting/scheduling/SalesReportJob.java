package com.rms.reporting.scheduling;

import com.rms.reporting.service.SalesReportService;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.quartz.QuartzJobBean;

import java.nio.file.Path;

@DisallowConcurrentExecution
public class SalesReportJob extends QuartzJobBean {

    private static final Logger log = LoggerFactory.getLogger(SalesReportJob.class);
    private final SalesReportService salesReportService;

    public SalesReportJob(SalesReportService salesReportService) {
        this.salesReportService = salesReportService;
    }

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        String period = context.getMergedJobDataMap().getString("period");
        if (period == null || period.isBlank()) {
            throw new JobExecutionException("Missing period");
        }

        try {
            Path report = salesReportService.generateCompletedPeriodReport(period);
            log.info("Sales report generated at {}", report);
        } catch (RuntimeException exception) {
            log.error("Sales report generation failed; the next scheduled run will be used", exception);
            throw new JobExecutionException(exception, false);
        }
    }
}

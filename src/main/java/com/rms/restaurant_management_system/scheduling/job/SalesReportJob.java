package com.rms.restaurant_management_system.scheduling.job;

import com.rms.restaurant_management_system.scheduling.service.SalesReportService;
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
        String directory = context.getMergedJobDataMap().getString("directory");
        String timezoneId = context.getMergedJobDataMap().getString("timezoneId");

        if (period == null || period.isBlank()) {
            throw new JobExecutionException("Missing JobDataMap parameter: period");
        }
        if (directory == null || directory.isBlank()) {
            throw new JobExecutionException("Missing JobDataMap parameter: directory");
        }

        try {
            Path report = salesReportService.generateReport(period, directory, timezoneId);
            log.info("Sales report generated at {}", report);
        } catch (RuntimeException exception) {
            log.error("Sales report generation failed; the next scheduled run will be used", exception);
            throw new JobExecutionException(exception, false);
        }
    }
}

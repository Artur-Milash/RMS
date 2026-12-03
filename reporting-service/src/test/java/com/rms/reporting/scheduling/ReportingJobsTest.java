package com.rms.reporting.scheduling;

import com.rms.reporting.service.SalesReportService;

import org.junit.jupiter.api.Test;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportingJobsTest {

    @Test
    void salesReportJobRejectsMissingPeriod() {
        JobExecutionContext context = contextWith(new JobDataMap());
        SalesReportService service = mock(SalesReportService.class);

        JobExecutionException exception = assertThrows(
                JobExecutionException.class,
                () -> new SalesReportJob(service).executeInternal(context)
        );

        assertEquals("Missing period", exception.getMessage());
    }

    @Test
    void failedSalesReportWaitsForNextScheduledRun() {
        JobDataMap data = new JobDataMap();
        data.put("period", "DAILY");
        JobExecutionContext context = contextWith(data);
        SalesReportService service = mock(SalesReportService.class);
        when(service.generateCompletedPeriodReport("DAILY"))
                .thenThrow(new IllegalStateException("report failure"));

        JobExecutionException exception = assertThrows(
                JobExecutionException.class,
                () -> new SalesReportJob(service).executeInternal(context)
        );

        assertFalse(exception.refireImmediately());
        verify(service).generateCompletedPeriodReport("DAILY");
    }

    @Test
    void cleanupJobReadsRetentionDaysAndCallsServiceOnce() throws Exception {
        JobDataMap data = new JobDataMap();
        data.put("retentionDays", 90);
        JobExecutionContext context = contextWith(data);
        SalesReportService service = mock(SalesReportService.class);
        when(service.deleteExpiredReports(90)).thenReturn(2);

        new ReportCleanupJob(service).executeInternal(context);

        verify(service).deleteExpiredReports(90);
    }

    @Test
    void cleanupJobRejectsMissingRetentionDays() {
        JobExecutionContext context = contextWith(new JobDataMap());
        SalesReportService service = mock(SalesReportService.class);

        JobExecutionException exception = assertThrows(
                JobExecutionException.class,
                () -> new ReportCleanupJob(service).executeInternal(context)
        );

        assertEquals("Missing or invalid retentionDays", exception.getMessage());
    }

    private JobExecutionContext contextWith(JobDataMap data) {
        JobExecutionContext context = mock(JobExecutionContext.class);
        when(context.getMergedJobDataMap()).thenReturn(data);
        return context;
    }
}

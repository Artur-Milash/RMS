package com.rms.reporting.service;

import com.rms.reporting.model.PaidBillReport;
import com.rms.reporting.repo.PaidBillReportRepository;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalesReportServiceTest {

    @TempDir
    Path reportDirectory;

    @Test
    void generatingTheSameReportTwiceKeepsTheSameReportContent() throws Exception {
        PaidBillReportRepository repository = mock(PaidBillReportRepository.class);
        when(repository.findAllByPaymentTimeBetween(
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        )).thenReturn(List.of(new PaidBillReport(
                7L,
                new BigDecimal("12.50"),
                LocalDateTime.parse("2026-12-02T10:00:00")
        )));
        SalesReportService service = new SalesReportService(repository, reportDirectory.toString(), "Europe/Kyiv");

        Path first = service.generateReport("DAILY");
        String firstContent = readPdfText(first);
        Path second = service.generateReport("DAILY");

        assertEquals(first, second);
        assertEquals(firstContent, readPdfText(second));
        assertTrue(firstContent.contains("Paid bills: 1"));
        assertTrue(firstContent.contains("Total sales: 12.50"));
        verify(repository, times(2)).findAllByPaymentTimeBetween(
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        );
    }

    @Test
    void manualReportsCoverTheCurrentDayAndMonthWhileScheduledReportsStayCompleted() {
        SalesReportService service = new SalesReportService(
                mock(PaidBillReportRepository.class),
                reportDirectory.toString(),
                "Europe/Kyiv"
        );
        LocalDate today = LocalDate.now(ZoneId.of("Europe/Kyiv"));

        Path daily = service.generateReport("DAILY");
        Path monthly = service.generateReport("MONTHLY");
        Path completedDaily = service.generateCompletedPeriodReport("DAILY");
        Path completedMonthly = service.generateCompletedPeriodReport("MONTHLY");

        assertEquals("daily-sales-" + today + ".pdf", daily.getFileName().toString());
        assertEquals("monthly-sales-" + YearMonth.from(today) + ".pdf", monthly.getFileName().toString());
        assertEquals("daily-sales-" + today.minusDays(1) + ".pdf", completedDaily.getFileName().toString());
        assertEquals(
                "monthly-sales-" + YearMonth.from(today).minusMonths(1) + ".pdf",
                completedMonthly.getFileName().toString()
        );
    }

    @Test
    void cleanupOnlyDeletesExpiredGeneratedSalesReports() throws IOException {
        Path expiredDailyReport = Files.createFile(reportDirectory.resolve("daily-sales-2025-01-01.pdf"));
        Path recentMonthlyReport = Files.createFile(reportDirectory.resolve("monthly-sales-2025-01.pdf"));
        Path unrelatedFile = Files.createFile(reportDirectory.resolve("notes.pdf"));
        Files.setLastModifiedTime(expiredDailyReport, FileTime.from(Instant.now().minus(91, ChronoUnit.DAYS)));
        Files.setLastModifiedTime(recentMonthlyReport, FileTime.from(Instant.now()));
        Files.setLastModifiedTime(unrelatedFile, FileTime.from(Instant.now().minus(365, ChronoUnit.DAYS)));
        SalesReportService service = new SalesReportService(
                mock(PaidBillReportRepository.class),
                reportDirectory.toString(),
                "Europe/Kyiv"
        );

        assertEquals(1, service.deleteExpiredReports(90));
        assertFalse(Files.exists(expiredDailyReport));
        assertTrue(Files.exists(recentMonthlyReport));
        assertTrue(Files.exists(unrelatedFile));
        assertEquals(0, service.deleteExpiredReports(90));
    }

    @Test
    void cleanupRejectsNonPositiveRetentionPeriods() {
        SalesReportService service = new SalesReportService(
                mock(PaidBillReportRepository.class),
                reportDirectory.toString(),
                "Europe/Kyiv"
        );

        assertThrows(IllegalArgumentException.class, () -> service.deleteExpiredReports(0));
    }

    private String readPdfText(Path pdf) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            return new PDFTextStripper().getText(document);
        }
    }
}

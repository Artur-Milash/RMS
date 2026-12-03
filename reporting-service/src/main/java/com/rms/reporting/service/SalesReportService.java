package com.rms.reporting.service;

import com.rms.reporting.model.PaidBillReport;
import com.rms.reporting.repo.PaidBillReportRepository;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class SalesReportService {

    private static final Pattern GENERATED_REPORT_NAME = Pattern.compile(
            "(?:daily-sales-\\d{4}-\\d{2}-\\d{2}|monthly-sales-\\d{4}-\\d{2})\\.pdf"
    );
    private final PaidBillReportRepository paidBillReportRepository;
    private final String directory;
    private final String timezoneId;

    public SalesReportService(
            PaidBillReportRepository paidBillReportRepository,
            @Value("${app.report.directory:reports}") String directory,
            @Value("${app.scheduling.timezone:Europe/Kyiv}") String timezoneId
    ) {
        this.paidBillReportRepository = paidBillReportRepository;
        this.directory = directory;
        this.timezoneId = resolveTimezone(timezoneId);
    }

    @Transactional(readOnly = true)
    public Path generateReport(String period) {
        return generateReport(period, false);
    }

    @Transactional(readOnly = true)
    public Path generateCompletedPeriodReport(String period) {
        return generateReport(period, true);
    }

    private Path generateReport(String period, boolean completedPeriod) {
        if (period == null || period.isBlank()) {
            throw new IllegalArgumentException("period must not be blank");
        }

        LocalDateTime currentTime = LocalDateTime.now(ZoneId.of(timezoneId));
        ReportRange range = resolveRange(period, currentTime, completedPeriod);
        List<PaidBillReport> bills = paidBillReportRepository.findAllByPaymentTimeBetween(
                range.from(),
                range.to()
        );

        BigDecimal total = bills.stream()
                .map(PaidBillReport::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return writePdf(directory, range.fileName(), range, bills.size(), total);
    }

    public Path getReport(String period) {
        LocalDateTime currentTime = LocalDateTime.now(ZoneId.of(timezoneId));
        LocalDate today = currentTime.toLocalDate();
        Path currentReport = Path.of(directory)
                .resolve(resolveRange(period, currentTime, false).fileName());
        if (Files.isRegularFile(currentReport)) {
            return currentReport;
        }

        Path completedReport = Path.of(directory)
                .resolve(resolveRange(period, currentTime, true).fileName());
        if (!Files.isRegularFile(completedReport)) {
            throw new IllegalStateException("Report has not been generated for " + period + " on " + today);
        }
        return completedReport;
    }

    public int deleteExpiredReports(int retentionDays) {
        if (retentionDays <= 0) {
            throw new IllegalArgumentException("retentionDays must be positive");
        }

        Path directoryPath = Path.of(directory);
        if (!Files.isDirectory(directoryPath)) {
            return 0;
        }

        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        int deletedReports = 0;
        try (DirectoryStream<Path> reports = Files.newDirectoryStream(directoryPath)) {
            for (Path report : reports) {
                if (!Files.isRegularFile(report)
                        || !GENERATED_REPORT_NAME.matcher(report.getFileName().toString()).matches()) {
                    continue;
                }

                FileTime lastModified = Files.getLastModifiedTime(report);
                if (lastModified.toInstant().isBefore(cutoff) && Files.deleteIfExists(report)) {
                    deletedReports++;
                }
            }
            return deletedReports;
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not clean expired sales reports in " + directoryPath, exception);
        }
    }

    private ReportRange resolveRange(String period, LocalDateTime currentTime, boolean completedPeriod) {
        LocalDate today = currentTime.toLocalDate();
        if ("DAILY".equalsIgnoreCase(period)) {
            LocalDate reportDate = completedPeriod ? today.minusDays(1) : today;
            return new ReportRange(
                    LocalDateTime.of(reportDate, LocalTime.MIN),
                    completedPeriod ? LocalDateTime.of(reportDate, LocalTime.MAX) : currentTime,
                    "daily-sales-" + reportDate.format(DateTimeFormatter.ISO_DATE) + ".pdf"
            );
        }
        if ("MONTHLY".equalsIgnoreCase(period)) {
            YearMonth reportMonth = YearMonth.from(today);
            if (completedPeriod) {
                reportMonth = reportMonth.minusMonths(1);
            }
            return new ReportRange(
                    LocalDateTime.of(reportMonth.atDay(1), LocalTime.MIN),
                    completedPeriod
                            ? LocalDateTime.of(reportMonth.atEndOfMonth(), LocalTime.MAX)
                            : currentTime,
                    "monthly-sales-" + reportMonth + ".pdf"
            );
        }
        throw new IllegalArgumentException("Unsupported sales report period: " + period);
    }

    private Path writePdf(
            String directory,
            String fileName,
            ReportRange range,
            int billCount,
            BigDecimal total
    ) {
        Path directoryPath = Path.of(directory);
        Path reportPath = directoryPath.resolve(fileName);
        Path temporaryPath = directoryPath.resolve(fileName + ".tmp");

        try {
            Files.createDirectories(directoryPath);
            try (PDDocument document = new PDDocument()) {
                PDPage page = new PDPage(PDRectangle.LETTER);
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(50, 740);
                    content.showText("Restaurant sales report");
                    content.newLineAtOffset(0, -24);
                    content.showText(
                            "Range: " + range.from().toLocalDate() + " - " + range.to().toLocalDate()
                    );
                    content.newLineAtOffset(0, -24);
                    content.showText("Paid bills: " + billCount);
                    content.newLineAtOffset(0, -24);
                    content.showText("Total sales: " + total);
                    content.endText();
                }
                document.save(temporaryPath.toFile());
            }
            Files.move(temporaryPath, reportPath, StandardCopyOption.REPLACE_EXISTING);
            return reportPath;
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not generate sales report " + reportPath, exception);
        }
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

    private record ReportRange(
            LocalDateTime from,
            LocalDateTime to,
            String fileName
    ) {
    }
}

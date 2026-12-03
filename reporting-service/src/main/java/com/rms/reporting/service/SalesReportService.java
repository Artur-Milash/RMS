package com.rms.reporting.service;

import com.rms.reporting.model.Bill;
import com.rms.reporting.model.BillStatus;
import com.rms.reporting.repo.BillRepository;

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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class SalesReportService {

    private final BillRepository billRepository;
    private final String directory;
    private final String timezoneId;

    public SalesReportService(
            BillRepository billRepository,
            @Value("${app.report.directory:reports}") String directory,
            @Value("${app.scheduling.timezone:Europe/Kyiv}") String timezoneId
    ) {
        this.billRepository = billRepository;
        this.directory = directory;
        this.timezoneId = resolveTimezone(timezoneId);
    }

    @Transactional(readOnly = true)
    public Path generateReport(String period) {
        if (period == null || period.isBlank()) {
            throw new IllegalArgumentException("period must not be blank");
        }

        LocalDate today = LocalDate.now(ZoneId.of(timezoneId));
        ReportRange range = resolveRange(period, today);
        List<Bill> bills = billRepository.findByStatusAndPaymentTimeBetween(
                BillStatus.PAID,
                range.from(),
                range.to()
        );

        BigDecimal total = bills.stream()
                .map(Bill::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return writePdf(directory, range.fileName(), range, bills.size(), total);
    }

    public Path getReport(String period) {
        ReportRange range = resolveRange(period, LocalDate.now(ZoneId.of(timezoneId)));
        Path report = Path.of(directory).resolve(range.fileName());
        if (!Files.isRegularFile(report)) {
            throw new IllegalStateException("Report has not been generated: " + report);
        }
        return report;
    }

    private ReportRange resolveRange(String period, LocalDate today) {
        if ("DAILY".equalsIgnoreCase(period)) {
            LocalDate yesterday = today.minusDays(1);
            return new ReportRange(
                    LocalDateTime.of(yesterday, LocalTime.MIN),
                    LocalDateTime.of(yesterday, LocalTime.MAX),
                    "daily-sales-" + yesterday.format(DateTimeFormatter.ISO_DATE) + ".pdf"
            );
        }
        if ("MONTHLY".equalsIgnoreCase(period)) {
            YearMonth previousMonth = YearMonth.from(today).minusMonths(1);
            return new ReportRange(
                    LocalDateTime.of(previousMonth.atDay(1), LocalTime.MIN),
                    LocalDateTime.of(previousMonth.atEndOfMonth(), LocalTime.MAX),
                    "monthly-sales-" + previousMonth + ".pdf"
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
                    content.showText("Range: " + range.from() + " - " + range.to());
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

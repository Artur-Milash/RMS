package com.rms.restaurant_management_system.scheduling.service;

import com.rms.restaurant_management_system.bill.model.Bill;
import com.rms.restaurant_management_system.bill.model.BillStatus;
import com.rms.restaurant_management_system.bill.repo.BillRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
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

    public SalesReportService(BillRepository billRepository) {
        this.billRepository = billRepository;
    }

    @Transactional(readOnly = true)
    public Path generateReport(String period, String directory, String timezoneId) {
        if (period == null || period.isBlank()) {
            throw new IllegalArgumentException("period must not be blank");
        }
        if (directory == null || directory.isBlank()) {
            throw new IllegalArgumentException("directory must not be blank");
        }

        ZoneId zoneId;
        try {
            zoneId = ZoneId.of(timezoneId);
        } catch (RuntimeException exception) {
            zoneId = ZoneId.of("GMT");
        }

        LocalDate today = LocalDate.now(zoneId);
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

    private ReportRange resolveRange(String period, LocalDate today) {
        if ("DAILY".equalsIgnoreCase(period)) {
            LocalDate yesterday = today.minusDays(1);
            LocalDateTime from = LocalDateTime.of(yesterday, LocalTime.MIN);
            LocalDateTime to = LocalDateTime.of(yesterday, LocalTime.MAX);
            return new ReportRange(
                    from,
                    to,
                    "daily-sales-" + yesterday.format(DateTimeFormatter.ISO_DATE) + ".pdf"
            );
        }
        if ("MONTHLY".equalsIgnoreCase(period)) {
            YearMonth previousMonth = YearMonth.from(today).minusMonths(1);
            LocalDateTime from = LocalDateTime.of(previousMonth.atDay(1), LocalTime.MIN);
            LocalDateTime to = LocalDateTime.of(previousMonth.atEndOfMonth(), LocalTime.MAX);
            return new ReportRange(
                    from,
                    to,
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

    private record ReportRange(
            LocalDateTime from,
            LocalDateTime to,
            String fileName
    ) {
    }
}

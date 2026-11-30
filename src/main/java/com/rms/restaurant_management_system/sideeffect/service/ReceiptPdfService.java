package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.sideeffect.event.ReceiptPdfRequested;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ReceiptPdfService {

    private final Path receiptsDirectory;

    public ReceiptPdfService(@Value("${app.receipts.directory:receipts}") String receiptsDirectory) {
        this.receiptsDirectory = Path.of(receiptsDirectory);
    }

    public Path generate(ReceiptPdfRequested receipt) {
        Path receiptPath = receiptPath(receipt.billId());
        try {
            Files.createDirectories(receiptsDirectory);
            try (PDDocument document = new PDDocument()) {
                PDPage page = new PDPage(PDRectangle.LETTER);
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(50, 740);
                    content.showText("Restaurant receipt");
                    content.newLineAtOffset(0, -24);
                    content.showText("Bill: " + receipt.billId());
                    content.newLineAtOffset(0, -18);
                    content.showText("Order: " + receipt.orderId());
                    content.newLineAtOffset(0, -18);
                    content.showText("Total: " + receipt.totalAmount());
                    content.newLineAtOffset(0, -18);
                    content.showText("Payment: " + receipt.paymentMethod());
                    content.newLineAtOffset(0, -18);
                    content.showText("Paid at: " + receipt.paymentTime());
                    content.endText();
                }
                document.save(receiptPath.toFile());
            }
            return receiptPath;
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not generate receipt PDF for bill " + receipt.billId(), exception);
        }
    }

    public Path getReceipt(Long billId) {
        Path receiptPath = receiptPath(billId);
        if (!Files.isRegularFile(receiptPath)) {
            throw new ResourceNotFoundException("Receipt PDF not found");
        }
        return receiptPath;
    }

    private Path receiptPath(Long billId) {
        return receiptsDirectory.resolve("receipt-" + billId + ".pdf");
    }
}

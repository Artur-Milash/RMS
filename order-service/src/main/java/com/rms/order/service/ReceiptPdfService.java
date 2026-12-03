package com.rms.order.service;

import com.rms.order.model.Bill;
import com.rms.order.model.BillStatus;
import com.rms.order.common.exception.OrderConflictException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

@Service
public class ReceiptPdfService {
    public byte[] generate(Bill bill) {
        if (bill.getStatus() != BillStatus.PAID) {
            throw new OrderConflictException("A receipt is available only for paid bills");
        }
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.LETTER);
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(50, 740);
                content.showText("Restaurant receipt");
                content.newLineAtOffset(0, -24);
                content.showText("Bill: " + bill.getId());
                content.newLineAtOffset(0, -18);
                content.showText("Order: " + bill.getOrderId());
                content.newLineAtOffset(0, -18);
                content.showText("Total: " + bill.getTotalAmount());
                content.newLineAtOffset(0, -18);
                content.showText("Payment: " + bill.getPaymentMethod());
                content.newLineAtOffset(0, -18);
                content.showText("Paid at: " + bill.getPaymentTime());
                content.endText();
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not generate receipt PDF for bill " + bill.getId(), exception);
        }
    }
}

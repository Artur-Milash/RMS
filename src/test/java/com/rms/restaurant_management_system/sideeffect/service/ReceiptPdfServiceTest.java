package com.rms.restaurant_management_system.sideeffect.service;

import com.rms.restaurant_management_system.bill.model.PaymentMethod;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.sideeffect.event.ReceiptPdfRequested;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReceiptPdfServiceTest {

    @TempDir
    Path temporaryDirectory;

    private ReceiptPdfService service() {
        return new ReceiptPdfService(temporaryDirectory.toString());
    }

    @Test
    void generate_createsPdfThatCanBeRetrieved() throws Exception {
        ReceiptPdfRequested receipt = new ReceiptPdfRequested(
                7L,
                12L,
                new BigDecimal("25.50"),
                PaymentMethod.CASH,
                LocalDateTime.of(2026, 11, 30, 11, 0)
        );

        Path generatedPath = service().generate(receipt);

        assertTrue(Files.isRegularFile(generatedPath));
        byte[] generatedPdf = Files.readAllBytes(generatedPath);
        assertTrue(generatedPdf.length > 5);
        assertArrayEquals("%PDF-".getBytes(), Arrays.copyOf(generatedPdf, 5));
        assertTrue(service().getReceipt(7L).equals(generatedPath));
        try (PDDocument document = Loader.loadPDF(generatedPdf)) {
            assertEquals(1, document.getNumberOfPages());
        }
    }

    @Test
    void getReceipt_missingFile_throwsNotFound() {
        assertThrows(ResourceNotFoundException.class, () -> service().getReceipt(99L));
    }
}

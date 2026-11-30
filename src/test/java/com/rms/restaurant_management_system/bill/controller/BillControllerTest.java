package com.rms.restaurant_management_system.bill.controller;

import com.rms.restaurant_management_system.bill.dto.BillCreateRequest;
import com.rms.restaurant_management_system.bill.mapper.BillMapper;
import com.rms.restaurant_management_system.bill.model.Bill;
import com.rms.restaurant_management_system.bill.model.PaymentMethod;
import com.rms.restaurant_management_system.bill.service.BillService;
import com.rms.restaurant_management_system.sideeffect.service.ReceiptPdfService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BillControllerTest {

    @Mock
    private BillService billService;

    @Mock
    private BillMapper billMapper;

    @Mock
    private ReceiptPdfService receiptPdfService;

    @InjectMocks
    private BillController billController;

    @Test
    void getAll_delegatesToServiceAndMapper() {
        when(billService.getAll()).thenReturn(List.of());

        billController.getAll();

        verify(billService).getAll();
        verify(billMapper).toResponseList(List.of());
    }

    @Test
    void getByOrder_delegatesOrderIdToService() {
        billController.getByOrder(12L);

        verify(billService).getBillByOrder(12L);
    }

    @Test
    void createAndPay_validRequest_returnsCreated() {
        var response = billController.createAndPay(new BillCreateRequest(12L, PaymentMethod.CASH));

        assertEquals(201, response.getStatusCode().value());
        verify(billService).createAndPayBill(12L, PaymentMethod.CASH);
        verify(billMapper).toResponse(null);
    }

    @Test
    void pay_delegatesBillIdAndPaymentMethod() {
        billController.pay(7L, PaymentMethod.CARD);

        verify(billService).payBill(7L, PaymentMethod.CARD);
        verify(billMapper).toResponse(null);
    }

    @Test
    void getReceipt_returnsPdfAttachment() {
        when(receiptPdfService.getReceipt(7L)).thenReturn(Path.of("receipt-7.pdf"));

        var response = billController.getReceipt(7L);

        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertEquals("receipt-7.pdf", response.getBody().getFilename());
        verify(receiptPdfService).getReceipt(7L);
    }
}

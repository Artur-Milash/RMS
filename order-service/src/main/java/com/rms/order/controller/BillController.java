package com.rms.order.controller;

import com.rms.order.dto.BillRequests;
import com.rms.order.dto.BillResponse;
import com.rms.order.mapper.BillMapper;
import com.rms.order.model.PaymentMethod;
import com.rms.order.service.BillService;
import com.rms.order.service.ReceiptPdfService;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bills")
@PreAuthorize("hasAnyRole('MANAGER', 'WAITER')")
public class BillController {
    private final BillService billService;
    private final BillMapper billMapper;
    private final ReceiptPdfService receiptPdfService;

    public BillController(
            BillService billService,
            BillMapper billMapper,
            ReceiptPdfService receiptPdfService
    ) {
        this.billService = billService;
        this.billMapper = billMapper;
        this.receiptPdfService = receiptPdfService;
    }

    @GetMapping
    public List<BillResponse> getAll() {
        return billService.getAll().stream().map(billMapper::toResponse).toList();
    }

    @GetMapping("/order/{orderId}")
    public BillResponse getByOrder(@PathVariable Long orderId) {
        return billMapper.toResponse(billService.getByOrder(orderId));
    }

    @PostMapping
    public ResponseEntity<BillResponse> createAndPay(@Valid @RequestBody BillRequests.Create request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(billMapper.toResponse(billService.createAndPay(request.orderId(), request.paymentMethod())));
    }

    @PostMapping("/{id}/pay")
    public BillResponse pay(@PathVariable Long id, @RequestParam PaymentMethod paymentMethod) {
        return billMapper.toResponse(billService.pay(id, paymentMethod));
    }

    @GetMapping("/{id}/receipt")
    public ResponseEntity<Resource> getReceipt(@PathVariable Long id) {
        byte[] receipt = receiptPdfService.generate(billService.getById(id));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"receipt-" + id + ".pdf\"")
                .body(new ByteArrayResource(receipt));
    }
}

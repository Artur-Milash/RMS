package com.rms.reporting.controller;

import com.rms.reporting.service.SalesReportService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/reports")
public class ReportingStatusController {

    private final SalesReportService salesReportService;

    public ReportingStatusController(SalesReportService salesReportService) {
        this.salesReportService = salesReportService;
    }

    @GetMapping("/status")
    public Map<String, String> status() {
        return Map.of("service", "reporting-service", "status", "running");
    }

    @PostMapping("/sales/{period}/generate")
    public Map<String, String> generate(@PathVariable String period) {
        Path report = salesReportService.generateReport(period);
        return Map.of("period", period.toUpperCase(), "report", report.toString());
    }

    @GetMapping("/sales/{period}/download")
    public ResponseEntity<Resource> download(@PathVariable String period) {
        Path report = salesReportService.getReport(period);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + report.getFileName() + "\"")
                .body(new FileSystemResource(report));
    }
}

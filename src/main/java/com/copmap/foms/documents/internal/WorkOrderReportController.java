package com.copmap.foms.documents.internal;

import com.copmap.foms.operations.WorkOrderPort;
import com.copmap.foms.operations.WorkOrderReportData;
import com.copmap.foms.shared.exception.ResourceNotFoundException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/work-orders")
class WorkOrderReportController {

    private final WorkOrderPort workOrderPort;
    private final WorkOrderPdfService pdfService;

    WorkOrderReportController(WorkOrderPort workOrderPort, WorkOrderPdfService pdfService) {
        this.workOrderPort = workOrderPort;
        this.pdfService = pdfService;
    }

    @GetMapping(value = "/{id}/report", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAnyRole('OPERATIONS_MANAGER', 'REGIONAL_SUPERVISOR', 'SYSTEM_ADMIN')")
    ResponseEntity<byte[]> downloadWorkOrderReport(@PathVariable UUID id) {
        WorkOrderReportData data = workOrderPort.getReportData(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found: " + id));

        byte[] pdfBytes = pdfService.generateWorkOrderPdf(data);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(data.workOrderNumber() + "-report.pdf").build()
        );
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }
}

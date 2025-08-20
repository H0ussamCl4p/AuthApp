package com.example.AuthApp.vaccination.web;

import com.example.AuthApp.vaccination.service.PdfService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {
    private final PdfService pdf;

    @GetMapping(value="/patients/{id}.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> patientPdf(@PathVariable Long id) {
        byte[] bytes = pdf.patientReport(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=patient-" + id + ".pdf")
                .body(bytes);
    }
}

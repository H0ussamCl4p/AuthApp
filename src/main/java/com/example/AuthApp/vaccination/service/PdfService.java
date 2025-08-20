package com.example.AuthApp.vaccination.service;

import com.example.AuthApp.vaccination.model.Patient;
import com.example.AuthApp.vaccination.model.Vaccination;
import com.example.AuthApp.vaccination.repo.PatientRepository;
import com.example.AuthApp.vaccination.repo.VaccinationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PdfService {
    private final SpringTemplateEngine thymeleaf;
    private final PatientRepository patientRepo;
    private final VaccinationRepository vaccRepo;

    public byte[] patientReport(Long patientId) {
        Patient p = patientRepo.findById(patientId).orElseThrow();
        List<Vaccination> vs = vaccRepo.findByPatientIdOrderByDoseNumber(patientId);

        Context ctx = new Context();
        ctx.setVariable("p", p);
        ctx.setVariable("vaccinations", vs);
        String html = thymeleaf.process("patient-report", ctx);

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(html, null);
            // register font for Arabic/Unicode
            Path font = Path.of("src/main/resources/fonts/DejaVuSans.ttf");
            if (Files.exists(font)) {
                builder.useFont(font.toFile(), "DejaVu Sans");
            }
            builder.toStream(baos);
            builder.run();
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF", e);
        }
    }
}
